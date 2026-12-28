-- 홈·큐레이션·채용 등 블로그 외 플랫폼 주요 메뉴의 방문 기록과 일별 통계 테이블입니다.
CREATE TABLE platform_visits (
    id            uuid                        NOT NULL,
    page_key      varchar(32)                 NOT NULL,
    visitor_key   varchar(64)                 NOT NULL,
    referrer_host varchar(255),
    visited_at    timestamp(6) with time zone NOT NULL,
    CONSTRAINT pk_platform_visits PRIMARY KEY (id),
    CONSTRAINT ck_platform_visits_visitor_key CHECK (visitor_key ~ '^[0-9a-f]{64}$')
);

CREATE INDEX ix_platform_visits_dedup ON platform_visits (page_key, visitor_key, visited_at);
CREATE INDEX ix_platform_visits_visited_at ON platform_visits (visited_at);

CREATE TABLE platform_daily_statistics (
    id            uuid                        NOT NULL DEFAULT gen_random_uuid(),
    page_key      varchar(32)                 NOT NULL,
    stat_date     date                        NOT NULL,
    visitors      bigint                      NOT NULL,
    views         bigint                      NOT NULL,
    aggregated_at timestamp(6) with time zone NOT NULL,
    CONSTRAINT pk_platform_daily_statistics PRIMARY KEY (id),
    CONSTRAINT uq_platform_daily_statistics_page_date UNIQUE (page_key, stat_date),
    CONSTRAINT ck_platform_daily_statistics_counts CHECK (visitors >= 0 AND views >= visitors)
);

CREATE INDEX ix_platform_daily_statistics_stat_date ON platform_daily_statistics (stat_date);
