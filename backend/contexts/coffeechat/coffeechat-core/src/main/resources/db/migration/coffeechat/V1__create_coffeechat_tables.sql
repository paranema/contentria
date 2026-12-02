-- coffeechat 스키마의 초기 테이블과 제약 조건을 생성합니다.
-- 타 컨텍스트 및 다른 애그리거트에 대한 물리적 외래키(FK)는 두지 않습니다 (docs/architecture/04-database-structure.md).

CREATE TABLE blog_settings (
    blog_id    uuid                        NOT NULL,
    owner_id   uuid                        NOT NULL,
    enabled    boolean                     NOT NULL DEFAULT false,
    audience   varchar(20)                 NOT NULL DEFAULT 'ANYONE',
    intro      varchar(500),
    created_at timestamp(6) with time zone NOT NULL,
    updated_at timestamp(6) with time zone NOT NULL,
    CONSTRAINT pk_blog_settings PRIMARY KEY (blog_id),
    CONSTRAINT ck_blog_settings_audience CHECK (audience IN ('ANYONE', 'SUBSCRIBERS_ONLY'))
);

CREATE TABLE sessions (
    id                   uuid                        NOT NULL,
    blog_id              uuid                        NOT NULL,
    host_id              uuid                        NOT NULL,
    guest_id             uuid                        NOT NULL,
    origin_post_id       uuid,
    status               varchar(20)                 NOT NULL,
    pricing_type         varchar(20)                 NOT NULL DEFAULT 'FREE',
    application_message  varchar(1000)               NOT NULL,
    decline_reason       varchar(300),
    closed_by            uuid,
    expires_at           timestamp(6) with time zone NOT NULL,
    accepted_at          timestamp(6) with time zone,
    closed_at            timestamp(6) with time zone,
    host_last_read_at    timestamp(6) with time zone,
    guest_last_read_at   timestamp(6) with time zone,
    last_message_at      timestamp(6) with time zone NOT NULL,
    last_message_preview varchar(200),
    created_at           timestamp(6) with time zone NOT NULL,
    updated_at           timestamp(6) with time zone NOT NULL,
    CONSTRAINT pk_sessions PRIMARY KEY (id),
    CONSTRAINT ck_sessions_distinct_participants CHECK (host_id <> guest_id),
    CONSTRAINT ck_sessions_status CHECK (status IN ('PENDING', 'ACTIVE', 'COMPLETED', 'DECLINED', 'CANCELED', 'EXPIRED')),
    CONSTRAINT ck_sessions_pricing_type CHECK (pricing_type IN ('FREE', 'PAID'))
);

-- 동일 독자가 같은 블로그에 대기 중이거나 대화 중인 방을 중복 개설하지 못하도록 보장합니다.
CREATE UNIQUE INDEX uq_sessions_blog_guest_open
    ON sessions (blog_id, guest_id)
    WHERE status IN ('PENDING', 'ACTIVE');

-- 호스트 및 게스트 관점의 내 커피챗 목록 최신 활동순 조회 인덱스입니다.
CREATE INDEX ix_sessions_host_last_message ON sessions (host_id, last_message_at DESC, id DESC);
CREATE INDEX ix_sessions_guest_last_message ON sessions (guest_id, last_message_at DESC, id DESC);

-- 미응답 자동 만료 스케줄러가 만료 대상 PENDING 세션만 스캔하는 부분 인덱스입니다.
CREATE INDEX ix_sessions_pending_expires_at ON sessions (expires_at) WHERE status = 'PENDING';

CREATE TABLE messages (
    id         uuid                        NOT NULL,
    session_id uuid                        NOT NULL,
    sender_id  uuid                        NOT NULL,
    kind       varchar(20)                 NOT NULL,
    body       varchar(2000)               NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    CONSTRAINT pk_messages PRIMARY KEY (id),
    CONSTRAINT ck_messages_kind CHECK (kind IN ('TEXT', 'SYSTEM'))
);

CREATE INDEX ix_messages_session_created_at ON messages (session_id, created_at DESC, id DESC);

CREATE TABLE outbox_event (
    id             uuid                        NOT NULL,
    aggregate_type varchar(50)                 NOT NULL,
    aggregate_id   uuid                        NOT NULL,
    event_type     varchar(100)                NOT NULL,
    event_version  integer                     NOT NULL,
    payload        jsonb                       NOT NULL,
    occurred_at    timestamp(6) with time zone NOT NULL,
    published_at   timestamp(6) with time zone,
    CONSTRAINT pk_outbox_event PRIMARY KEY (id)
);

CREATE INDEX ix_outbox_event_unpublished ON outbox_event (occurred_at) WHERE published_at IS NULL;
