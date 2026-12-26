-- 정책 브리핑 및 국회 발의 법률안 대분류 카테고리를 단일 관심사 명사(8개)로 정규화합니다.
UPDATE curation.policy_news_entry
SET category = CASE category
    WHEN '경제·금융' THEN '경제'
    WHEN '복지·고용' THEN '복지'
    WHEN '주거·교통' THEN '주거'
    WHEN '교육·문화' THEN '교육'
    WHEN '과학·IT' THEN 'IT'
    WHEN '외교·안보' THEN '외교'
    WHEN '행정·기타' THEN '행정'
    ELSE category
END
WHERE category IN ('경제·금융', '복지·고용', '주거·교통', '교육·문화', '과학·IT', '외교·안보', '행정·기타');

UPDATE curation.policy_news_summary
SET category = CASE category
    WHEN '경제·금융' THEN '경제'
    WHEN '복지·고용' THEN '복지'
    WHEN '주거·교통' THEN '주거'
    WHEN '교육·문화' THEN '교육'
    WHEN '과학·IT' THEN 'IT'
    WHEN '외교·안보' THEN '외교'
    WHEN '행정·기타' THEN '행정'
    ELSE category
END
WHERE category IN ('경제·금융', '복지·고용', '주거·교통', '교육·문화', '과학·IT', '외교·안보', '행정·기타');

UPDATE curation.assembly_bill_entry
SET category = CASE category
    WHEN '경제·금융' THEN '경제'
    WHEN '복지·노동' THEN '복지'
    WHEN '주거·교통' THEN '주거'
    WHEN '교육·문화' THEN '교육'
    WHEN '과학·IT' THEN 'IT'
    WHEN '사법·행정' THEN '행정'
    WHEN '외교·안보' THEN '외교'
    ELSE category
END
WHERE category IN ('경제·금융', '복지·노동', '주거·교통', '교육·문화', '과학·IT', '사법·행정', '외교·안보');

UPDATE curation.assembly_bill_summary
SET category = CASE category
    WHEN '경제·금융' THEN '경제'
    WHEN '복지·노동' THEN '복지'
    WHEN '주거·교통' THEN '주거'
    WHEN '교육·문화' THEN '교육'
    WHEN '과학·IT' THEN 'IT'
    WHEN '사법·행정' THEN '행정'
    WHEN '외교·안보' THEN '외교'
    ELSE category
END
WHERE category IN ('경제·금융', '복지·노동', '주거·교통', '교육·문화', '과학·IT', '사법·행정', '외교·안보');
