-- Hacker News 일간 개발 뉴스 스냅샷(30일 보관)과 항목별 한국어 AI 요약 캐시를 저장합니다.

CREATE TABLE hacker_news_entry
(
    id            UUID                     NOT NULL,
    trend_date    DATE                     NOT NULL,
    rank          SMALLINT                 NOT NULL,
    previous_rank SMALLINT,
    hn_item_id    BIGINT                   NOT NULL,
    title_en      TEXT                     NOT NULL,
    title_ko      TEXT,
    article_url   VARCHAR(1024)            NOT NULL,
    source_domain VARCHAR(255)             NOT NULL,
    hn_url        VARCHAR(255)             NOT NULL,
    score         INTEGER                  NOT NULL DEFAULT 0,
    comment_count INTEGER                  NOT NULL DEFAULT 0,
    category      VARCHAR(32)              NOT NULL DEFAULT '기타',
    summary_ko    TEXT,
    tags          TEXT                     NOT NULL DEFAULT '',
    posted_at     TIMESTAMP WITH TIME ZONE,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_hacker_news_entry PRIMARY KEY (id),
    CONSTRAINT uq_hacker_news_entry_date_rank UNIQUE (trend_date, rank),
    CONSTRAINT uq_hacker_news_entry_date_item UNIQUE (trend_date, hn_item_id)
);

CREATE INDEX idx_hacker_news_entry_date_cat
    ON hacker_news_entry (trend_date DESC, category, rank ASC);

CREATE TABLE hacker_news_summary
(
    hn_item_id    BIGINT                   NOT NULL,
    title_ko      TEXT                     NOT NULL,
    summary_ko    TEXT                     NOT NULL,
    category      VARCHAR(32)              NOT NULL DEFAULT '기타',
    tags          TEXT                     NOT NULL DEFAULT '',
    summarized_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_hacker_news_summary PRIMARY KEY (hn_item_id)
);
