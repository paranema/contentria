-- robots.txt에서 공개 수집을 허용하는 그리팅(GreetingHR) 기반 국내 주요 B2C·AI 기업 13곳을 추가합니다.
INSERT INTO curation.job_company (
    slug, name_ko, name_en, ats_type, board_slug,
    office_region, office_address, latitude, longitude, careers_url, is_active
) VALUES
    ('musinsa', '무신사', 'MUSINSA', 'GREETING', 'www.musinsacareers.com/ko/home', '성수', '서울 성동구 아차산로13길 11 (무신사 캠퍼스 N1)', 37.5453, 127.0561, 'https://www.musinsacareers.com/ko/home', TRUE),
    ('bucketplace', '오늘의집', 'Bucketplace', 'GREETING_LINKS', 'www.bucketplace.com/careers/', '서초', '서울 서초구 서초대로74길 4 (삼성생명 서초타워)', 37.4967, 127.0268, 'https://www.bucketplace.com/careers/', TRUE),
    ('oliveyoung', '올리브영', 'CJ Olive Young', 'GREETING', 'career.oliveyoung.com/ko/home', '용산', '서울 용산구 한강대로 372 (KDB생명타워)', 37.5517, 126.9723, 'https://career.oliveyoung.com/ko/home', TRUE),
    ('kurly', '컬리', 'Kurly', 'GREETING', 'kurly.career.greetinghr.com/ko/home', '강남', '서울 강남구 테헤란로 133 (한국타이어빌딩)', 37.5005, 127.0342, 'https://kurly.career.greetinghr.com/ko/home', TRUE),
    ('upstage', '업스테이지', 'Upstage', 'GREETING', 'careers.upstage.ai/ko/upstage', '강남', '서울 강남구 테헤란로 142 (아크플레이스)', 37.5002, 127.0355, 'https://careers.upstage.ai/ko/upstage', TRUE),
    ('wrtn', '뤼튼', 'Wrtn Technologies', 'GREETING', 'career.wrtn.io/ko/career', '강남', '서울 강남구 테헤란로 145', 37.5011, 127.0361, 'https://career.wrtn.io/ko/career', TRUE),
    ('rebellions', '리벨리온', 'Rebellions', 'GREETING', 'rebellions.career.greetinghr.com/ko/accelerate-your-career', '판교', '경기 성남시 분당구 판교역로 235', 37.4021, 127.1086, 'https://rebellions.career.greetinghr.com/ko/accelerate-your-career', TRUE),
    ('deepx', '딥엑스', 'DEEPX', 'GREETING', 'deepx.career.greetinghr.com/ko/career', '판교', '경기 성남시 분당구 판교로 255번길 9-22', 37.4012, 127.1014, 'https://deepx.career.greetinghr.com/ko/career', TRUE),
    ('finda', '핀다', 'Finda', 'GREETING', 'finda.career.greetinghr.com/ko/home', '강남', '서울 강남구 테헤란로 419', 37.5056, 127.0532, 'https://finda.career.greetinghr.com/ko/home', TRUE),
    ('zigbang', '직방', 'Zigbang', 'GREETING', 'zigbang.career.greetinghr.com/ko/home', '강남', '서울 강남구 영동대로 731', 37.5219, 127.0566, 'https://zigbang.career.greetinghr.com/ko/home', TRUE),
    ('myrealtrip', '마이리얼트립', 'MyRealTrip', 'GREETING', 'myrealtrip.career.greetinghr.com/ko/home', '서초', '서울 서초구 강남대로 311 (드림플러스)', 37.4906, 127.0309, 'https://myrealtrip.career.greetinghr.com/ko/home', TRUE),
    ('soomgo', '숨고', 'Soomgo', 'GREETING', 'soomgo.career.greetinghr.com/ko/career', '강남', '서울 강남구 테헤란로 415 (L7 강남타워)', 37.5052, 127.0522, 'https://soomgo.career.greetinghr.com/ko/career', TRUE),
    ('kmong', '크몽', 'Kmong', 'GREETING', 'kmong.career.greetinghr.com/ko/home', '서초', '서울 서초구 사임당로 157', 37.4926, 127.0226, 'https://kmong.career.greetinghr.com/ko/home', TRUE)
ON CONFLICT (slug) DO NOTHING;
