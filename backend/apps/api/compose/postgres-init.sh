#!/bin/sh
# 로컬 compose의 PostgreSQL 데이터 볼륨이 비어 있을 때 최초 1회 실행됩니다.
# 운영과 동일한 스크립트로 롤과 스키마를 생성하며 로컬 비밀번호는 모두 local로 설정합니다.
set -eu

password=local

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
    -v member_migrator_password="$password" \
    -v publishing_migrator_password="$password" \
    -v interaction_migrator_password="$password" \
    -v notification_migrator_password="$password" \
    -v media_migrator_password="$password" \
    -v analytics_migrator_password="$password" \
    -v coffeechat_migrator_password="$password" \
    -v api_app_password="$password" \
    -v batch_app_password="$password" \
    -v worker_app_password="$password" \
    -f /database-init/01-database-and-roles.sql

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname contentria \
    -f /database-init/02-schemas-and-grants.sql
