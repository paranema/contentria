-- 직군 태그를 단일 관심사 명칭(AI, 인프라)으로 정규화합니다.
UPDATE curation.job_posting
SET job_family = 'AI'
WHERE job_family = 'AI·ML';

UPDATE curation.job_posting
SET job_family = '인프라'
WHERE job_family = '인프라·DevOps';
