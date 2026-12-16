# publishing 컨텍스트 (출판)

블로그, 카테고리, 게시글의 작성과 발행을 담당하는 핵심(Core) 서브도메인입니다.

| 애그리거트     | 내부 구성 요소                   | 공개 범위                                                |
| -------------- | -------------------------------- | -------------------------------------------------------- |
| `Blog`         | 없음                             | 전체 공개                                                |
| `CategoryTree` | `Category`                       | 전체 공개                                                |
| `Post`         | `PostSlug` (현재 슬러그 및 이력) | 발행된 게시글은 전체 공개, 나머지는 블로그 소유자만 조회 |

- **내부 아키텍처: 헥사고날.** 게시글 발행 상태 전이, 슬러그(slug) 이력 관리, 카테고리 트리 제약, 소유권 검증 등 도메인 규칙이 가장 풍부한 핵심 컨텍스트이므로 헥사고날 아키텍처를 적용합니다([architecture/02-context-architecture.md](../../architecture/02-context-architecture.md) 참고).
- **모듈 위치**: `backend/contexts/publishing/` (`publishing-api`, `publishing-core`)
- **이벤트 발행**: 아웃박스(`publishing.outbox_event`)에 기록된 도메인 이벤트는 `platform/messaging`의 릴레이가 Kafka `publishing.post` 토픽으로 전달합니다.

## 문서 목록

| 문서                                             | 다루는 내용                                                       |
| ------------------------------------------------ | ----------------------------------------------------------------- |
| [01-domain.md](01-domain.md)                     | 블로그·카테고리·게시글 핵심 용어, 기본 원칙 및 정책 기준값        |
| [02-usecases.md](02-usecases.md)                 | 블로그 개설·삭제, 카테고리 편집, 게시글 작성·발행·삭제·slug 흐름  |
| [03-technical-design.md](03-technical-design.md) | 계층별 배치, 애그리거트 경계, DB 스키마·제약 및 이벤트 기술 설계  |

- `01-domain.md`와 `02-usecases.md`는 내부 아키텍처와 무관하게 도메인 불변식과 제품 동작 흐름만 정의합니다.
- `03-technical-design.md`는 앞선 규칙을 실제 코드 계층과 DB에 어떻게 배치했는지 기록하며, 내부 아키텍처나 기술 구현이 바뀌면 `03-technical-design.md`만 수정합니다.

## 관련 문서

| 문서                                                                                   | 다루는 내용                                                                               |
| -------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| [strategic/03-bounded-contexts.md](../../strategic/03-bounded-contexts.md)             | 블로그·카테고리·게시글을 한 컨텍스트로 묶은 배경, 조회수와 좋아요 수를 분리한 이유        |
| [strategic/04-context-map.md](../../strategic/04-context-map.md)                       | 회원·미디어·상호작용·알림 컨텍스트와의 연동 관계 및 `PostPublished`, `PostDeleted` 이벤트 |
| [architecture/03-context-integration.md](../../architecture/03-context-integration.md) | 컨텍스트 간 동기 호출 원칙과 트랜잭셔널 아웃박스 패턴                                     |
