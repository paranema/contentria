# 백엔드 문서

백엔드 문서 체계는 **무엇을 만드는가(What)**, **어떻게 구현하는가(How)**, **왜 그렇게 결정했는가(Why)**, **어떻게 실행·운영하는가(Run)** 네 영역으로 구분합니다.

## 문서 구성

각 최상위 디렉터리는 하나의 질문에만 답하며, `spec/`에는 구현 세부를 적지 않고 `adr/`에는 시간순 의사결정 이력만 남깁니다.

| 영역 | 디렉터리                              | 다루는 내용                                                                         |
| :--- | :------------------------------------ | :---------------------------------------------------------------------------------- |
| What | [spec/](spec/README.md)               | 기술·구현과 무관한 서비스 개요, 컨텍스트 경계·맵, 컨텍스트별 용어·도메인·유스케이스 |
| How  | [engineering/](engineering/README.md) | Gradle 모듈, 내부 아키텍처, 이벤트·DB 격리, 보안·로깅 규약, 컨텍스트별 기술 설계    |
| Why  | [adr/](adr/README.md)                 | 대안 비교와 트레이드오프를 담은 불변 아키텍처 결정 기록                             |
| Run  | [operations/](operations/)            | 로컬 개발 환경 구동, 컨테이너 이미지 빌드, Cloudflare 영상 파이프라인 운영          |

## 디렉터리 구조

```text
backend/docs/
├── README.md
│
├── spec/                                      # What: 기술·구현과 무관한 제품·도메인 스펙
│   ├── README.md
│   ├── 01-domain-overview.md                  # 서비스 개요, 서브도메인 분류, 공통 용어
│   ├── 02-bounded-contexts.md                 # 컨텍스트 분리 기준 및 소유 경계
│   ├── 03-context-map.md                      # 컨텍스트 간 협력·이벤트·조회 관계
│   └── contexts/
│       ├── member/
│       │   ├── README.md
│       │   ├── glossary.md                    # 컨텍스트 표준 어휘와 상태 용어
│       │   ├── domain.md                      # 기본 원칙, 불변식, 정책 기준
│       │   └── usecases.md                    # 주요 흐름, 외부 사건 대응, 보류 항목
│       ├── publishing/                        # (이하 6개 컨텍스트 동일 구조)
│       ├── interaction/
│       ├── media/
│       ├── analytics/
│       ├── notification/
│       └── coffeechat/
│
├── engineering/                               # How: 백엔드 구조·규약·컨텍스트별 기술 설계
│   ├── README.md
│   ├── 01-module-structure.md                 # Gradle 모듈 구성, 의존 규칙, apps/* 조립
│   ├── 02-context-architecture.md             # 헥사고날·레이어드 선정 기준, ArchUnit
│   ├── 03-context-integration.md              # 동기 조회, Kafka Outbox·Inbox, 트랜잭션 경계
│   ├── 04-database-structure.md               # 컨텍스트별 스키마·Role 격리, Flyway
│   ├── security.md                            # JWT·리프레시 토큰·쿠키 인증 체계
│   ├── logging.md                             # SLF4J 로그 레벨·형식 규약
│   └── contexts/                              # 컨텍스트별 DB 스키마·포트·트랜잭션 기술 설계
│       ├── member.md
│       ├── publishing.md
│       ├── interaction.md
│       ├── media.md
│       ├── analytics.md
│       ├── notification.md
│       └── coffeechat.md
│
├── adr/                                       # Why: 주요 기술·설계 의사결정 기록 (불변)
│   ├── README.md
│   ├── template.md
│   ├── 0001-media-upload-security-hardening.md
│   └── 0002-refresh-token-concurrent-refresh.md
│
├── operations/                                # Run: 로컬 실행, 이미지 빌드, 외부 인프라 운영
│   ├── local-development.md
│   ├── container-images.md
│   └── cloudflare-video-pipeline.md
│
└── version/                                   # 이전 버전 문서 구조 보관 (비교 참고용)
    └── 01/
```

## 문서 의존 관계

상위 개념이 하위 설계의 전제가 되며, `adr/`과 `operations/`는 필요할 때 참조합니다.

```text
spec/ (01-domain-overview → 02-bounded-contexts → 03-context-map)
  └──▶ spec/contexts/<컨텍스트>/ (glossary → domain → usecases)
         └──▶ engineering/ (01~04, security, logging)
                └──▶ engineering/contexts/<컨텍스트>.md
```

## 관리 원칙

새 문서를 추가하거나 기존 문서를 갱신할 때 아래 기준을 따릅니다.

| 판단 기준                                                   | 배치 위치                                                |
| :---------------------------------------------------------- | :------------------------------------------------------- |
| 구현 기술이 바뀌어도 유지되는 도메인·제품 규칙인가?         | `spec/` 또는 `spec/contexts/<컨텍스트>/`                 |
| 모듈, 계층, DB, 메시징, 보안, 로깅 등 백엔드 구현 규칙인가? | `engineering/` 또는 `engineering/contexts/<컨텍스트>.md` |
| 대안을 비교해 내린 주요 기술·설계 결정 이력인가?            | `adr/` (`NNNN-kebab-case.md`)                            |
| 로컬 구동, 이미지 빌드, 외부 서비스 설정 절차인가?          | `operations/`                                            |

- **스펙과 구현 분리**: `spec/` 문서에는 프레임워크, 모듈 경로, 테이블·인덱스 이름을 적지 않습니다.
- **불변 ADR**: `adr/` 문서는 채택 후 본문을 수정하지 않습니다. 결정을 바꿀 때는 기존 ADR 상태만 `Superseded by NNNN`으로 갱신하고 새 ADR을 추가합니다.
- **코드 주석 분리**: 구현 코드 주석에는 일반 문서 경로를 적지 않고, 핵심 의사결정 지점에만 불변 ADR 번호(`ADR-0001`)를 표기합니다.
- **문서 간 참조 동기화**: 문서 경로를 이동하거나 파일명을 바꿀 때는 다른 문서의 상대 링크를 함께 수정합니다.
