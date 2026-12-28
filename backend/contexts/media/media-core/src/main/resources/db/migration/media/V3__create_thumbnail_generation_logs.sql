-- AI 썸네일 자동 생성 일일 사용량(KST 기준)을 추적하기 위한 로그 테이블입니다.
-- 생성된 이미지를 사용자가 삭제하더라도 당일 호출 횟수는 유지해 무제한 재생성을 방지합니다.
CREATE TABLE thumbnail_generation_logs (
    id         uuid                        NOT NULL,
    account_id uuid                        NOT NULL,
    created_at timestamp(6) with time zone NOT NULL,
    CONSTRAINT pk_thumbnail_generation_logs PRIMARY KEY (id)
);

CREATE INDEX ix_thumbnail_generation_logs_account_created
    ON thumbnail_generation_logs (account_id, created_at);
