-- GitHub 트렌드 상세 팝업에서 '배경'과 '해결하는 문제'를 단일 관심사 절로 분리하기 위해 problem_ko 컬럼을 추가합니다.
ALTER TABLE curation.github_trending_entry
    ADD COLUMN problem_ko TEXT;

ALTER TABLE curation.github_repo_summary
    ADD COLUMN problem_ko TEXT;
