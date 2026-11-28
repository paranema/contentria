package com.contentria.member.adapter.required.persistence

import com.contentria.member.domain.MemberSchema
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.Credential
import com.contentria.member.domain.emailchange.EmailChangeAttempt
import com.contentria.member.domain.login.LoginAttempt
import com.contentria.member.domain.password.PasswordToken
import com.contentria.member.domain.profile.Profile
import com.contentria.member.domain.session.RefreshToken
import com.contentria.member.domain.signup.SignUpAttempt
import com.contentria.member.domain.withdrawal.WithdrawalAttempt
import org.assertj.core.api.Assertions.assertThatCode
import org.flywaydb.core.Flyway
import org.hibernate.boot.MetadataSources
import org.hibernate.boot.registry.StandardServiceRegistryBuilder
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.testcontainers.postgresql.PostgreSQLContainer

/**
 * 실제 PostgreSQL에 Flyway 마이그레이션을 적용한 뒤 애플리케이션 기동 시점의 `ddl-auto: validate`와 동일하게
 * Hibernate 엔티티 매핑 정합성을 검증합니다.
 *
 * 마이그레이션이 누락된 엔티티 변경을 배포 시점이 아니라 테스트 단계에서 조기에 잡아냅니다.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MigrationMatchesMappingTest {

    private val postgres = PostgreSQLContainer("postgres:17")

    @BeforeAll
    fun migrate() {
        postgres.start()
        Flyway.configure()
            .dataSource(postgres.jdbcUrl, postgres.username, postgres.password)
            .schemas(MemberSchema.NAME)
            .defaultSchema(MemberSchema.NAME)
            .locations("classpath:db/migration/${MemberSchema.NAME}")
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
                .addAnnotatedClass(Account::class.java)
                .addAnnotatedClass(Credential::class.java)
                .addAnnotatedClass(Profile::class.java)
                .addAnnotatedClass(SignUpAttempt::class.java)
                .addAnnotatedClass(LoginAttempt::class.java)
                .addAnnotatedClass(RefreshToken::class.java)
                .addAnnotatedClass(PasswordToken::class.java)
                .addAnnotatedClass(EmailChangeAttempt::class.java)
                .addAnnotatedClass(WithdrawalAttempt::class.java)
                .buildMetadata()
                .buildSessionFactory()
                .close()
        }.doesNotThrowAnyException()
    }
}
