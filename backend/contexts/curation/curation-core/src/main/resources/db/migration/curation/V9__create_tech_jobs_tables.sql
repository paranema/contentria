-- 테크 기업 엔지니어링 채용 공고 큐레이션 및 카카오맵 위치 연동을 위한 테이블과 초기 20개 기업 시드입니다.
CREATE TABLE curation.job_company (
    slug           VARCHAR(64)      PRIMARY KEY,
    name_ko        VARCHAR(128)     NOT NULL,
    name_en        VARCHAR(128)     NOT NULL,
    ats_type       VARCHAR(32)      NOT NULL,
    board_slug     VARCHAR(128)     NOT NULL,
    office_region  VARCHAR(64)      NOT NULL,
    office_address VARCHAR(255)     NOT NULL,
    latitude       DOUBLE PRECISION NOT NULL,
    longitude      DOUBLE PRECISION NOT NULL,
    careers_url    VARCHAR(512)     NOT NULL,
    is_active      BOOLEAN          NOT NULL DEFAULT TRUE
);

CREATE TABLE curation.job_posting (
    id           UUID          PRIMARY KEY,
    company_slug VARCHAR(64)   NOT NULL REFERENCES curation.job_company(slug) ON DELETE CASCADE,
    external_id  VARCHAR(128)  NOT NULL,
    title        TEXT          NOT NULL,
    department   VARCHAR(128)  NOT NULL DEFAULT '',
    job_family   VARCHAR(32)   NOT NULL,
    location_raw VARCHAR(255)  NOT NULL DEFAULT '',
    apply_url    VARCHAR(1024) NOT NULL,
    tech_tags    TEXT          NOT NULL DEFAULT '',
    published_at TIMESTAMPTZ,
    last_seen_at TIMESTAMPTZ   NOT NULL,
    is_open      BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uq_job_posting_company_external UNIQUE (company_slug, external_id)
);

CREATE INDEX idx_job_posting_open_published ON curation.job_posting (is_open, published_at DESC NULLS LAST);
CREATE INDEX idx_job_posting_company_open ON curation.job_posting (company_slug, is_open);
CREATE INDEX idx_job_posting_family_open ON curation.job_posting (job_family, is_open);

INSERT INTO curation.job_company
    (slug, name_ko, name_en, ats_type, board_slug, office_region, office_address, latitude, longitude, careers_url, is_active)
VALUES
    ('coupang', '쿠팡', 'Coupang', 'GREENHOUSE', 'coupang', '잠실', '서울 송파구 송파대로 570', 37.5159, 127.1059, 'https://www.coupang.jobs', TRUE),
    ('krafton', '크래프톤', 'Krafton', 'GREENHOUSE', 'krafton', '강남', '서울 강남구 테헤란로 231 (센터필드)', 37.5034, 127.0418, 'https://www.krafton.com/careers', TRUE),
    ('daangn', '당근', 'Karrot', 'GREENHOUSE', 'daangn', '서초', '서울 서초구 강남대로 465 (교보타워)', 37.5048, 127.0245, 'https://about.daangn.com/jobs', TRUE),
    ('furiosaai', '퓨리오사AI', 'FuriosaAI', 'GREENHOUSE', 'furiosaai', '강남', '서울 강남구 테헤란로 212', 37.5008, 127.0397, 'https://www.furiosa.ai/careers', TRUE),
    ('moloco', '몰로코', 'Moloco', 'GREENHOUSE', 'moloco', '강남', '서울 강남구 테헤란로 231 (센터필드)', 37.5030, 127.0424, 'https://www.moloco.com/careers', TRUE),
    ('sendbird', '센드버드', 'Sendbird', 'GREENHOUSE', 'sendbird', '강남', '서울 강남구 테헤란로 152 (강남파이낸스센터)', 37.5001, 127.0365, 'https://sendbird.com/careers', TRUE),
    ('openai', 'OpenAI', 'OpenAI', 'ASHBY', 'openai', '강남', '서울 강남구 테헤란로 일대 (서울 오피스)', 37.5016, 127.0392, 'https://openai.com/careers', TRUE),
    ('anthropic', 'Anthropic', 'Anthropic', 'GREENHOUSE', 'anthropic', '강남', '서울 강남구 테헤란로 일대 (서울 오피스)', 37.5024, 127.0379, 'https://www.anthropic.com/careers', TRUE),
    ('databricks', 'Databricks', 'Databricks', 'GREENHOUSE', 'databricks', '강남', '서울 강남구 테헤란로 152 (강남파이낸스센터)', 37.4996, 127.0369, 'https://www.databricks.com/company/careers', TRUE),
    ('datadog', 'Datadog', 'Datadog', 'GREENHOUSE', 'datadog', '강남', '서울 강남구 테헤란로 521 (파르나스타워)', 37.5091, 127.0611, 'https://careers.datadoghq.com', TRUE),
    ('notion', 'Notion', 'Notion', 'ASHBY', 'notion', '강남', '서울 강남구 테헤란로 일대 (서울 오피스)', 37.5042, 127.0488, 'https://www.notion.so/careers', TRUE),
    ('figma', 'Figma', 'Figma', 'GREENHOUSE', 'figma', '강남', '서울 강남구 테헤란로 일대 (서울 오피스)', 37.5055, 127.0532, 'https://www.figma.com/careers', TRUE),
    ('gitlab', 'GitLab', 'GitLab', 'GREENHOUSE', 'gitlab', '원격·서울', '대한민국 원격 근무 (Seoul, Korea)', 37.5665, 126.9780, 'https://about.gitlab.com/jobs', TRUE),
    ('palantir', 'Palantir', 'Palantir', 'LEVER', 'palantir', '을지로', '서울 중구 을지로 일대 (서울 오피스)', 37.5658, 126.9826, 'https://www.palantir.com/careers', TRUE),
    ('riotgames', 'Riot Games', 'Riot Games', 'GREENHOUSE', 'riotgames', '강남', '서울 강남구 테헤란로 521 (파르나스타워)', 37.5095, 127.0606, 'https://www.riotgames.com/en/work-with-us', TRUE),
    ('mongodb', 'MongoDB', 'MongoDB', 'GREENHOUSE', 'mongodb', '강남', '서울 강남구 영동대로 517 (아셈타워)', 37.5131, 127.0598, 'https://www.mongodb.com/careers', TRUE),
    ('elastic', 'Elastic', 'Elastic', 'GREENHOUSE', 'elastic', '원격·서울', '대한민국 원격 근무 (Seoul, Korea)', 37.5655, 126.9772, 'https://www.elastic.co/about/careers', TRUE),
    ('cohere', 'Cohere', 'Cohere', 'ASHBY', 'cohere', '강남', '서울 강남구 테헤란로 일대 (서울 오피스)', 37.5063, 127.0558, 'https://cohere.com/careers', TRUE),
    ('elevenlabs', 'ElevenLabs', 'ElevenLabs', 'ASHBY', 'elevenlabs', '원격·서울', '대한민국 원격 근무 (Seoul, Korea)', 37.5672, 126.9791, 'https://elevenlabs.io/careers', TRUE),
    ('airbnb', 'Airbnb', 'Airbnb', 'GREENHOUSE', 'airbnb', '을지로', '서울 중구 을지로 5길 (서울 오피스)', 37.5671, 126.9845, 'https://careers.airbnb.com', TRUE);
