-- 전일 대비 순위 변동을 조회 시 재계산 없이 노출하기 위해 수집 시점의 직전 수집일 순위를 저장합니다.
ALTER TABLE github_trending_entry
    ADD COLUMN previous_rank SMALLINT;

-- 이미 적재된 스냅샷에도 직전 수집일 기준 previous_rank를 백필합니다.
WITH ordered_dates AS (
    SELECT trend_date,
           LAG(trend_date) OVER (ORDER BY trend_date) AS prev_date
    FROM (SELECT DISTINCT trend_date FROM github_trending_entry) d
)
UPDATE github_trending_entry cur
SET previous_rank = prev.rank
FROM ordered_dates od
JOIN github_trending_entry prev
    ON prev.trend_date = od.prev_date
WHERE cur.trend_date = od.trend_date
  AND prev.repo_full_name = cur.repo_full_name
  AND od.prev_date IS NOT NULL;
