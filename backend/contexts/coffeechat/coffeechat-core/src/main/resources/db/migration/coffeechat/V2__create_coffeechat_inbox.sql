-- 출판 컨텍스트의 BlogDeleted 이벤트 중복 처리를 방지하는 인박스 테이블입니다.

CREATE TABLE inbox_event (
    event_id     uuid                        NOT NULL,
    consumer     varchar(100)                NOT NULL,
    processed_at timestamp(6) with time zone NOT NULL,
    CONSTRAINT pk_inbox_event PRIMARY KEY (event_id, consumer)
);
