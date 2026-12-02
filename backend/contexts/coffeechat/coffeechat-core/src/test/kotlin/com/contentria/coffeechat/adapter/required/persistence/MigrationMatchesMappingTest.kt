package com.contentria.coffeechat.adapter.required.persistence

import com.contentria.coffeechat.domain.CoffeeChatSchema
import com.contentria.coffeechat.domain.message.CoffeeChatMessage
import com.contentria.coffeechat.domain.session.CoffeeChatSession
import com.contentria.coffeechat.domain.setting.BlogCoffeeChatSetting
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.flywaydb.core.Flyway
import org.hibernate.boot.MetadataSources
import org.hibernate.boot.registry.StandardServiceRegistryBuilder
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.testcontainers.postgresql.PostgreSQLContainer
import java.sql.DriverManager
import java.sql.SQLException
import java.util.UUID

/** Flyway 마이그레이션과 JPA 엔티티 매핑 및 DB 유니크·체크 제약을 검증합니다. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MigrationMatchesMappingTest {

    private val postgres = PostgreSQLContainer("postgres:17")

    @BeforeAll
    fun migrate() {
        postgres.start()
        Flyway.configure()
            .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
            .schemas(CoffeeChatSchema.NAME)
            .defaultSchema(CoffeeChatSchema.NAME)
            .locations("classpath:db/migration/${CoffeeChatSchema.NAME}")
            .failOnMissingLocations(true)
            .load()
            .migrate()
    }

    @AfterAll
    fun stop() = postgres.stop()

    @Test
    @DisplayName("마이그레이션으로 만든 스키마가 엔티티 매핑과 일치한다")
    fun `migrated schema matches the entity mappings`() {
        val registry = StandardServiceRegistryBuilder()
            .applySetting("jakarta.persistence.jdbc.url", postgres.jdbcUrl)
            .applySetting("jakarta.persistence.jdbc.user", postgres.username)
            .applySetting("jakarta.persistence.jdbc.password", postgres.password)
            .applySetting("hibernate.hbm2ddl.auto", "validate")
            .build()

        assertThatCode {
            MetadataSources(registry)
                .addAnnotatedClass(BlogCoffeeChatSetting::class.java)
                .addAnnotatedClass(CoffeeChatSession::class.java)
                .addAnnotatedClass(CoffeeChatMessage::class.java)
                .buildMetadata()
                .buildSessionFactory()
                .close()
        }.doesNotThrowAnyException()
    }

    @Test
    @DisplayName("같은 블로그와 신청자 조합에서 열려 있는(PENDING, ACTIVE) 세션은 하나만 허용하고 종료 후에는 다시 허용한다")
    fun `partial unique index blocks duplicate open sessions`() {
        val blog = UUID.randomUUID()
        val host = UUID.randomUUID()
        val guest = UUID.randomUUID()
        val first = insertSession(blog, host, guest, "PENDING")

        assertThatThrownBy { insertSession(blog, host, guest, "ACTIVE") }
            .isInstanceOf(SQLException::class.java)
            .hasMessageContaining("uq_sessions_blog_guest_open")

        execute("UPDATE coffeechat.sessions SET status = 'COMPLETED', closed_at = now() WHERE id = '$first'")
        assertThatCode { insertSession(blog, host, guest, "PENDING") }.doesNotThrowAnyException()
    }

    private fun insertSession(blogId: UUID, hostId: UUID, guestId: UUID, status: String): UUID {
        val id = UUID.randomUUID()
        execute(
            "INSERT INTO coffeechat.sessions " +
                "(id, blog_id, host_id, guest_id, status, pricing_type, application_message, expires_at, last_message_at, created_at, updated_at) " +
                "VALUES ('$id', '$blogId', '$hostId', '$guestId', '$status', 'FREE', '안녕하세요, 커리어 관련해 상담 신청드립니다.', now() + interval '7 days', now(), now(), now())",
        )
        return id
    }

    private fun execute(sql: String) {
        DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use {
            it.createStatement().execute(sql)
        }
    }
}
