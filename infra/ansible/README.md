# Ansible

Rocky Linux 10 노드에 Kubernetes 클러스터와 Argo CD를 설치하고 GitOps 진입점을 등록하는 Ansible 구성입니다.

## 개요

### 담당 범위

베어메탈 서버와 AWS 노드에 동일한 플레이북을 실행합니다.

모든 플레이북은 Kubernetes 노드를 전제로 합니다. OS 준비 단계에서 `firewalld`를 중지하므로 접근 제어는 상위 라우터 방화벽이나 AWS 보안 그룹에서 처리합니다. 패키지 전체 업그레이드, 커널 업그레이드, 자동 재부팅은 수행하지 않습니다.

### 디렉터리 구조

```text
ansible/
├── ee/                     ansible-navigator용 Execution Environment 컨테이너 이미지 정의
├── inventories/            공통 변수(common.yml)와 플랫폼별 인벤토리(bare-metal, aws)
├── playbooks/              단계별 실행 플레이북
├── roles/                  OS 사전 준비, Argo CD 설치, GitOps Root 앱 배포 역할
├── tests/                  서버 접속 없이 수행하는 정적 검증 스크립트
├── ansible.cfg             Ansible 기본 설정 (roles_path, 호스트 키 검증, SSH 파이프라이닝)
└── ansible-navigator.yml   ansible-navigator 실행 환경(EE 이미지, Docker 엔진) 설정
```

### 노드 토폴로지

모든 노드는 Control Plane과 Worker 역할을 겸합니다. 단일 `etcd` 노드가 중단되면 클러스터 관리와 재스케줄링이 멈추며, 노드를 3대 이상으로 구성할 때 `etcd`를 3멤버로 확장합니다.

## 사전 준비

이 문서의 모든 `make` 명령은 `infra/` 디렉터리에서 실행합니다.

### 실행 환경

로컬에 Ansible을 설치하지 않고 Docker와 `ansible-navigator`로 Execution Environment 컨테이너를 실행합니다. 최초 실행 전 이미지 빌드가 필요하며, 상세 절차는 [ee/README.md](ee/README.md)를 참고합니다.

```bash
make ansible-ee
```

### SSH 설정

호스트 키 검증(`host_key_checking = True`)이 활성화되어 있습니다. 로컬의 별도 디렉터리(기본 `~/.ssh/contentria`)에 개인키(`id_ed25519`)와 지문을 확인한 `known_hosts` 파일을 준비하여 컨테이너에 읽기 전용으로 마운트합니다. 노드를 재생성해 호스트 키가 바뀌면 새 지문을 확인한 뒤 `known_hosts`를 갱신합니다.

### 인벤토리 구성

`make` 실행 시 공통 설정(`inventories/common.yml`)을 먼저 불러오고, 플랫폼별 인벤토리(`hosts.yml`, `group_vars/all/`)가 공통 값을 덮어씁니다. 대상 플랫폼에 맞게 아래 인벤토리 파일을 준비합니다.

- **베어메탈 (`inventories/bare-metal/`)**: `infra/ansible/` 디렉터리에서 예시 파일을 복사한 뒤 실제 노드 주소, SSH 계정, NIC 이름과 미사용 VIP(DHCP 제외 대역)를 입력합니다. Control Plane 엔드포인트에는 `kube-vip` ARP 모드를 사용합니다.
  ```bash
  cp inventories/bare-metal/hosts.yml.example inventories/bare-metal/hosts.yml
  cp inventories/bare-metal/local.yml.example inventories/bare-metal/group_vars/all/local.yml
  ```
- **AWS (`inventories/aws/`)**: Terraform 배포 결과에서 인벤토리를 추출합니다. `kube-vip` 대신 노드 로컬 API 프록시를 사용하며, EC2 공인 IP를 API 인증서 SAN에 포함합니다.
  ```bash
  make tf-inventory
  ```

## 실행 절차

`make` 명령은 `PLATFORM` 변수로 대상 환경을 지정합니다. 기본값은 `PLATFORM=aws`이며, 베어메탈 환경에서는 `PLATFORM=bare-metal`을 함께 전달합니다.

### 플레이북 구성

| 순서 | 단계              | 플레이북         | 작업 내용                                                                                                                |
| ---- | ----------------- | ---------------- | ------------------------------------------------------------------------------------------------------------------------ |
| 1    | OS 준비           | `10-prepare.yml` | Python 실행 기반, 필수 패키지 및 `bash-completion`, 현재 커널의 `kernel-modules-extra`, UTC 시간대, `firewalld` 비활성화 |
| 2    | 클러스터 구축     | `20-cluster.yml` | 인벤토리 사전 검증, Kubespray 클러스터 설치, 노드의 `NoSchedule` taint 제거, 접속 계정 kubeconfig 배치                   |
| 3    | Argo CD 설치      | `30-argocd.yml`  | Argo CD 설치, Application health check, Envoy OCI 저장소 설정                                                            |
| 4    | GitOps 부트스트랩 | `40-gitops.yml`  | 필수 시크릿 존재 여부 확인 후 Root Application 등록                                                                      |

### 1. OS 준비

노드에 필수 패키지와 커널 모듈을 준비하고 `firewalld`를 비활성화합니다.

```bash
# AWS 환경 (기본값 PLATFORM=aws)
make ansible-prepare

# 베어메탈 환경
make ansible-prepare PLATFORM=bare-metal
```

Rocky 10 클라우드 이미지에서 실행 중인 커널과 일치하는 `kernel-modules-extra` 패키지가 저장소에 없으면 이 단계가 실패합니다. 이 경우 노드의 커널과 모듈을 함께 업데이트하고 재부팅한 뒤 다시 실행합니다.

### 2. 클러스터 구축

인벤토리 사전 검증을 거쳐 Kubespray로 Kubernetes 클러스터를 설치하고, 접속 계정에 kubeconfig를 배치합니다.

```bash
# AWS 환경
make ansible-cluster

# 베어메탈 환경
make ansible-cluster PLATFORM=bare-metal
```

### 3. Argo CD 설치

클러스터 구축이 완료되면 첫 번째 Control Plane 노드의 `/etc/kubernetes/admin.conf`를 이용해 Argo CD를 설치합니다. 관리자 kubeconfig를 로컬이나 컨테이너로 복사하지 않으며, 서비스 타입은 `ClusterIP`이므로 SSH 터널이나 `kubectl port-forward`로 접근합니다.

```bash
# AWS 환경
make ansible-argocd

# 베어메탈 환경
make ansible-argocd PLATFORM=bare-metal
```

### 4. GitOps 부트스트랩

`40-gitops.yml`은 플랫폼에 매핑된 환경(`aws` → `dev`, `bare-metal` → `prod`, 또는 `GITOPS_ENV` 지정값)의 매니페스트 자동 동기화를 즉시 시작합니다. 기본 StorageClass(`local-path`)와 단일 노드용 Envoy Gateway `hostPort`(`80`, `443`) 구성은 GitOps 매니페스트에 포함되어 있습니다.

#### 사전 준비

1. [secrets/README.md](../secrets/README.md)에 따라 필수 시크릿(14개)을 클러스터에 적용합니다. 플레이북은 시크릿 값은 읽지 않고 이름 존재 여부만 확인하며, 누락 시 적용 전에 중단합니다.
2. 도메인 DNS 레코드가 노드의 공인 IP를 가리키고, 외부에서 `80`·`443` 포트로 접근할 수 있도록 준비합니다(AWS 보안 그룹 또는 공유기 포트포워딩). 클러스터 안에서 인증서를 따로 발급할 필요는 없으며, DNS와 `80` 포트가 열려 있으면 `cert-manager`가 Let's Encrypt HTTP-01 검증으로 TLS 인증서를 자동 발급합니다.

#### 실행

사전 준비가 끝나면 플레이북을 실행하고 Argo CD에서 하위 Application 동기화 상태를 확인합니다.

```bash
# AWS 환경
make ansible-gitops

# 베어메탈 환경
make ansible-gitops PLATFORM=bare-metal
```

## 검증

### 정적 검증

원격 노드에 접속하지 않고 EE 컨테이너 내부에서 인벤토리 변수 우선순위, 환경별 VIP 및 `etcd` 규칙, 4개 플레이북과 Kubespray 구문, preflight 어설션, 시크릿 예제 일치 여부를 검사합니다.

```bash
make ansible-verify
```

### 동작 검증

실제 노드 설치 후에는 플레이북 재실행 시 변경 유무, 재부팅 후 노드 `Ready` 복구, CoreDNS 및 Pod 간 통신, 베어메탈 환경의 API VIP 이동, Argo CD 상태를 추가로 확인합니다. `--check` 모드는 초기 클러스터 미설치 상태를 온전히 모사하지 못하며, 클러스터 업그레이드나 노드 추가·제거는 설치 플레이북 재실행이 아닌 별도 Kubespray 운영 절차를 따릅니다.
