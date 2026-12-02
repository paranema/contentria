# 로컬 개발 환경 실행

로컬 환경에서 백엔드 애플리케이션(`api`, `worker`, `batch`)을 구동하고 통합 테스트를 실행할 때 필요한 인프라 컨테이너, 외부 스토리지 설정 및 런타임 요구사항을 설명합니다.

## 사전 요구사항

| 항목 | 용도 | 비고 |
| --- | --- | --- |
| JDK 25 | 백엔드 컴파일 및 실행 | [backend/mise.toml](../../mise.toml) (`temurin-25`) 기준 |
| Docker | 로컬 인프라(`compose.yaml`) 및 통합 테스트(Testcontainers) 실행 | Docker Desktop 또는 Colima |
| `ffmpeg`, `ffprobe` | `apps/worker` 로컬 구동 시 영상 변환 및 메타데이터 분석 | `apps/worker`를 로컬에서 직접 띄울 때만 필요 (`brew install ffmpeg`) |

## 환경 변수 준비

각 실행 모듈은 해당 디렉터리의 `.env.sample`에 필요한 환경 변수 목록을 정의합니다. 로컬 실행 전에 `.env`로 복사해 비어 있는 값을 채웁니다. `.env` 파일은 Git 추적 및 이미지 빌드 컨텍스트에서 제외됩니다.

| 프로세스 | 샘플 파일 경로 | 주요 로컬 기본값 |
| --- | --- | --- |
| `apps/api` | [apps/api/.env.sample](../../apps/api/.env.sample) | `MEMBER_RECAPTCHA_MODE=off`, `MEMBER_MAIL_MODE=log`, `MEMBER_COOKIE_SECURE=false` |
| `apps/worker` | [apps/worker/.env.sample](../../apps/worker/.env.sample) | 로컬 Compose DB(`15432`) 및 `FFMPEG_PATH=ffmpeg`, `FFPROBE_PATH=ffprobe` |
| `apps/batch` | [apps/batch/.env.sample](../../apps/batch/.env.sample) | 로컬 Compose DB(`15432`) 및 개발용 R2 버킷 |
| `apps/migrator` | [apps/migrator/.env.sample](../../apps/migrator/.env.sample) | 로컬에서는 Compose의 `migrate` 컨테이너가 대신 수행 |

## 로컬 인프라 컨테이너 (`compose.yaml`)

`apps/api`는 `spring-boot-docker-compose`(`developmentOnly`)를 통해 [apps/api/compose.yaml](../../apps/api/compose.yaml)에 정의된 로컬 인프라를 자동으로 기동·종료합니다. 이 의존성은 실행 JAR나 테스트 클래스패스에는 포함되지 않습니다.

| 서비스 | 호스트 바인딩 | 역할 |
| --- | --- | --- |
| `postgres` | `127.0.0.1:15432` | 최초 기동 시 `infra/database` 스크립트로 운영과 동일한 DB 계정(Role)과 7개 스키마를 생성합니다. 로컬에서는 비밀번호 없이(`trust`) 접속하되 계정별 권한 제약은 운영과 동일합니다. |
| `migrate` | 없음 (일회성) | 기동할 때마다 소스 트리의 마이그레이션 SQL을 컨텍스트별 계정으로 적용합니다. 완료되어야 API 서버가 시작됩니다. |
| `kafka` | `127.0.0.1:19092` | 브로커와 컨트롤러를 겸하는 단일 노드 KRaft 브로커로 동작합니다. |
| `kafka-ui` | `127.0.0.1:18080` | 브라우저(`http://localhost:18080`)에서 토픽, 메시지, 컨슈머 그룹을 조회합니다. |

- **포트 및 루프백 격리**: 로컬 PC의 기본 PostgreSQL(`5432`)·Kafka(`9092`)와 충돌하지 않도록 기본 포트에 `10000`을 더한 포트를 사용하며 `127.0.0.1`에만 바인딩합니다.
- **슈퍼유저 자동 연결 비활성화**: Spring Boot의 PostgreSQL 서비스 자동 연결을 켜면 슈퍼유저 계정으로 덮어써져 `api_app` 롤의 최소 권한 제약이 우회되므로 `org.springframework.boot.ignore: "true"` 라벨로 자동 연결을 막고 `.env`의 `api_app` 접속 정보를 사용합니다.
- **수동 기동 및 초기화**: `docker compose -f apps/api/compose.yaml up -d`로 컨테이너를 미리 띄워 두면 애플리케이션 종료 시에도 컨테이너가 유지되며, `apps/worker`나 `apps/batch`도 같은 DB에 접속할 수 있습니다. 데이터를 초기화하려면 `docker compose -f apps/api/compose.yaml down -v`를 실행합니다.

## 미디어 스토리지 (개발용 Cloudflare R2)

R2 업로드 알림이 Cloudflare Queues로 전달되는 파이프라인은 로컬 컨테이너(MinIO 등)로 동일하게 재현되지 않으므로, 로컬 개발 시에도 운영과 분리된 개발 전용 R2 버킷(예: `contentria-media-dev`)을 사용합니다. 단, 자동화된 통합 테스트는 외부 네트워크 의존 없이 독립 실행되도록 Testcontainers MinIO를 사용합니다.

| 개발용 R2 버킷 설정 항목 | 목적 |
| --- | --- |
| 개발 버킷 전용 Object Read & Write API 토큰 | 로컬 `.env` 토큰이 유출되더라도 운영 버킷에 영향을 주지 않도록 격리합니다. |
| 공개 접근 도메인 (`r2.dev` 또는 커스텀 도메인) | `MEDIA_PUBLIC_BASE_URL`로 이미지 및 변환된 HLS 세그먼트를 조회합니다. |
| CORS 설정 (`Origin`: `http://localhost:3000`, `Methods`: `PUT`, `AllowedHeaders`: `Content-Type`) | 브라우저에서 Presigned URL로 원본 이미지·영상을 R2에 직접 업로드할 수 있도록 허용합니다. |
| 개발 전용 Cloudflare Queue 및 이벤트 알림 연결 | 로컬 업로드 알림을 운영 워커가 소비하지 않도록 큐를 분리합니다 ([cloudflare-video-pipeline.md](cloudflare-video-pipeline.md)). |

## 프로세스별 로컬 실행 명령어

모든 명령어는 `backend/` 디렉터리 기준입니다.

```bash
# 1. API 서버 실행 (compose.yaml 컨테이너 자동 기동 포함)
set -a; . apps/api/.env; set +a
./gradlew :apps:api:bootRun

# 2. 영상 변환 워커 실행 (사전에 postgres·migrate 기동 및 ffmpeg 설치 필요)
set -a; . apps/worker/.env; set +a
./gradlew :apps:worker:bootRun

# 3. 배치 잡 단발 실행 (--spring.batch.job.name 인자 필수)
set -a; . apps/batch/.env; set +a
./gradlew :apps:batch:bootRun --args='--spring.batch.job.name=mediaImageCleanup'
```

IntelliJ IDEA에서 실행할 때는 실행 구성(Run Configuration)에 `.env` 파일을 연결하거나, 로컬 시스템 환경 변수에 값이 잡혀 있는지 확인합니다.

## Colima 환경의 Testcontainers 소켓 설정

macOS에서 Docker Desktop 대신 Colima를 사용하는 경우, `./gradlew test` 또는 `./gradlew build` 실행 전에 Testcontainers가 Docker 소켓 경로를 찾을 수 있도록 아래 환경 변수를 지정합니다.

```bash
export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```
