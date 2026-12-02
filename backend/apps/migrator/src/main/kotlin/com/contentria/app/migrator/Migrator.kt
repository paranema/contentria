package com.contentria.app.migrator

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.output.MigrateResult

/**
 * 스키마 마이그레이션 대상 컨텍스트입니다.
 * 스키마 이름, 마이그레이션 경로, 소유 롤이 모두 컨텍스트 이름을 따릅니다(docs/architecture/04-database-structure.md).
 */
data class ContextSchema(val context: String) {
    val schema: String get() = context
    val location: String get() = "classpath:db/migration/$context"
    val usernameVariable: String get() = "${context.uppercase()}_MIGRATOR_USERNAME"
    val passwordVariable: String get() = "${context.uppercase()}_MIGRATOR_PASSWORD"
}

/** [main]이 컨텍스트별 접속 정보와 함께 읽는 데이터베이스 URL 환경 변수입니다(전체 목록: apps/migrator/.env.sample). */
const val DATABASE_URL_VARIABLE = "MIGRATION_DATABASE_URL"

data class Credentials(val username: String, val password: String)

/**
 * 컨텍스트마다 해당 컨텍스트의 전용 마이그레이션 롤로 Flyway 마이그레이션을 실행합니다.
 *
 * 컨텍스트별로 스키마, 이력 테이블, 접속 계정을 분리하므로 다른 컨텍스트의 스키마에 접근할 수 없으며,
 * 향후 특정 컨텍스트를 독립 데이터베이스로 분리할 때도 해당 스키마만 이전할 수 있습니다.
 */
class Migrator(
    private val databaseUrl: String,
    private val credentialsOf: (ContextSchema) -> Credentials,
) {

    fun migrateAll(contexts: List<ContextSchema> = CONTEXTS): List<MigrateResult> = contexts.map(::migrate)

    fun migrate(context: ContextSchema): MigrateResult {
        val credentials = credentialsOf(context)
        return Flyway.configure()
            .dataSource(databaseUrl, credentials.username, credentials.password)
            .schemas(context.schema)
            .defaultSchema(context.schema)
            // 스키마와 소유자는 infra/database에서 미리 생성하며, 마이그레이션 롤에는 스키마 생성 권한을 부여하지 않습니다.
            .createSchemas(false)
            .locations(context.location)
            .failOnMissingLocations(true)
            .load()
            .migrate()
    }

    companion object {
        /** 스키마를 보유한 전체 컨텍스트 목록입니다. 새 컨텍스트에 첫 마이그레이션이 추가되면 여기에 등록합니다. */
        val CONTEXTS = listOf(
            ContextSchema("member"),
            ContextSchema("publishing"),
            ContextSchema("interaction"),
            ContextSchema("notification"),
            ContextSchema("media"),
            ContextSchema("analytics"),
            ContextSchema("coffeechat"),
        )
    }
}

/**
 * 마이그레이션 Job(ArgoCD PreSync)의 진입점입니다.
 * 하나라도 실패하면 0이 아닌 종료 코드를 반환해 새 버전 애플리케이션 배포를 중단합니다.
 */
fun main() {
    val environment = System.getenv()
    fun required(name: String): String =
        environment[name]?.takeIf { it.isNotBlank() } ?: error("Environment variable $name is not set")

    val migrator = Migrator(required(DATABASE_URL_VARIABLE)) { context ->
        Credentials(required(context.usernameVariable), required(context.passwordVariable))
    }

    migrator.migrateAll().forEach { result ->
        println("${result.schemaName}: ${result.migrationsExecuted} migration(s) applied, now at version ${result.targetSchemaVersion ?: result.initialSchemaVersion}")
    }
}
