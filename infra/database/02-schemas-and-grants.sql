-- 컨텍스트별 스키마와 권한. 01을 실행한 뒤, 슈퍼유저로 contentria 데이터베이스에 접속해 실행한다.
--   psql -d contentria -f 02-schemas-and-grants.sql
--
-- 컨텍스트를 추가하면 그 컨텍스트의 블록을 이 파일에 더한다.

REVOKE ALL ON DATABASE contentria FROM PUBLIC;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
-- pg_monitor는 CloudNativePG의 cnpg_metrics_exporter 등 모니터링 전용 롤이 상속하는 PostgreSQL 기본 모니터링 롤이다.
GRANT CONNECT ON DATABASE contentria TO member_migrator, publishing_migrator, interaction_migrator, notification_migrator, media_migrator, analytics_migrator, coffeechat_migrator, curation_migrator, api_app, batch_app, worker_app, pg_monitor;

-- ------------------------------------------------------------------ member
-- member_migrator가 스키마를 소유하므로 그 안에서만 DDL을 실행할 수 있다.
-- 다른 스키마에는 USAGE도 없어서, 다른 스키마를 참조하는 외래키를 만들 수 없다.
CREATE SCHEMA member AUTHORIZATION member_migrator;

-- api_app: member 테이블의 DML. member_migrator가 앞으로 만드는 테이블에도 자동으로 적용된다.
GRANT USAGE ON SCHEMA member TO api_app;
ALTER DEFAULT PRIVILEGES FOR ROLE member_migrator IN SCHEMA member
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_app;

-- ------------------------------------------------------------------ publishing
CREATE SCHEMA publishing AUTHORIZATION publishing_migrator;

GRANT USAGE ON SCHEMA publishing TO api_app;
ALTER DEFAULT PRIVILEGES FOR ROLE publishing_migrator IN SCHEMA publishing
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_app;

-- ------------------------------------------------------------------ interaction
CREATE SCHEMA interaction AUTHORIZATION interaction_migrator;

GRANT USAGE ON SCHEMA interaction TO api_app;
ALTER DEFAULT PRIVILEGES FOR ROLE interaction_migrator IN SCHEMA interaction
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_app;

-- ------------------------------------------------------------------ notification
CREATE SCHEMA notification AUTHORIZATION notification_migrator;

GRANT USAGE ON SCHEMA notification TO api_app;
ALTER DEFAULT PRIVILEGES FOR ROLE notification_migrator IN SCHEMA notification
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_app;

-- ------------------------------------------------------------------ media
CREATE SCHEMA media AUTHORIZATION media_migrator;

GRANT USAGE ON SCHEMA media TO api_app, batch_app, worker_app;
ALTER DEFAULT PRIVILEGES FOR ROLE media_migrator IN SCHEMA media
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_app;
-- batch: 이미지 정리 잡
ALTER DEFAULT PRIVILEGES FOR ROLE media_migrator IN SCHEMA media
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO batch_app;
-- worker: 영상 변환
ALTER DEFAULT PRIVILEGES FOR ROLE media_migrator IN SCHEMA media
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO worker_app;

-- ------------------------------------------------------------------ analytics
CREATE SCHEMA analytics AUTHORIZATION analytics_migrator;

-- api: 방문 기록과 대시보드 조회. batch: 일별 집계와 지난 방문 지우기
GRANT USAGE ON SCHEMA analytics TO api_app, batch_app;
ALTER DEFAULT PRIVILEGES FOR ROLE analytics_migrator IN SCHEMA analytics
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_app;
ALTER DEFAULT PRIVILEGES FOR ROLE analytics_migrator IN SCHEMA analytics
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO batch_app;

-- ------------------------------------------------------------------ coffeechat
CREATE SCHEMA coffeechat AUTHORIZATION coffeechat_migrator;

GRANT USAGE ON SCHEMA coffeechat TO api_app;
ALTER DEFAULT PRIVILEGES FOR ROLE coffeechat_migrator IN SCHEMA coffeechat
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_app;

-- ------------------------------------------------------------------ curation
CREATE SCHEMA curation AUTHORIZATION curation_migrator;

-- api: 공개 조회 및 관리자 수동 수집. batch: 일간 GitHub Trending 수집·요약·정리
GRANT USAGE ON SCHEMA curation TO api_app, batch_app;
ALTER DEFAULT PRIVILEGES FOR ROLE curation_migrator IN SCHEMA curation
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_app;
ALTER DEFAULT PRIVILEGES FOR ROLE curation_migrator IN SCHEMA curation
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO batch_app;
