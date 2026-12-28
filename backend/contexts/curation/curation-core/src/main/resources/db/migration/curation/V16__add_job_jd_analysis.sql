-- 채용 공고의 JD AI 분석 결과(해결하는 문제, 주요 역할, 기대 경험, 추천 블로그 주제) 컬럼을 추가합니다.
ALTER TABLE curation.job_posting
    ADD COLUMN problem_ko TEXT,
    ADD COLUMN role_ko TEXT,
    ADD COLUMN expectations_ko TEXT,
    ADD COLUMN blog_topic_ko TEXT,
    ADD COLUMN jd_analyzed_at TIMESTAMPTZ;
