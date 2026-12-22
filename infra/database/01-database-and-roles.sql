-- Contentria 데이터베이스와 롤 정의 (backend/docs/engineering/04-database-structure.md).
--
-- 슈퍼유저로 postgres 데이터베이스에 접속해 한 번 실행한다. 비밀번호는 psql 변수로 넘긴다.
--   psql -d postgres \
--     -v member_migrator_password=... \
--     -v publishing_migrator_password=... \
--     -v interaction_migrator_password=... \
--     -v notification_migrator_password=... \
--     -v media_migrator_password=... \
--     -v analytics_migrator_password=... \
--     -v coffeechat_migrator_password=... \
--     -v curation_migrator_password=... \
--     -v api_app_password=... \
--     -v batch_app_password=... \
--     -v worker_app_password=... \
--     -f 01-database-and-roles.sql

CREATE DATABASE contentria;

-- 마이그레이션 롤: 자기 컨텍스트 스키마의 소유자. 다른 스키마에는 권한이 없다.
CREATE ROLE member_migrator LOGIN PASSWORD :'member_migrator_password';
CREATE ROLE publishing_migrator LOGIN PASSWORD :'publishing_migrator_password';
CREATE ROLE interaction_migrator LOGIN PASSWORD :'interaction_migrator_password';
CREATE ROLE notification_migrator LOGIN PASSWORD :'notification_migrator_password';
CREATE ROLE media_migrator LOGIN PASSWORD :'media_migrator_password';
CREATE ROLE analytics_migrator LOGIN PASSWORD :'analytics_migrator_password';
CREATE ROLE coffeechat_migrator LOGIN PASSWORD :'coffeechat_migrator_password';
CREATE ROLE curation_migrator LOGIN PASSWORD :'curation_migrator_password';

-- 런타임 롤: 프로세스마다 하나. DML만 가진다.
CREATE ROLE api_app LOGIN PASSWORD :'api_app_password';
CREATE ROLE batch_app LOGIN PASSWORD :'batch_app_password';
CREATE ROLE worker_app LOGIN PASSWORD :'worker_app_password';
