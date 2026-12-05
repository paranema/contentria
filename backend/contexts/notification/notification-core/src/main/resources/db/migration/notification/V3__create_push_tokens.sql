CREATE TABLE push_tokens (
    id uuid NOT NULL,
    account_id uuid NOT NULL,
    token varchar(255) NOT NULL,
    platform varchar(16) NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT pk_push_tokens PRIMARY KEY (id),
    CONSTRAINT uq_push_tokens_token UNIQUE (token),
    CONSTRAINT ck_push_tokens_platform CHECK (platform IN ('IOS', 'ANDROID'))
);

CREATE INDEX idx_push_tokens_account_id ON push_tokens (account_id);
