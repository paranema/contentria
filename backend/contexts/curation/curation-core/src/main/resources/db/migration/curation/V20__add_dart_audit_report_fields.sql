-- 비상장 외감법인(사업보고서 미제출)의 최신 DART 감사보고서 공시 링크를 저장하기 위한 컬럼을 추가합니다.
ALTER TABLE curation.job_company
    ADD COLUMN IF NOT EXISTS dart_audit_rcept_no    VARCHAR(20),
    ADD COLUMN IF NOT EXISTS dart_audit_report_name VARCHAR(128);

-- NHN KCP는 2023년 사명 변경 이후 DART 법인명이 'NHN KCP'로 등록되어 있어 매핑을 보정합니다.
UPDATE curation.job_company SET dart_corp_name = 'NHN KCP' WHERE slug = 'kcp';
