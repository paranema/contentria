-- 실시간 그리팅(GreetingHR) 공개 페이지 검증을 통과한 국내 B2C·AI·보안·핀테크 기업 16곳을 추가합니다.
INSERT INTO curation.job_company (
    slug, name_ko, name_en, ats_type, board_slug,
    office_region, office_address, latitude, longitude, careers_url, is_active
) VALUES
    ('kakaomobility', '카카오모빌리티', 'Kakao Mobility', 'GREETING', 'kakaomobility.career.greetinghr.com/ko/home', '판교', '경기 성남시 분당구 판교역로 152 (알파돔타워)', 37.3947, 127.1112, 'https://kakaomobility.career.greetinghr.com/ko/home', TRUE),
    ('hybe', '하이브', 'HYBE', 'GREETING', 'careers.hybecorp.com/ko/home', '용산', '서울 용산구 한강대로 42 (용산트레이드센터)', 37.5246, 126.9641, 'https://careers.hybecorp.com/ko/home', TRUE),
    ('healingpaper', '강남언니', 'Healing Paper (Gangnam Unni)', 'GREETING', 'career.gangnamunni.com/ko/home', '강남', '서울 서초구 강남대로 369 (에이플러스에셋타워)', 37.4959, 127.0282, 'https://career.gangnamunni.com/ko/home', TRUE),
    ('catchtable', '캐치테이블', 'WAD (CatchTable)', 'GREETING', 'career.catchtable.co.kr/ko/home', '판교', '경기 성남시 분당구 대왕판교로 660 (유스페이스1)', 37.4005, 127.1069, 'https://career.catchtable.co.kr/ko/home', TRUE),
    ('teamsparta', '팀스파르타', 'TeamSparta', 'GREETING', 'career.spartaclub.kr/ko/careers', '강남', '서울 강남구 테헤란로44길 8 (아이콘역삼빌딩)', 37.5023, 127.0445, 'https://career.spartaclub.kr/ko/careers', TRUE),
    ('idus', '아이디어스', 'Backpackr (idus)', 'GREETING', 'team.backpac.kr/ko/home', '서초', '서울 서초구 서초대로 398 (BNK디지털타워)', 37.4957, 127.0252, 'https://team.backpac.kr/ko/home', TRUE),
    ('gccompany', '여기어때컴퍼니', 'Yeogi Eottae', 'GREETING', 'gccompany.career.greetinghr.com/ko/home', '강남', '서울 강남구 봉은사로 479 (봉은사로타워)', 37.5106, 127.0537, 'https://gccompany.career.greetinghr.com/ko/home', TRUE),
    ('wadiz', '와디즈', 'Wadiz', 'GREETING', 'job.wadiz.io/ko/home', '판교', '경기 성남시 분당구 판교로 242 (PDC)', 37.4023, 127.1008, 'https://job.wadiz.io/ko/home', TRUE),
    ('makinarocks', '마키나락스', 'MakinaRocks', 'GREETING', 'makinarocks.career.greetinghr.com/ko/home', '강남', '서울 강남구 테헤란로 131 (한국지식재산센터)', 37.4998, 127.0338, 'https://makinarocks.career.greetinghr.com/ko/home', TRUE),
    ('notaai', '노타', 'Nota AI', 'GREETING', 'career.nota.ai/ko/home', '강남', '서울 강남구 테헤란로 419 (강남파이낸스플라자)', 37.5059, 127.0536, 'https://career.nota.ai/ko/home', TRUE),
    ('buzzvil', '버즈빌', 'Buzzvil', 'GREETING', 'buzzvil.career.greetinghr.com/ko/home', '잠실', '서울 송파구 석촌호수로 272', 37.5091, 127.1045, 'https://buzzvil.career.greetinghr.com/ko/home', TRUE),
    ('allganize', '올거나이즈', 'Allganize', 'GREETING', 'allganize.career.greetinghr.com/ko/home', '강남', '서울 강남구 테헤란로 311 (아남타워)', 37.5038, 127.0488, 'https://allganize.career.greetinghr.com/ko/home', TRUE),
    ('rideflux', '라이드플럭스', 'RideFlux', 'GREETING', 'rideflux.career.greetinghr.com/ko/home', '강남', '서울 강남구 테헤란로 일대', 37.5021, 127.0408, 'https://rideflux.career.greetinghr.com/ko/home', TRUE),
    ('s2w', 'S2W', 'S2W', 'GREETING', 's2w.career.greetinghr.com/ko/home', '판교', '경기 성남시 분당구 판교역로 240 (삼환하이펙스)', 37.4027, 127.1095, 'https://s2w.career.greetinghr.com/ko/home', TRUE),
    ('kcp', 'NHN KCP', 'NHN KCP', 'GREETING', 'kcp.career.greetinghr.com/ko/home', '구로', '서울 구로구 디지털로26길 72 (NHN KCP 사옥)', 37.4841, 126.8955, 'https://kcp.career.greetinghr.com/ko/home', TRUE),
    ('colosseum', '콜로세움', 'Colosseum', 'GREETING', 'colosseum.career.greetinghr.com/ko/home', '강남', '서울 강남구 테헤란로 일대', 37.5042, 127.0462, 'https://colosseum.career.greetinghr.com/ko/home', TRUE)
ON CONFLICT (slug) DO NOTHING;
