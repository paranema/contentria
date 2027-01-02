-- 기존 포괄 분류('엔지니어링')를 단일 관심사 직군('임베디드', '하드웨어', '기타')으로 재분류합니다.
UPDATE curation.job_posting
SET job_family = '임베디드'
WHERE job_family = '엔지니어링'
  AND (
    lower(title) ~ '\m(firmware|embedded|rtos|bsp|robotics)\M'
    OR lower(title) LIKE '%펌웨어%'
    OR lower(title) LIKE '%임베디드%'
    OR lower(title) LIKE '%로보틱스%'
    OR lower(title) LIKE '%자율주행%'
    OR lower(title) LIKE '%device driver%'
  );

UPDATE curation.job_posting
SET job_family = '하드웨어'
WHERE job_family = '엔지니어링'
  AND (
    lower(title) ~ '\m(hardware|fpga|rtl|asic|soc|silicon|pcb|vlsi)\M'
    OR lower(title) LIKE '%하드웨어%'
    OR lower(title) LIKE '%반도체%'
    OR lower(title) LIKE '%회로%'
  );

UPDATE curation.job_posting
SET job_family = '기타'
WHERE job_family = '엔지니어링';
