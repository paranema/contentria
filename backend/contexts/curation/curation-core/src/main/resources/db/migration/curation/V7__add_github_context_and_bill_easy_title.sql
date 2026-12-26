-- GitHub 트렌드 상세 맥락(등장 배경·활용 대상)과 국회 발의 법률안 쉬운 한 줄 제목 컬럼을 추가합니다.
ALTER TABLE curation.github_trending_entry
    ADD COLUMN background_ko TEXT,
    ADD COLUMN use_cases TEXT NOT NULL DEFAULT '';

ALTER TABLE curation.github_repo_summary
    ADD COLUMN background_ko TEXT,
    ADD COLUMN use_cases TEXT NOT NULL DEFAULT '';

ALTER TABLE curation.assembly_bill_entry
    ADD COLUMN easy_title TEXT;

ALTER TABLE curation.assembly_bill_summary
    ADD COLUMN easy_title TEXT;
