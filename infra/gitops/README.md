# GitOps

Kubernetes 클러스터에 배포되는 플랫폼 인프라와 비즈니스 서비스의 선언적 매니페스트 모음입니다. Argo CD가 본 저장소를 감시하며 클러스터 상태를 선언된 명세와 동기화합니다.

## 개요

### 관리 구조

하나의 Root Application이 하위 Application들을 계층적으로 관리하는 App of Apps 구조를 따릅니다. Root Application이 환경별 진입점(`01-bootstrap/<env>/`)을 감시하면, 하위 Application들이 플랫폼 컴포넌트와 비즈니스 서비스를 클러스터에 배포합니다. 데이터베이스 암호와 API 키 등 민감정보는 GitOps 저장소에 포함하지 않으며, 동기화 전에 [secrets/README.md](../secrets/README.md)에 따라 클러스터에 별도 주입합니다.

```mermaid
flowchart TD
    root["Root Application"] --> bdev["01-bootstrap/<env>"]
    bdev --> p["02-platform"]
    bdev --> s["03-services"]

    p --> p1["PostgreSQL / Kafka / Envoy / cert-manager"]
    s --> s1["Migrator -> ApplicationSet (API / Worker / Batch / Web)"]
```

### 디렉터리 구조

```text
gitops/
├── 01-bootstrap/                       # 환경별 Argo CD Application·ApplicationSet 진입점
│   ├── dev/
│   │   ├── 01-envoy-gateway.yaml
│   │   ├── 01-kafka-operator.yaml
│   │   ├── 01-local-path-provisioner.yaml
│   │   ├── 01-postgres-operator.yaml
│   │   ├── 02-cert-manager.yaml
│   │   ├── 02-kafka-cluster.yaml
│   │   ├── 02-postgres-cluster.yaml
│   │   ├── 03-envoy-gateway-public.yaml
│   │   ├── 03-migrator.yaml
│   │   └── 04-services.yaml
│   └── prod/                           # dev/와 동일한 파일 구성
│
├── 02-platform/                        # 클러스터 공용 인프라 미들웨어
│   ├── cert-manager/                   # Helm + Kustomize
│   ├── envoy-gateway/                  # Helm + Kustomize
│   ├── kafka/
│   │   ├── cluster/                    # Kustomize
│   │   └── operator/                   # Helm
│   ├── local-path-provisioner/         # Kustomize
│   └── postgres/
│       ├── cluster/                    # Kustomize
│       └── operator/                   # Helm
│
└── 03-services/                        # 비즈니스 애플리케이션 (모두 Kustomize 구조, api만 예시로 전개)
    ├── contentria-backend-api/
    │   ├── base/
    │   └── overlays/
    │       ├── dev/
    │       └── prod/
    ├── contentria-backend-batch/
    ├── contentria-backend-migrator/
    ├── contentria-backend-worker/
    └── contentria-frontend-web/
```

## 패키징 구성

### 플랫폼 컴포넌트

플랫폼 미들웨어는 외부 공급자의 Helm 차트와 자체 커스텀 리소스를 구분하여 구성합니다. `cert-manager`는 하나의 Multi-Source Application에서 Helm 차트와 Kustomize 매니페스트(`ClusterIssuer`)를 함께 배포하며, `envoy-gateway`, `postgres`, `kafka`는 컨트롤러와 CRD가 먼저 준비된 뒤 커스텀 리소스를 생성하도록 두 개의 Application으로 분리합니다.

| 구분          | 관리 리소스                                         | 패키징 방식 | 관리 파일                          |
| ------------- | --------------------------------------------------- | ----------- | ---------------------------------- |
| 컨트롤러 설치 | 외부 컨트롤러, CRD, Webhook                         | Helm        | `values.yaml`, `values-<env>.yaml` |
| 커스텀 리소스 | Gateway, ClusterIssuer, DB 클러스터, Kafka 클러스터 | Kustomize   | `base/`, `overlays/<env>/`         |

### 비즈니스 서비스

모든 비즈니스 서비스는 Kustomize로 구성합니다. 스키마 변경을 선행하는 `contentria-backend-migrator`는 독립 Application(`03-migrator.yaml`)으로 먼저 실행하며, 나머지 상주 서비스와 배치(`api`, `worker`, `batch`, `frontend-web`)는 `04-services.yaml`의 ApplicationSet이 `03-services/*/overlays/<env>` 경로를 탐색하여 디렉터리 이름 그대로 자동 등록합니다.

## 동기화 제어

### 배포 순서

`01-bootstrap/<env>/`의 매니페스트에 `argocd.argoproj.io/sync-wave` 어노테이션을 지정해 기동 순서를 제어합니다. 파일명 숫자 접두사는 wave 번호와 일치시키며, 선행 wave의 모든 Application이 `Healthy` 상태에 도달한 뒤 다음 wave가 실행됩니다.

| Wave  | Application                                                                            | 주요 리소스                                                                                                     | 선행 조건                            |
| ----- | -------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------- | ------------------------------------ |
| **1** | `local-path-provisioner`<br>`envoy-gateway`<br>`postgres-operator`<br>`kafka-operator` | 기본 `local-path` StorageClass<br>Gateway API CRD, Envoy 컨트롤러<br>CloudNativePG Operator<br>Strimzi Operator | 클러스터 기본 환경                   |
| **2** | `cert-manager`<br>`postgres-cluster`<br>`kafka-cluster`                                | cert-manager, ClusterIssuer<br>PostgreSQL(`contentria` DB, 7개 스키마, 10개 롤)<br>KRaft Kafka 브로커           | Wave 1의 StorageClass, CRD, Operator |
| **3** | `envoy-gateway-public`<br>`contentria-backend-migrator`                                | 단일 노드 `hostPort` `EnvoyProxy`, `Gateway`, 리다이렉트 규칙<br>컨텍스트별 Flyway 스키마 마이그레이션 Job      | Wave 2의 cert-manager 및 DB 준비     |
| **4** | `services`                                                                             | 백엔드 API, 영상 변환 워커, 배치 CronJob, 웹 프론트엔드 (ApplicationSet)                                        | Wave 2~3 인프라, 게이트웨이, 스키마  |

동일한 wave 내 Application들은 병렬 배포됩니다. Wave 4에 속한 개별 서비스 간에는 배포 순서를 강제하지 않으며 API 하위 호환성으로 런타임 의존성을 처리합니다.

### 동기화 옵션

- **`ServerSideApply=true`**: Envoy Gateway, cert-manager, CloudNativePG, Strimzi 등 대형 CRD가 Client-Side Apply 어노테이션 크기 제한(`256KB`)을 초과하지 않도록 활성화합니다.
- **`SkipDryRunOnMissingResource=true`**: 차트가 설치하는 CRD(`Gateway`, `ClusterIssuer`)와 이를 참조하는 커스텀 리소스를 함께 배포할 때 초기 미등록 오류를 방지하기 위해 커스텀 리소스에 내부 wave `1` 및 재시도(`retry`) 정책과 함께 지정합니다.
- **`Force=true,Replace=true`**: 일회성 마이그레이션 `Job`의 이미지 태그가 갱신될 때 기존 완료 `Job`의 템플릿 불변 제약을 피해 새 `Job`으로 교체 실행하도록 지정합니다.

## 환경 관리

### 오버레이 구조

환경 공통 설정과 환경별 변경 사항을 분리하여 관리합니다.

| 영역        | 공통 기본값   | 환경별 설정                                 |
| ----------- | ------------- | ------------------------------------------- |
| Kustomize   | `base/`       | `overlays/<env>/` (태그, 복제본 수, 도메인) |
| Helm        | `values.yaml` | `values-<env>.yaml`                         |
| Application | -             | `01-bootstrap/<env>/`                       |

### 환경 구성

저장소에는 테스트용 `dev` 환경과 실서비스용 `prod` 환경이 구성되어 있습니다.

| 환경   | 진입점               | 대상 플랫폼            | 웹 도메인                                                | 미디어 도메인 / 버킷                                 |
| ------ | -------------------- | ---------------------- | -------------------------------------------------------- | ---------------------------------------------------- |
| `dev`  | `01-bootstrap/dev/`  | AWS (`aws`)            | `dev.contentria.com`                                     | `images-dev.contentria.com` (`contentria-media-dev`) |
| `prod` | `01-bootstrap/prod/` | 홈 서버 (`bare-metal`) | `www.contentria.com` (`contentria.com` → `www` 301 이동) | `images.contentria.com` (`contentria-media`)         |

### 신규 환경 추가

신규 환경을 추가로 구성할 때는 아래 순서를 따릅니다.

1. `01-bootstrap/dev/`를 복사해 `01-bootstrap/<env>/`를 만들고 내부 참조 경로를 `<env>`로 변경합니다.
2. 각 플랫폼 컴포넌트에 `values-<env>.yaml`과 필요한 `overlays/<env>/`를 추가합니다.
3. 각 서비스 디렉터리에 `overlays/<env>/`를 추가해 이미지 태그와 도메인을 지정합니다.
4. 대상 인벤토리의 `gitops_env` 변수와 `roles/gitops_root/tasks/main.yml`의 허용 목록에 `<env>`를 반영합니다.
