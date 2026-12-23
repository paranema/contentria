# Contentria Backend

바운디드 컨텍스트를 최상위 축으로 구성한 모듈러 모놀리스 백엔드입니다. 추후 필요에 따라 특정 컨텍스트를 독립된 서비스로 분리할 수 있도록 설계했습니다.
설계 문서의 전체 목차와 추천 읽기 순서는 [docs/README.md](docs/README.md)에 정리되어 있습니다.

## 컨텍스트 구성

| 컨텍스트                                                      | 아키텍처 패턴 | 담당 도메인                                                                   |
| ------------------------------------------------------------- | ------------- | ----------------------------------------------------------------------------- |
| [member](docs/spec/contexts/member/README.md) (회원)               | 헥사고날      | 회원가입, 로그인(이메일 인증 코드, 비밀번호, Google OAuth), 세션 관리, 프로필 |
| [publishing](docs/spec/contexts/publishing/README.md) (출판)       | 헥사고날      | 블로그 개설·삭제, 카테고리 관리, 게시글 작성·발행 및 공개 조회                |
| [interaction](docs/spec/contexts/interaction/README.md) (상호작용) | 레이어드      | 블로그 구독, 게시글 좋아요 및 댓글                                            |
| [notification](docs/spec/contexts/notification/README.md) (알림)   | 레이어드      | 새 글·새 댓글·커피챗 알림 생성, 메일 발송 및 알림함 조회                      |
| [media](docs/spec/contexts/media/README.md) (미디어)               | 헥사고날      | 이미지·영상 업로드, 파일 검증, HLS 변환, 게시글 연결 및 미사용 파일 정리      |
| [analytics](docs/spec/contexts/analytics/README.md) (분석)         | 레이어드      | 방문 기록 수집, 일별 통계 집계, 조회수 관리                                   |
| [coffeechat](docs/spec/contexts/coffeechat/README.md) (커피챗)     | 헥사고날      | 블로그별 커피챗 설정, 1:1 신청·수락·거절·종료 관리 및 실시간 메시지 대화      |
| [curation](docs/adr/0004-curation-github-trends-batch-and-llm-port.md) (큐레이션) | 헥사고날      | GitHub Trending 일간 수집, AI 요약 캐싱, 전일 대비 순위 변동 저장 및 공개 조회 |

컨텍스트 경계를 나눈 기준은 [docs/spec/02-bounded-contexts.md](docs/spec/02-bounded-contexts.md)에서, 컨텍스트별 내부 아키텍처 선정 이유는 [docs/engineering/02-context-architecture.md](docs/engineering/02-context-architecture.md)에서 확인할 수 있습니다.

## 디렉터리 구조

```text
backend/
├── build-logic/                 Gradle 컨벤션 플러그인
├── gradle/                      의존성 버전 카탈로그(libs.versions.toml), Gradle Wrapper
├── shared-kernel/               모든 컨텍스트가 공유하는 공통 기반 모듈 (식별자, 예외, 영속성 기반)
├── platform/
│   ├── messaging/               Transactional Outbox, Relay, Inbox (Kafka 연동)
│   └── architecture-rules/      아키텍처 규칙 검증 모듈 (ArchUnit 테스트 전용)
├── contexts/
│   └── <컨텍스트>/
│       ├── <컨텍스트>-api/      외부 컨텍스트에 노출하는 공개 인터페이스 모듈
│       └── <컨텍스트>-core/     컨텍스트 내부 구현 모듈 (도메인, 유스케이스, 어댑터, 마이그레이션)
├── apps/                        컨텍스트를 조립하여 프로세스로 실행하는 애플리케이션 모듈
│   ├── api/                     HTTP API 서버
│   ├── batch/                   배치 애플리케이션
│   ├── worker/                  영상 변환 워커
│   └── migrator/                컨텍스트별 Flyway DB 마이그레이션 실행기
└── docs/                        아키텍처 및 도메인 설계 문서
```

각 모듈의 상세 구조는 [docs/engineering/01-module-structure.md](docs/engineering/01-module-structure.md)에 정리되어 있습니다.

## 모듈 의존 관계

| 모듈                                      | 유형                         | 의존 대상 모듈                                                       |
| ----------------------------------------- | ---------------------------- | -------------------------------------------------------------------- |
| `shared-kernel`                           | 라이브러리                   | 없음                                                                 |
| `platform:messaging`                      | 라이브러리                   | `shared-kernel`                                                      |
| `platform:architecture-rules`             | 테스트 전용 라이브러리       | 없음 (ArchUnit)                                                      |
| `contexts:*:*-api`                        | 라이브러리                   | `shared-kernel`                                                      |
| `contexts:member:member-core`             | 라이브러리                   | `member-api`                                                         |
| `contexts:publishing:publishing-core`     | 라이브러리                   | `publishing-api`, `member-api`, `media-api`, `messaging`             |
| `contexts:interaction:interaction-core`   | 라이브러리                   | `interaction-api`, `member-api`, `publishing-api`, `messaging`       |
| `contexts:notification:notification-core` | 라이브러리                   | `notification-api`, `member-api`, `publishing-api`, `interaction-api`, `coffeechat-api`, `messaging` |
| `contexts:media:media-core`               | 라이브러리                   | `media-api`                                                                                          |
| `contexts:analytics:analytics-core`       | 라이브러리                   | `analytics-api`, `publishing-api`                                                                    |
| `contexts:coffeechat:coffeechat-core`     | 라이브러리                   | `coffeechat-api`, `member-api`, `publishing-api`, `interaction-api`, `messaging`                     |
| `contexts:curation:curation-core`         | 라이브러리                   | `curation-api`                                                                                       |
| `apps:api`                                | 실행 모듈 (API 서버)         | 8개 컨텍스트의 `-core`, `messaging`                                                                  |
| `apps:batch`                              | 실행 모듈 (배치)             | `media-core`, `analytics-core`, `curation-core`                                                      |
| `apps:worker`                             | 실행 모듈 (상주 워커)        | `media-core`                                                                                         |
| `apps:migrator`                           | 실행 모듈 (마이그레이션 Job) | 8개 컨텍스트의 `-core` (마이그레이션 SQL만 참조, `runtimeOnly`)                                      |

- 모든 `-core` 모듈은 `shared-kernel`을 기본으로 의존합니다.
- `-core` 모듈끼리는 직접 의존할 수 없으며, 다른 컨텍스트를 참조할 때는 반드시 상대 컨텍스트의 `-api` 모듈만 의존해야 합니다. 이 규칙은 빌드 시 ArchUnit 테스트로 검증합니다.

## 컨텍스트 간 통신

| 통신 방식                 | 주요 사용처                                               | 설계 규칙                                                                                                                                                                   |
| ------------------------- | --------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 비동기 이벤트             | 게시글 발행·삭제, 댓글 작성                               | 발행 측은 비즈니스 로직과 동일한 트랜잭션에서 Outbox 테이블에 기록하고, Relay가 Kafka로 발행합니다. 수신 측은 Inbox 테이블을 통해 중복 처리를 방지합니다.                   |
| 동기 조회 및 명령         | 게시글 공개 여부 확인, 회원 정보 조회, 게시글 미디어 연결 | 상대 컨텍스트의 `-api` 포트를 호출합니다. 단일 JVM 내에서 동작하더라도 원격 호출을 전제로 설계하며, 외부 컨텍스트 호출은 각 컨텍스트의 번역 계층(ACL) 한 곳으로 격리합니다. |
| 데이터 조합 (Composition) | 블로그 대시보드, 게시글 영상 정보 조합                    | 단일 화면 응답을 위해 여러 컨텍스트의 데이터를 조합해야 하는 경우 `apps/api`의 `composition` 계층에서 처리합니다.                                                           |

상세한 통신 규칙은 [docs/engineering/03-context-integration.md](docs/engineering/03-context-integration.md)를 참고해 주세요.

## 애플리케이션 프로세스

| 프로세스        | 역할                                                                                         | PostgreSQL 계정 (Role) | 외부 의존성                                                  |
| --------------- | -------------------------------------------------------------------------------------------- | ---------------------- | ------------------------------------------------------------ |
| `apps/api`      | HTTP API 제공, Outbox 이벤트 릴레이, 이벤트 소비                                             | `api_app`              | PostgreSQL, Kafka, Cloudflare R2, SMTP, Google OAuth         |
| `apps/batch`    | 단발성 배치 작업 실행 (`mediaImageCleanup`, `mediaVideoCleanup`, `analyticsDailyStatistics`, `curationGithubTrends`) | `batch_app`            | PostgreSQL, Cloudflare R2, GitHub, OpenAI API                |
| `apps/worker`   | Cloudflare Queues에서 R2 업로드 이벤트 알림을 가져와(Pull) 영상을 HLS로 변환                 | `worker_app`           | PostgreSQL, Cloudflare R2, Cloudflare Queues, FFmpeg·FFprobe |
| `apps/migrator` | 컨텍스트별 마이그레이션 전용 계정으로 Flyway 스키마 마이그레이션 실행                        | `<컨텍스트>_migrator`  | PostgreSQL                                                   |

`apps/api`는 로컬 구동 시 [apps/api/compose.yaml](apps/api/compose.yaml)의 인프라 컨테이너(PostgreSQL, Flyway, Kafka)를 자동으로 기동하며, `apps/batch`는 실행할 Job 이름을 인자로 전달해 기동합니다. 로컬 Compose 포트 구성, 개발용 R2·CORS 설정, 프로세스별 실행 절차는 [docs/operations/local-development.md](docs/operations/local-development.md)를 참고해 주세요.

```bash
set -a; . apps/api/.env; set +a
./gradlew :apps:api:bootRun
./gradlew :apps:batch:bootRun --args='--spring.batch.job.name=mediaImageCleanup'
```

### 설정

각 프로세스가 사용하는 환경 변수 목록은 해당 앱 디렉터리의 `.env.sample`에 정의되어 있습니다.

| 프로세스        | 환경 변수 샘플 파일                                    |
| --------------- | ------------------------------------------------------ |
| `apps/api`      | [apps/api/.env.sample](apps/api/.env.sample)           |
| `apps/batch`    | [apps/batch/.env.sample](apps/batch/.env.sample)       |
| `apps/worker`   | [apps/worker/.env.sample](apps/worker/.env.sample)     |
| `apps/migrator` | [apps/migrator/.env.sample](apps/migrator/.env.sample) |

- **로컬 환경**: `.env.sample`을 같은 폴더의 `.env`로 복사해 값을 채워 사용합니다. `.env` 파일은 Git 추적 및 컨테이너 이미지 빌드 대상에서 제외됩니다.
- **운영 환경**: 민감한 시크릿 값은 Kubernetes `Secret`으로, 일반 설정값은 `ConfigMap`으로 주입합니다.
- **환경 변수 정합성 검증**: 각 앱의 `EnvSampleTest`가 `application.yml`(`migrator`는 `main`)에서 참조하는 환경 변수와 `.env.sample`의 항목이 일치하는지 검증합니다. 새로운 환경 변수를 추가할 때는 `.env.sample`에도 함께 반영해야 빌드가 통과합니다.

## 빌드 및 테스트

JDK 버전은 [mise.toml](mise.toml) 설정(`temurin-25`)을 따릅니다.

```bash
./gradlew build
```

통합 테스트는 Testcontainers를 통해 실제 인프라 컨테이너를 기동하므로 Docker가 실행 중이어야 합니다(Colima 환경 소켓 설정은 [local-development.md](docs/operations/local-development.md#colima-환경의-testcontainers-소켓-설정) 참고).

| 컨테이너 이미지                     | 테스트 대상                                                                  |
| ----------------------------------- | ---------------------------------------------------------------------------- |
| `postgres:17`                       | Flyway 마이그레이션, 리포지토리, 애플리케이션 통합 테스트                    |
| `apache/kafka:4.1.0`                | `apps/api`의 이벤트 발행·소비 흐름                                           |
| `cgr.dev/chainguard/minio:latest`   | 스토리지 어댑터, 파일 업로드, 미사용 파일 정리 배치, 영상 변환 (S3 호환 API) |
| `jrottenberg/ffmpeg:7.1-ubuntu2404` | `apps/worker`의 실제 영상 인코딩 및 썸네일 추출                              |

## 데이터베이스

`contentria` 데이터베이스를 사용합니다.
컨텍스트마다 독립된 스키마를 두며, 각 스키마는 해당 컨텍스트의 마이그레이션 전용 계정(`<컨텍스트>_migrator`)이 소유합니다. 애플리케이션 실행 계정(`*_app`)에는 데이터 조회·수정(DML) 권한만 부여하고, 컨텍스트 간 물리적 외래키(FK)는 두지 않습니다.

| 순서 | 작업 내용                                                | 스크립트 및 모듈 위치                         |
| ---- | -------------------------------------------------------- | --------------------------------------------- |
| 1    | 데이터베이스 및 계정(Role) 생성 (슈퍼유저, 최초 1회)     | `infra/database/01-database-and-roles.sql`    |
| 2    | 컨텍스트별 스키마 생성 및 권한 부여 (슈퍼유저, 최초 1회) | `infra/database/02-schemas-and-grants.sql`    |
| 3    | 스키마 마이그레이션 실행 (배포 시마다 실행)              | `apps/migrator`                               |

상세한 데이터베이스 및 영속성 규칙은 [docs/engineering/04-database-structure.md](docs/engineering/04-database-structure.md)에 정리되어 있습니다.
