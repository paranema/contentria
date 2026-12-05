# Terraform (Cloudflare)

Terraform으로 Contentria의 Cloudflare R2 미디어 버킷, 영상 변환용 Queues, 환경별 웹 DNS 레코드를 선언적으로 관리하는 구성입니다.

## 개요

이 구성이 관리하는 Cloudflare 리소스 범위와 파일 배치를 설명합니다.

### 관리 범위

환경별 워크스페이스(`dev`, `prod`)마다 아래 리소스 세트를 독립적으로 관리합니다. 메일(MX·SPF·DKIM·DMARC)처럼 환경과 무관한 공용 DNS 레코드는 포함하지 않습니다.

| 영역             | Terraform 리소스                                | 관리 내용                                                                                                |
| ---------------- | ----------------------------------------------- | -------------------------------------------------------------------------------------------------------- |
| R2 버킷          | `cloudflare_r2_bucket`                          | 이미지·영상·HLS 저장용 버킷 (`contentria-media-dev`, `contentria-media`)                                 |
| R2 커스텀 도메인 | `cloudflare_r2_custom_domain`                   | 공개 미디어 도메인 연결 및 Minimum TLS `1.2` 강제 (`images-dev.contentria.com`, `images.contentria.com`) |
| R2 CORS          | `cloudflare_r2_bucket_cors`                     | 프론트엔드 직접 업로드(`PUT`, `Content-Type`) 및 미디어·HLS 조회(`GET`, `HEAD`, `Range`) 허용            |
| R2 수명 규칙     | `cloudflare_r2_bucket_lifecycle`                | 미완료 멀티파트 업로드 7일 후 중단, `raw/` 원본 영상 7일 후 삭제                                         |
| Queues           | `cloudflare_queue`, `cloudflare_queue_consumer` | 영상 변환 작업 큐·DLQ 생성 및 `http_pull` 소비자 연결(재시도 3회, 타임아웃 30분)                         |
| R2 이벤트 알림   | `cloudflare_r2_bucket_event_notification`       | `raw/` 접두사 객체 생성 시 작업 큐로 알림 전달                                                           |
| 웹 DNS           | `cloudflare_dns_record`                         | 환경별 웹 진입점 A 레코드(선택)                                                                          |

### 디렉터리 구조

프로바이더 설정, 리소스 정의, 변수 템플릿, 단위 테스트를 한 디렉터리에 모아 관리합니다.

```text
cloudflare/
├── versions.tf                 Terraform 버전 및 cloudflare/cloudflare v5 프로바이더 선언
├── variables.tf                환경별 입력 변수 및 형식 검증 규칙
├── main.tf                     R2, Queues, 이벤트 알림, 웹 DNS 리소스 정의
├── outputs.tf                  버킷명, 공개 URL, 작업 큐 ID(CLOUDFLARE_QUEUE_ID) 출력
├── terraform.example.tfvars    dev·prod 변수 파일 작성 예시
└── tests/
    └── cloudflare.tftest.hcl   mock provider 기반 단위 테스트
```

## 사전 준비

프로비저닝을 시작하기 전에 API 토큰과 환경별 변수 파일을 준비합니다. 이 문서의 모든 `make` 명령은 `infra/` 디렉터리에서 실행합니다.

### API 토큰

저장소에는 API 토큰을 포함하지 않습니다. Cloudflare 대시보드(**My Profile → API Tokens → Create Token**)에서 아래 권한을 가진 토큰을 발급해 환경 변수로 전달합니다.

| 범위                    | 권한                     |
| ----------------------- | ------------------------ |
| Account                 | Workers R2 Storage: Edit |
| Account                 | Queues: Edit             |
| Zone (`contentria.com`) | DNS: Edit                |

```bash
export CLOUDFLARE_API_TOKEN="<발급한_API_토큰>"
```

### 변수 파일

`infra/terraform/cloudflare/` 디렉터리에서 [terraform.example.tfvars](terraform.example.tfvars)를 복사해 환경별 변수 파일(`terraform.dev.tfvars`, `terraform.prod.tfvars`)을 작성합니다. 생성한 변수 파일은 `.gitignore`에 의해 Git 추적에서 제외됩니다.

```bash
cp terraform.example.tfvars terraform.dev.tfvars
```

## 프로비저닝

`infra/Makefile`의 `cf-*` 명령으로 워크스페이스 선택과 변수 파일 매핑을 자동화합니다. `ENV` 변수의 기본값은 `dev`이며, 운영 환경은 `ENV=prod`를 지정합니다.

### 초기화

최초 실행 시 Cloudflare 프로바이더 플러그인을 다운로드합니다.

```bash
make cf-init
```

### 검증

실제 Cloudflare API를 호출하지 않고 HCL 포맷, 구문 유효성, mock provider 단위 테스트를 확인합니다.

```bash
make cf-fmt
make cf-validate
make cf-test
```

### 실행 계획

대상 워크스페이스를 선택하고 변경 계획을 `<ENV>.tfplan` 파일로 생성합니다.

```bash
make cf-plan ENV=dev
```

### 배포

검토가 끝난 실행 계획을 Cloudflare 계정에 적용합니다.

```bash
make cf-apply ENV=dev
```

### 출력 확인

배포가 끝나면 생성된 버킷명, 공개 URL, 작업 큐 ID를 조회합니다. 출력된 `video_queue_id`는 `infra/secrets/<환경>/contentria-backend-worker.yaml`의 `CLOUDFLARE_QUEUE_ID`에 반영합니다.

```bash
make cf-output ENV=dev
```

### 삭제

지정한 환경의 Cloudflare 리소스를 일괄 삭제합니다. 운영 환경(`ENV=prod`)에서 실행하면 미디어 버킷, 영상 변환 큐, 웹 DNS 레코드가 모두 삭제되므로 대상 `ENV` 값을 반드시 확인해야 합니다. R2 버킷에 저장된 객체가 남아 있으면 버킷 삭제가 거부되므로, 삭제가 필요하면 버킷을 먼저 비운 뒤 실행합니다.

```bash
make cf-destroy ENV=dev
```
