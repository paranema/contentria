#!/bin/sh
# apps/migrator의 Migrator와 동일한 규칙으로 컨텍스트별 스키마, 이력 테이블, 마이그레이션 롤을 분리해 실행합니다.
# 스키마 자체는 postgres-init.sh에서 미리 생성하므로 여기서는 생성하지 않습니다.
#
# Spring Boot의 docker compose up --wait는 종료된 컨테이너를 실패로 간주하므로 실행 후에도 프로세스를 유지합니다.
# 모든 마이그레이션이 끝나면 /tmp/done을 생성해 헬스체크를 통과시킵니다.
set -eu

# 컨테이너 재시작 시 이전 실행의 /tmp/done이 남아 헬스체크가 조기 통과하지 않도록 먼저 삭제합니다.
rm -f /tmp/done

for dir in /migrations/*/; do
    context=$(basename "$dir")
    flyway \
        -url=jdbc:postgresql://postgres:5432/contentria \
        -user="${context}_migrator" \
        -password=local \
        -schemas="$context" \
        -defaultSchema="$context" \
        -createSchemas=false \
        -locations="filesystem:$dir" \
        -failOnMissingLocations=true \
        migrate
done

touch /tmp/done
trap 'exit 0' TERM
sleep infinity &
wait
