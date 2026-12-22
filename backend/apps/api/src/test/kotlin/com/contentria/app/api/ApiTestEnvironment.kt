package com.contentria.app.api

import org.flywaydb.core.Flyway
import org.springframework.test.context.DynamicPropertyRegistry
import org.testcontainers.containers.MinIOContainer
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import java.net.URI
import org.testcontainers.kafka.KafkaContainer
import org.testcontainers.utility.DockerImageName
import org.testcontainers.postgresql.PostgreSQLContainer
import java.sql.DriverManager
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

/** JVM 내 모든 API 통합 테스트가 공유하는 PostgreSQL, Kafka, MinIO, 가짜 Google 환경입니다. */
object ApiTestEnvironment {

    const val LOGIN_SUCCESS_URL = "http://frontend.test/login/callback"
    const val LOGIN_FAILURE_URL = "http://frontend.test/login"
    const val LINK_RESULT_URL = "http://frontend.test/settings/account"
    const val SEED_ADMIN_EMAIL = "seed-admin@contentria.com"

    /** migrator와 동일하게 컨텍스트별로 Flyway를 실행합니다. */
    private val postgres = PostgreSQLContainer("postgres:17").apply {
        start()
        listOf("member", "publishing", "interaction", "notification", "media", "analytics", "coffeechat", "curation").forEach { context ->
            Flyway.configure()
                .dataSource(jdbcUrl, username, password)
                .schemas(context)
                .defaultSchema(context)
                .locations("classpath:db/migration/$context")
                .load()
                .migrate()
        }
    }

    val google = FakeOidcProvider().apply { start() }

    /**
     * Cloudflare R2와 동일한 S3 호환 이미지 저장소이며 공개 도메인과 같이 익명 읽기를 허용합니다.
     * 공식 MinIO Docker Hub 이미지 배포가 중단되어 무료로 제공되는 Chainguard의 `latest` 이미지를 사용합니다.
     */
    private val minio = MinIOContainer(
        DockerImageName.parse("cgr.dev/chainguard/minio:latest").asCompatibleSubstituteFor("minio/minio"),
    ).apply { start() }

    const val MEDIA_BUCKET = "contentria-media"

    /** 테스트 버킷 초기 설정 및 API 호출 후 저장소 상태 확인에 사용하는 S3 클라이언트입니다. */
    val storage: S3Client = S3Client.builder()
        .endpointOverride(URI.create(minio.s3URL))
        .region(Region.US_EAST_1)
        .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(minio.userName, minio.password)))
        .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
        .build()
        .apply {
            createBucket { it.bucket(MEDIA_BUCKET) }
            putBucketPolicy {
                it.bucket(MEDIA_BUCKET).policy(
                    """{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},""" +
                        """"Action":["s3:GetObject"],"Resource":["arn:aws:s3:::$MEDIA_BUCKET/*"]}]}""",
                )
            }
        }

    /** 테스트에서 이미지 공개 주소의 접두어로 사용하는 경로 방식 S3 버킷 주소입니다. */
    val mediaPublicBaseUrl: String get() = "${minio.s3URL}/$MEDIA_BUCKET"

    /** 로컬 개발 환경과 동일하게 첫 사용 시점에 토픽이 자동 생성됩니다. */
    val kafka = KafkaContainer("apache/kafka:4.1.0").apply { start() }

    private val visitorKeySecret = UUID.randomUUID().toString() + UUID.randomUUID()

    private val accessTokenSecret = Base64.getEncoder().encodeToString(ByteArray(32).also(SecureRandom()::nextBytes))

    /** [sql] 실행 결과의 첫 행을 컬럼명-값 맵으로 반환하며, 결과가 없으면 null을 반환합니다. */
    fun row(sql: String, vararg args: Any): Map<String, Any?>? =
        DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { connection ->
            connection.prepareStatement(sql).use { statement ->
                args.forEachIndexed { i, arg -> statement.setObject(i + 1, arg) }
                statement.executeQuery().use { rows ->
                    if (!rows.next()) return null
                    (1..rows.metaData.columnCount).associate { rows.metaData.getColumnLabel(it) to rows.getObject(it) }
                }
            }
        }

    /** 아직 API로 만들 수 없는 상태(예: 계정 정지)를 준비할 때 슈퍼유저 권한으로 [sql]을 실행합니다. */
    fun execute(sql: String, vararg args: Any) {
        DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { connection ->
            connection.prepareStatement(sql).use { statement ->
                args.forEachIndexed { i, arg -> statement.setObject(i + 1, arg) }
                statement.executeUpdate()
            }
        }
    }

    fun register(registry: DynamicPropertyRegistry) {
        registry.add("management.server.port") { 0 }
        registry.add("spring.datasource.url") { postgres.jdbcUrl }
        registry.add("spring.datasource.username") { postgres.username }
        registry.add("spring.datasource.password") { postgres.password }

        registry.add("spring.kafka.bootstrap-servers") { kafka.bootstrapServers }
        registry.add("contentria.messaging.relay.interval") { "100ms" }

        registry.add("contentria.analytics.visitor-key-secret") { visitorKeySecret }

        registry.add("contentria.media.public-base-url") { mediaPublicBaseUrl }
        registry.add("contentria.media.storage.endpoint") { minio.s3URL }
        registry.add("contentria.media.storage.bucket") { MEDIA_BUCKET }
        registry.add("contentria.media.storage.region") { "us-east-1" }
        registry.add("contentria.media.storage.access-key-id") { minio.userName }
        registry.add("contentria.media.storage.secret-access-key") { minio.password }

        registry.add("contentria.member.access-token.secret") { accessTokenSecret }
        registry.add("contentria.member.cookie.secure") { false }
        registry.add("contentria.member.mail.mode") { "log" }
        // Google 대신 FakeHumanVerifier가 검증하므로 외부로 전송되지 않는 임의 키를 설정합니다.
        registry.add("contentria.member.recaptcha.v3-secret-key") { UUID.randomUUID().toString() }
        registry.add("contentria.member.recaptcha.v2-secret-key") { UUID.randomUUID().toString() }
        registry.add("contentria.member.social.login-success-url") { LOGIN_SUCCESS_URL }
        registry.add("contentria.member.social.login-failure-url") { LOGIN_FAILURE_URL }
        registry.add("contentria.member.social.link-result-url") { LINK_RESULT_URL }
        registry.add("contentria.member.admin.emails") { SEED_ADMIN_EMAIL }

        // issuer를 포함한 나머지 Google 기본 설정은 Spring Boot 기본값을 그대로 유지합니다.
        registry.add("spring.security.oauth2.client.registration.google.client-id") { FakeOidcProvider.CLIENT_ID }
        registry.add("spring.security.oauth2.client.registration.google.client-secret") { "test-${UUID.randomUUID()}" }
        registry.add("spring.security.oauth2.client.provider.google.authorization-uri") { google.url("/authorize") }
        registry.add("spring.security.oauth2.client.provider.google.token-uri") { google.url("/token") }
        registry.add("spring.security.oauth2.client.provider.google.jwk-set-uri") { google.url("/jwks") }
    }
}
