-- Greenhouse Custom Job Board URL이 구 도메인/홈페이지로 남아 있는 기업의 공고 상세 링크를 보정합니다.
UPDATE curation.job_posting
SET apply_url = 'https://careers.daangn.com/jobs/role/' || external_id || '/'
WHERE company_slug = 'daangn'
  AND apply_url LIKE '%about.daangn.com%';

UPDATE curation.job_company
SET careers_url = 'https://careers.daangn.com/jobs/'
WHERE slug = 'daangn';

UPDATE curation.job_posting
SET apply_url = 'https://boards.greenhouse.io/embed/job_app?for=sendbird&token=' || external_id
WHERE company_slug = 'sendbird'
  AND apply_url LIKE '%sendbird.com/careers%';
