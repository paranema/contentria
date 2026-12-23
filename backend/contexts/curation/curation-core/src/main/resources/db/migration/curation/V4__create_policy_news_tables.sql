-- 대한민국 정책브리핑 일간 정책뉴스 스냅샷(30일 보관)과 항목별 핵심 요약 캐시를 저장합니다.

CREATE TABLE policy_news_entry
(
    id           UUID                     NOT NULL,
    trend_date   DATE                     NOT NULL,
    rank         SMALLINT                 NOT NULL,
    news_id      VARCHAR(64)              NOT NULL,
    title        TEXT                     NOT NULL,
    ministry     VARCHAR(128)             NOT NULL DEFAULT '대한민국 정부',
    article_url  VARCHAR(1024)            NOT NULL,
    category     VARCHAR(32)              NOT NULL DEFAULT '행정·기타',
    summary_ko   TEXT,
    tags         TEXT                     NOT NULL DEFAULT '',
    published_at TIMESTAMP WITH TIME ZONE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_policy_news_entry PRIMARY KEY (id),
    CONSTRAINT uq_policy_news_entry_date_rank UNIQUE (trend_date, rank),
    CONSTRAINT uq_policy_news_entry_date_news UNIQUE (trend_date, news_id)
);

CREATE INDEX idx_policy_news_entry_date_cat
    ON policy_news_entry (trend_date DESC, category, rank ASC);

CREATE TABLE policy_news_summary
(
    news_id       VARCHAR(64)              NOT NULL,
    summary_ko    TEXT                     NOT NULL,
    category      VARCHAR(32)              NOT NULL DEFAULT '행정·기타',
    tags          TEXT                     NOT NULL DEFAULT '',
    summarized_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_policy_news_summary PRIMARY KEY (news_id)
);
