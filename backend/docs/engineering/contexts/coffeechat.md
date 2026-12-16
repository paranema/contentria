# 커피챗 기술 설계

[01-domain.md](../../spec/contexts/coffeechat/domain.md)와 [02-usecases.md](../../spec/contexts/coffeechat/usecases.md)에 정의된 커피챗 설정, 신청·상태 전이, 비동기 채팅 및 실시간 전달 구조를 코드 계층과 데이터베이스에 배치한 방식을 다룹니다.

## 아키텍처

커피챗 컨텍스트(`contexts/coffeechat`)는 [02-context-architecture.md](../../engineering/02-context-architecture.md)의 **헥사고날 아키텍처**를 따릅니다.

| 설정 클래스 | 등록 대상 컴포넌트 | 로드 프로세스 |
| :--- | :--- | :--- |
| `CoffeeChatCoreConfiguration` | 엔티티, 리포지토리, 응용 서비스, 외부 컨텍스트 번역 어댑터(`member`, `publishing`, `interaction`), 아웃박스, SSE 브로커 | `apps/api` |
| `CoffeeChatWebConfiguration` | 설정·세션·메시지 REST 컨트롤러 및 SSE 스트림 컨트롤러 (`adapter/provided/web`) | `apps/api` |
| `CoffeeChatSchedulingConfiguration` | 7일 경과 미응답 신청 자동 만료 스케줄러 (`adapter/provided/scheduling`) | `apps/api` |

화면 렌더링에 필요한 상대방 표시 이름·사진(`member`), 블로그명·원본 게시글 제목(`publishing`)은 `apps/api`의 `CoffeeChatComposition` 계층에서 일괄 조합합니다.

## 데이터베이스 스키마

`coffeechat_migrator` 롤이 `coffeechat` 스키마를 소유하며 `api_app` 롤은 DML 권한만 가집니다. 애그리거트 간 물리적 외래키는 두지 않습니다.

| 테이블 | 주요 제약 조건 및 인덱스 | 용도 |
| :--- | :--- | :--- |
| `blog_settings` | `pk_blog_settings (blog_id)`, `ck_blog_settings_audience` | 블로그별 커피챗 활성 여부·자격·안내 문구 저장 |
| `sessions` | `uq_sessions_blog_guest_open` (`(blog_id, guest_id) WHERE status IN ('PENDING', 'ACTIVE')`) | 동일 블로그·독자 간 중복 열린 세션 생성 차단 |
| `sessions` | `ix_sessions_host_last_message`, `ix_sessions_guest_last_message` | 참여자별 대화함 최신 활동순 커서 페이징 |
| `sessions` | `ix_sessions_pending_expires_at` (`(expires_at) WHERE status = 'PENDING'`) | 만료 대상 대기 세션 스캔 |
| `messages` | `ix_messages_session_created_at` (`(session_id, created_at DESC, id DESC)`) | 대화방 메시지 최신순 커서 페이징 (30건 단위) |
| `outbox_event` | `ix_outbox_event_unpublished` | `coffeechat.session` 토픽 이벤트 아웃박스 릴레이 |

## 실시간 전송 및 알림 연동

- **실시간 수신 (SSE)**: 메시지 전송과 상태 변경은 일반 HTTP `POST`로 처리하고, 실시간 수신은 사용자 단위 단일 SSE 스트림(`GET /me/coffee-chats/stream`)으로 전달합니다. `CoffeeChatSseBroker`가 25초 주기로 주석 heartbeat를 전송하며 `SmartLifecycle`을 구현해 서버 종료 시 열려 있는 연결을 먼저 정리합니다.
- **인앱 알림 및 이메일**: `CoffeeChatRequested`, `CoffeeChatAccepted`, `CoffeeChatDeclined` 이벤트가 `coffeechat.session` 토픽으로 발행되면 `notification` 컨텍스트의 `CoffeeChatSessionConsumer`가 멱등 인박스를 통해 인앱 알림을 기록하고, 신청·수락 건에 대해서는 `member` 컨텍스트의 메일 발송 포트를 호출해 안내 메일을 전송합니다.
