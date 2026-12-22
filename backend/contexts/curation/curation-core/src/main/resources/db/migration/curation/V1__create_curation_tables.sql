-- GitHub Trending 일간 순위 스냅샷(30일 보관)과 저장소별 AI 요약 캐시를 저장합니다.

CREATE TABLE github_trending_entry
(
    id             UUID                     NOT NULL,
    trend_date     DATE                     NOT NULL,
    rank           SMALLINT                 NOT NULL,
    repo_full_name VARCHAR(255)             NOT NULL,
    repo_url       VARCHAR(512)             NOT NULL,
    description    TEXT,
    language       VARCHAR(64),
    total_stars    INTEGER                  NOT NULL DEFAULT 0,
    stars_today    INTEGER                  NOT NULL DEFAULT 0,
    forks          INTEGER                  NOT NULL DEFAULT 0,
    summary_ko     TEXT,
    tags           TEXT                     NOT NULL DEFAULT '',
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_github_trending_entry PRIMARY KEY (id),
    CONSTRAINT uq_github_trending_entry_date_rank UNIQUE (trend_date, rank),
    CONSTRAINT uq_github_trending_entry_date_repo UNIQUE (trend_date, repo_full_name)
);

CREATE INDEX idx_github_trending_entry_date_lang
    ON github_trending_entry (trend_date DESC, language, rank ASC);

CREATE TABLE github_repo_summary
(
    repo_full_name VARCHAR(255)             NOT NULL,
    summary_ko     TEXT                     NOT NULL,
    tags           TEXT                     NOT NULL DEFAULT '',
    summarized_at  TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_github_repo_summary PRIMARY KEY (repo_full_name)
);
