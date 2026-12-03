# Terraform (AWS)

Terraform을 사용하여 AWS 상에 Rocky Linux 10 기반의 Kubernetes 테스트 노드 환경을 프로비저닝하는 절차를 설명합니다.

## 아키텍처 개요

### 인프라 구성

기본 토폴로지는 서울 리전(`ap-northeast-2`)의 단일 가용 영역 내 EC2 인스턴스 환경입니다.

- **네트워크**: 전용 VPC(`/16`), 퍼블릭 서브넷(`/24`), 인터넷 게이트웨이 및 기본 라우팅 테이블
- **보안**: 웹 진입 인바운드(HTTP: 80, HTTPS: 443) 및 관리자 IP 전용 관리 포트(SSH: 22, Kubernetes API: 6443), EC2 Key Pair
- **컴퓨팅**: `t3.medium` 기본 인스턴스 (Standard Credit 모드, 변수로 조정 가능)
- **스토리지**: 노드별 암호화된 gp3 루트 볼륨 (기본 40 GiB)
- **IP 할당**: 노드별 공인 IPv4 및 고정 사설 IPv4

> [!NOTE]
> NAT Gateway, EIP 및 로드밸런서는 프로비저닝하지 않습니다. SSH와 Kubernetes API 접근은 보안 그룹에 등록된 관리자 IP로만 제한되며, 노드 간 통신은 사설 IP 대역을 통해 이루어집니다.

## 사전 준비

### 도구 요구사항

- Terraform 1.7 이상 (2.0 미만)
- AWS CLI v2 (`brew install awscli`)
- SSH 키 쌍 (`~/.ssh/contentria/id_ed25519`, `~/.ssh/contentria/id_ed25519.pub`)

### AWS 인증

저장소 코드에는 AWS 자격 증명을 포함하지 않습니다. AWS IAM Identity Center(SSO) 프로필로 로그인한 뒤 터미널 세션에 프로필 환경 변수를 지정합니다([Makefile](../../Makefile) 및 [mise.toml](../../mise.toml)은 기본값으로 `AWS_PROFILE=contentria`를 사용합니다).

```bash
aws sso login --profile contentria
export AWS_PROFILE=contentria
```

### 변수 파일 준비

예시 템플릿([terraform.example.tfvars](terraform.example.tfvars))을 복사하여 환경별 변수 파일(`terraform.<환경>.tfvars`)을 생성하고 필수 값(`ami_id`, `ami_owner_id`, `admin_cidrs`, `ssh_public_key`)을 입력합니다. 공식 AMI 및 공인 IP 조회 명령은 템플릿 파일 주석에 적혀 있으며, 생성한 변수 파일은 Git 추적에서 제외됩니다.

```bash
cd infra/terraform/aws
cp terraform.example.tfvars terraform.dev.tfvars
```

## 프로비저닝 절차

인프라 명령은 `infra/Makefile`의 단축 명령어를 사용하거나, Terraform CLI를 직접 실행할 수 있습니다.

### 방법 1. Makefile 사용 (권장)

`infra/` 디렉터리에서 `make` 명령어로 워크스페이스 선택과 변수 파일 매핑을 자동화합니다.

```bash
cd infra

# 1. 초기화 및 코드 검증
make tf-init
make tf-validate
make tf-test

# 2. dev 환경 실행 계획 수립 및 배포 (기본 ENV=dev)
make tf-plan ENV=dev
make tf-apply ENV=dev

# 3. Ansible 인벤토리 자동 추출 (ansible/inventories/aws/hosts.yml)
make tf-inventory
```

### 방법 2. Terraform CLI 직접 실행

```bash
cd infra/terraform/aws

# 1. 공급자 초기화 및 구문 검증
terraform init
terraform fmt -check -recursive
terraform validate
terraform test

# 2. dev 워크스페이스 선택 (없으면 생성)
terraform workspace select -or-create dev

# 3. dev 환경 실행 계획 수립 및 배포
terraform plan -var-file=terraform.dev.tfvars -out=dev.tfplan
terraform apply dev.tfplan

# 4. Ansible 인벤토리 파일 생성
terraform output -raw ansible_inventory > ../../ansible/inventories/aws/hosts.yml
```

### 노드 접속 확인

배포 완료 후 콘솔에 출력된(`make -C infra tf-output`) 노드의 공인 IP로 SSH 접속을 확인합니다.

```bash
ssh -i ~/.ssh/contentria/id_ed25519 rocky@<출력된_공인IP>
```

## 환경 관리

### 상태 파일 관리

- 환경 격리를 위해 **Terraform Workspace**(`dev` 등)를 사용합니다. 워크스페이스별 상태는 `terraform.tfstate.d/<환경>/` 하위에 분리 보관됩니다.
- 팀 협업 또는 지속적 배포 환경에서는 원격 백엔드(S3 버킷 및 DynamoDB 락 테이블)로 마이그레이션하여 관리합니다.
- `terraform.*.tfvars`, `*.tfplan`, `*.tfstate` 및 추출된 `hosts.yml` 파일은 Git 버전 관리에서 제외됩니다.

### 리소스 삭제

테스트 완료 후 과금을 방지하기 위해 프로비저닝된 모든 AWS 리소스를 삭제합니다.

```bash
# Makefile 사용 시
make -C infra tf-destroy ENV=dev

# Terraform CLI 직접 사용 시
cd infra/terraform/aws
terraform workspace select dev
terraform destroy -var-file=terraform.dev.tfvars
```
