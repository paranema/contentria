-- 테크 기업 재무 실적(금융감독원 Open DART 감사·사업보고서 기준) 및 상장사 임직원·평균 급여 컬럼을 추가합니다.
ALTER TABLE curation.job_company
    ADD COLUMN IF NOT EXISTS dart_corp_name        VARCHAR(128),
    ADD COLUMN IF NOT EXISTS dart_corp_code        VARCHAR(16),
    ADD COLUMN IF NOT EXISTS fiscal_year           INTEGER,
    ADD COLUMN IF NOT EXISTS revenue_krw           BIGINT,
    ADD COLUMN IF NOT EXISTS prev_revenue_krw      BIGINT,
    ADD COLUMN IF NOT EXISTS operating_profit_krw  BIGINT,
    ADD COLUMN IF NOT EXISTS net_income_krw        BIGINT,
    ADD COLUMN IF NOT EXISTS employee_count        INTEGER,
    ADD COLUMN IF NOT EXISTS avg_salary_krw        BIGINT,
    ADD COLUMN IF NOT EXISTS financials_updated_at TIMESTAMPTZ;

-- 국내 법인의 DART 공시 법인명을 매핑합니다. (외감 대상이 아닌 기업은 조회 시 자동으로 건너뜁니다.)
UPDATE curation.job_company SET dart_corp_name = '쿠팡' WHERE slug = 'coupang';
UPDATE curation.job_company SET dart_corp_name = '크래프톤' WHERE slug = 'krafton';
UPDATE curation.job_company SET dart_corp_name = '당근마켓' WHERE slug = 'daangn';
UPDATE curation.job_company SET dart_corp_name = '퓨리오사AI' WHERE slug = 'furiosaai';
UPDATE curation.job_company SET dart_corp_name = '포티투닷' WHERE slug = '42dot';
UPDATE curation.job_company SET dart_corp_name = '채널코퍼레이션' WHERE slug = 'zoyi';
UPDATE curation.job_company SET dart_corp_name = '무신사' WHERE slug = 'musinsa';
UPDATE curation.job_company SET dart_corp_name = '버킷플레이스' WHERE slug = 'bucketplace';
UPDATE curation.job_company SET dart_corp_name = '씨제이올리브영' WHERE slug = 'oliveyoung';
UPDATE curation.job_company SET dart_corp_name = '컬리' WHERE slug = 'kurly';
UPDATE curation.job_company SET dart_corp_name = '업스테이지' WHERE slug = 'upstage';
UPDATE curation.job_company SET dart_corp_name = '뤼튼테크놀로지스' WHERE slug = 'wrtn';
UPDATE curation.job_company SET dart_corp_name = '리벨리온' WHERE slug = 'rebellions';
UPDATE curation.job_company SET dart_corp_name = '딥엑스' WHERE slug = 'deepx';
UPDATE curation.job_company SET dart_corp_name = '핀다' WHERE slug = 'finda';
UPDATE curation.job_company SET dart_corp_name = '직방' WHERE slug = 'zigbang';
UPDATE curation.job_company SET dart_corp_name = '마이리얼트립' WHERE slug = 'myrealtrip';
UPDATE curation.job_company SET dart_corp_name = '브레이브모바일' WHERE slug = 'soomgo';
UPDATE curation.job_company SET dart_corp_name = '크몽' WHERE slug = 'kmong';
UPDATE curation.job_company SET dart_corp_name = '카카오모빌리티' WHERE slug = 'kakaomobility';
UPDATE curation.job_company SET dart_corp_name = '하이브' WHERE slug = 'hybe';
UPDATE curation.job_company SET dart_corp_name = '힐링페이퍼' WHERE slug = 'healingpaper';
UPDATE curation.job_company SET dart_corp_name = '와드' WHERE slug = 'catchtable';
UPDATE curation.job_company SET dart_corp_name = '팀스파르타' WHERE slug = 'teamsparta';
UPDATE curation.job_company SET dart_corp_name = '백패커' WHERE slug = 'idus';
UPDATE curation.job_company SET dart_corp_name = '여기어때컴퍼니' WHERE slug = 'gccompany';
UPDATE curation.job_company SET dart_corp_name = '와디즈' WHERE slug = 'wadiz';
UPDATE curation.job_company SET dart_corp_name = '마키나락스' WHERE slug = 'makinarocks';
UPDATE curation.job_company SET dart_corp_name = '노타' WHERE slug = 'notaai';
UPDATE curation.job_company SET dart_corp_name = '버즈빌' WHERE slug = 'buzzvil';
UPDATE curation.job_company SET dart_corp_name = '에스투더블유' WHERE slug = 's2w';
UPDATE curation.job_company SET dart_corp_name = '엔에이치엔케이씨피' WHERE slug = 'kcp';
UPDATE curation.job_company SET dart_corp_name = '카카오페이' WHERE slug = 'kakaopay';
UPDATE curation.job_company SET dart_corp_name = '크라우드웍스' WHERE slug = 'crowdworks';
UPDATE curation.job_company SET dart_corp_name = '스캐터랩' WHERE slug = 'scatterlab';
UPDATE curation.job_company SET dart_corp_name = '티오더' WHERE slug = 'torder';
UPDATE curation.job_company SET dart_corp_name = '에임드' WHERE slug = 'aimed';
UPDATE curation.job_company SET dart_corp_name = '포트원' WHERE slug = 'portone';
UPDATE curation.job_company SET dart_corp_name = '놀유니버스' WHERE slug = 'nol-universe';
UPDATE curation.job_company SET dart_corp_name = '두들린' WHERE slug = 'doodlin';
UPDATE curation.job_company SET dart_corp_name = '모두싸인' WHERE slug = 'modusign';
UPDATE curation.job_company SET dart_corp_name = '스트라드비젼' WHERE slug = 'stradvision';
UPDATE curation.job_company SET dart_corp_name = '고위드' WHERE slug = 'gowid';
UPDATE curation.job_company SET dart_corp_name = '알스퀘어' WHERE slug = 'rsquare';
UPDATE curation.job_company SET dart_corp_name = '피알앤디컴퍼니' WHERE slug = 'heydealer';
UPDATE curation.job_company SET dart_corp_name = '로앤컴퍼니' WHERE slug = 'lawcompany';
UPDATE curation.job_company SET dart_corp_name = '뮤직카우' WHERE slug = 'musicow';
UPDATE curation.job_company SET dart_corp_name = '차봇모빌리티' WHERE slug = 'chabot';
UPDATE curation.job_company SET dart_corp_name = '굿닥' WHERE slug = 'goodoc';
UPDATE curation.job_company SET dart_corp_name = '딥노이드' WHERE slug = 'deepnoid';
UPDATE curation.job_company SET dart_corp_name = '레몬베이스' WHERE slug = 'lemonbase';
