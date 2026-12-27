-- 실시간 공개 ATS API 검증을 통과한 국내외 테크 기업 12곳을 추가합니다.
INSERT INTO curation.job_company (
    slug, name_ko, name_en, ats_type, board_slug,
    office_region, office_address, latitude, longitude, careers_url, is_active
) VALUES
    ('42dot', '포티투닷', '42dot', 'ASHBY', '42dot', '판교', '경기 성남시 수정구 금토로 80번길 11', 37.4126, 127.0982, 'https://jobs.ashbyhq.com/42dot', TRUE),
    ('zoyi', '채널코퍼레이션', 'Channel Corp (Channel Talk)', 'LEVER', 'zoyi', '강남', '서울 강남구 논현로 508', 37.5019, 127.0375, 'https://jobs.lever.co/zoyi', TRUE),
    ('friendliai', '프렌들리AI', 'FriendliAI', 'ASHBY', 'friendliai', '강남', '서울 강남구 테헤란로 521', 37.5091, 127.0605, 'https://jobs.ashbyhq.com/friendliai', TRUE),
    ('twelve-labs', '트웰브랩스', 'Twelve Labs', 'ASHBY', 'twelve-labs', '강남', '서울 강남구 테헤란로 152', 37.5000, 127.0365, 'https://jobs.ashbyhq.com/twelve-labs', TRUE),
    ('matchgroup', '매치그룹', 'Match Group (Hyperconnect)', 'LEVER', 'matchgroup', '강남', '서울 강남구 영동대로 517', 37.5131, 127.0597, 'https://jobs.lever.co/matchgroup', TRUE),
    ('pubgcorporation', 'PUBG 스튜디오', 'PUBG Studios', 'GREENHOUSE', 'pubgcorporation', '서초', '서울 서초구 서초대로 38길 12', 37.4910, 127.0076, 'https://job-boards.greenhouse.io/pubgcorporation', TRUE),
    ('snowflake', 'Snowflake', 'Snowflake', 'ASHBY', 'snowflake', '강남', '서울 강남구 테헤란로 521', 37.5094, 127.0612, 'https://jobs.ashbyhq.com/snowflake', TRUE),
    ('prestolabs', 'Presto Labs', 'Presto Labs', 'LEVER', 'prestolabs', '강남', '서울 강남구 테헤란로 일대', 37.5038, 127.0448, 'https://jobs.lever.co/prestolabs', TRUE),
    ('cognition', 'Cognition', 'Cognition (Devin)', 'ASHBY', 'cognition', '원격·서울', '서울 강남구 (원격 근무)', 37.5012, 127.0396, 'https://jobs.ashbyhq.com/cognition', TRUE),
    ('neon', 'Neon', 'Neon', 'ASHBY', 'neon', '원격·서울', '서울 강남구 (원격 근무)', 37.5005, 127.0410, 'https://jobs.ashbyhq.com/neon', TRUE),
    ('purestorage', 'Pure Storage', 'Pure Storage', 'GREENHOUSE', 'purestorage', '강남', '서울 강남구 테헤란로 521', 37.5088, 127.0609, 'https://job-boards.greenhouse.io/purestorage', TRUE),
    ('celonis', 'Celonis', 'Celonis', 'GREENHOUSE', 'celonis', '강남', '서울 강남구 테헤란로 일대', 37.5045, 127.0485, 'https://job-boards.greenhouse.io/celonis', TRUE)
ON CONFLICT (slug) DO NOTHING;
