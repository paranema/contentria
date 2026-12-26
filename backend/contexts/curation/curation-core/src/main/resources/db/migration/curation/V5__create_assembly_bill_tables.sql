-- 대한민국 국회 발의 법률안 일간 스냅샷(30일 보관)과 의안별 쉬운 요약 캐시를 저장합니다.

CREATE TABLE assembly_bill_entry
(
    id           UUID                     NOT NULL,
    trend_date   DATE                     NOT NULL,
    rank         SMALLINT                 NOT NULL,
    bill_id      VARCHAR(64)              NOT NULL,
    bill_no      VARCHAR(32)              NOT NULL,
    bill_name    TEXT                     NOT NULL,
    proposer     VARCHAR(255)             NOT NULL,
    committee    VARCHAR(128)             NOT NULL DEFAULT '소관위 배정 중',
    propose_date DATE,
    proc_result  VARCHAR(64)              NOT NULL DEFAULT '계류',
    detail_url   VARCHAR(1024)            NOT NULL,
    category     VARCHAR(32)              NOT NULL DEFAULT '사법·행정',
    summary_ko   TEXT,
    tags         TEXT                     NOT NULL DEFAULT '',
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_assembly_bill_entry PRIMARY KEY (id),
    CONSTRAINT uq_assembly_bill_entry_date_rank UNIQUE (trend_date, rank),
    CONSTRAINT uq_assembly_bill_entry_date_bill UNIQUE (trend_date, bill_id)
);

CREATE INDEX idx_assembly_bill_entry_date_cat
    ON assembly_bill_entry (trend_date DESC, category, rank ASC);

CREATE TABLE assembly_bill_summary
(
    bill_id       VARCHAR(64)              NOT NULL,
    summary_ko    TEXT                     NOT NULL,
    category      VARCHAR(32)              NOT NULL DEFAULT '사법·행정',
    tags          TEXT                     NOT NULL DEFAULT '',
    summarized_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_assembly_bill_summary PRIMARY KEY (bill_id)
);
