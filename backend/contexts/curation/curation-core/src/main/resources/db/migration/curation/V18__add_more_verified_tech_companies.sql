-- 실시간 공식 ATS(GreetingHR·Greenhouse) 공개 보드 검증을 통과한 국내외 테크 기업 및 성장 스타트업 25곳을 추가합니다.
INSERT INTO curation.job_company (
    slug, name_ko, name_en, ats_type, board_slug,
    office_region, office_address, latitude, longitude, careers_url, is_active
) VALUES
    ('kakaopay', '카카오페이', 'Kakao Pay', 'GREETING', 'careers.kakaopay.com/ko/main', '판교', '경기 성남시 분당구 판교역로 166 (카카오 판교 아지트)', 37.3957, 127.1105, 'https://careers.kakaopay.com/ko/main', TRUE),
    ('mangoboost', '망고부스트', 'MangoBoost', 'GREETING', 'mangoboost.career.greetinghr.com/en/careers', '강남', '서울 강남구 테헤란로 일대', 37.5015, 127.0398, 'https://mangoboost.career.greetinghr.com/en/careers', TRUE),
    ('enki', '엔키화이트햇', 'ENKI Whitehat', 'GREETING', 'enki.career.greetinghr.com/ko/intro', '강남', '서울 강남구 테헤란로 일대', 37.5032, 127.0431, 'https://enki.career.greetinghr.com/ko/intro', TRUE),
    ('crowdworks', '크라우드웍스', 'Crowdworks', 'GREETING', 'crowdworks.career.greetinghr.com/ko/guide', '강남', '서울 강남구 테헤란로 306 (카이트타워)', 37.5038, 127.0471, 'https://crowdworks.career.greetinghr.com/ko/guide', TRUE),
    ('scatterlab', '스캐터랩', 'Scatter Lab', 'GREETING', 'www.scatterlab.co.kr/ko/intro', '성수', '서울 성동구 왕십리로 83-21 (아크로서울포레스트)', 37.5444, 127.0442, 'https://www.scatterlab.co.kr/ko/intro', TRUE),
    ('torder', '티오더', 't''order', 'GREETING', 'career.torder.com/ko/main', '구로', '서울 구로구 디지털로30길 28 (마리오타워)', 37.4848, 126.8942, 'https://career.torder.com/ko/main', TRUE),
    ('aimed', '에임드', 'AIMED', 'GREETING', 'aimed.career.greetinghr.com/ko/home', '서초', '서울 서초구 서초대로 396 (강남빌딩)', 37.4962, 127.0246, 'https://aimed.career.greetinghr.com/ko/home', TRUE),
    ('portone', '포트원', 'PortOne', 'GREETING', 'portone.career.greetinghr.com/ko/jobs', '성수', '서울 성동구 성수이로 113 (제강빌딩)', 37.5450, 127.0566, 'https://portone.career.greetinghr.com/ko/jobs', TRUE),
    ('nol-universe', '놀유니버스', 'NOL Universe', 'GREETING', 'careers.nol-universe.com/ko/home', '판교', '경기 성남시 수정구 금토로 70 (텐엑스타워)', 37.4119, 127.0956, 'https://careers.nol-universe.com/ko/home', TRUE),
    ('doodlin', '두들린', 'Doodlin (Greeting)', 'GREETING', 'www.doodlin.co.kr/ko/career', '강남', '서울 강남구 테헤란로 326 (아이타워)', 37.5044, 127.0493, 'https://www.doodlin.co.kr/ko/career', TRUE),
    ('theori', '티오리', 'Theori', 'GREETING', 'careers.theori.io/ko/theori', '강남', '서울 강남구 테헤란로 일대', 37.5010, 127.0372, 'https://careers.theori.io/ko/theori', TRUE),
    ('modusign', '모두싸인', 'Modusign', 'GREETING', 'recruit.modusign.co.kr/ko/intro', '강남', '서울 강남구 테헤란로 147 (성지하이츠2차)', 37.5005, 127.0352, 'https://recruit.modusign.co.kr/ko/intro', TRUE),
    ('stripe', 'Stripe', 'Stripe', 'GREENHOUSE', 'stripe', '강남', '서울 강남구 테헤란로 일대 (서울 오피스)', 37.5051, 127.0518, 'https://stripe.com/jobs', TRUE),
    ('cloudflare', 'Cloudflare', 'Cloudflare', 'GREENHOUSE', 'cloudflare', '강남', '서울 강남구 테헤란로 일대 (서울 오피스)', 37.5072, 127.0562, 'https://www.cloudflare.com/careers', TRUE),
    ('braze', 'Braze', 'Braze', 'GREENHOUSE', 'braze', '강남', '서울 강남구 테헤란로 일대 (서울 오피스)', 37.5068, 127.0545, 'https://www.braze.com/company/careers', TRUE),
    ('stradvision', '스트라드비젼', 'STRADVISION', 'GREETING', 'stradvision.career.greetinghr.com/ko/intro', '서초', '서울 서초구 서초대로74길 45 (엔데버빌딩)', 37.4932, 127.0265, 'https://stradvision.career.greetinghr.com/ko/intro', TRUE),
    ('gowid', '고위드', 'Gowid', 'GREETING', 'gowid.career.greetinghr.com/ko/main1', '강남', '서울 강남구 도산대로 317 (호림아트센터)', 37.5236, 127.0369, 'https://gowid.career.greetinghr.com/ko/main1', TRUE),
    ('rsquare', '알스퀘어', 'RSQUARE', 'GREETING', 'rsquare.career.greetinghr.com/ko/home', '강남', '서울 강남구 테헤란로 501 (브이플렉스)', 37.5076, 127.0581, 'https://rsquare.career.greetinghr.com/ko/home', TRUE),
    ('heydealer', '헤이딜러', 'HeyDealer (PRND)', 'GREETING', 'career.heydealer.com/ko/home', '강남', '서울 강남구 테헤란로 311 (아남타워)', 37.5040, 127.0484, 'https://career.heydealer.com/ko/home', TRUE),
    ('lawcompany', '로앤컴퍼니', 'Law&Company (LawTalk)', 'GREETING', 'lawcompany.career.greetinghr.com/ko/home', '서초', '서울 서초구 서초중앙로22길 17', 37.4918, 127.0155, 'https://lawcompany.career.greetinghr.com/ko/home', TRUE),
    ('musicow', '뮤직카우', 'Musicow', 'GREETING', 'career.musicow.com/ko/company', '을지로', '서울 중구 을지로5길 16 (삼화타워)', 37.5673, 126.9852, 'https://career.musicow.com/ko/company', TRUE),
    ('chabot', '차봇모빌리티', 'Chabot Mobility', 'GREETING', 'chabot.career.greetinghr.com/ko/home', '성수', '서울 성동구 성수일로 77 (서울숲IT밸리)', 37.5476, 127.0493, 'https://chabot.career.greetinghr.com/ko/home', TRUE),
    ('goodoc', '굿닥', 'Goodoc', 'GREETING', 'www.teamgoodoc.co.kr/ko/home', '강남', '서울 강남구 역삼로 160 (성보역삼빌딩)', 37.4951, 127.0364, 'https://www.teamgoodoc.co.kr/ko/home', TRUE),
    ('deepnoid', '딥노이드', 'DEEPNOID', 'GREETING', 'deepnoid.career.greetinghr.com/ko/intro', '구로', '서울 구로구 디지털로33길 55 (이앤씨벤처드림타워2차)', 37.4856, 126.8931, 'https://deepnoid.career.greetinghr.com/ko/intro', TRUE),
    ('lemonbase', '레몬베이스', 'Lemonbase', 'GREETING', 'lemonbase.career.greetinghr.com/ko/home', '성수', '서울 성동구 연무장길 76', 37.5428, 127.0575, 'https://lemonbase.career.greetinghr.com/ko/home', TRUE)
ON CONFLICT (slug) DO NOTHING;
