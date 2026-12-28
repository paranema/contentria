-- 채용 공고의 경력 구분(신입·경력·경력무관·인턴) 및 요구 연차 표시 라벨 컬럼을 추가합니다.
ALTER TABLE curation.job_posting
    ADD COLUMN career_level VARCHAR(32) NOT NULL DEFAULT '',
    ADD COLUMN career_label VARCHAR(32) NOT NULL DEFAULT '';
