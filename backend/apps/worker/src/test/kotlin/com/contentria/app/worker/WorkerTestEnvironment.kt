package com.contentria.app.worker

import org.flywaydb.core.Flyway
import org.springframework.test.context.DynamicPropertyRegistry
import org.testcontainers.containers.BindMode
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.MinIOContainer
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager

/**
 * JVM 내 모든 워커 통합 테스트가 공유하는 PostgreSQL, MinIO, ffmpeg 환경입니다.
 * 워커의 임시 작업 디렉터리를 ffmpeg 컨테이너에도 같은 경로로 마운트해 양쪽에서 동일한 파일 경로를 사용합니다.
 */
object WorkerTestEnvironment {

    const val BUCKET = "contentria-media"

    val workDir: Path = Files.createDirectories(Path.of("build", "transcode-work").toAbsolutePath())

    private val postgres = PostgreSQLContainer("postgres:17").apply {
        start()
        Flyway.configure().dataSource(jdbcUrl, username, password)
            .schemas("media").defaultSchema("media").locations("classpath:db/migration/media").load().migrate()
    }

    /** 공식 MinIO Docker Hub 이미지 배포가 중단되어 무료로 제공되는 Chainguard의 `latest` 이미지를 사용합니다. */
    private val minio = MinIOContainer(
        DockerImageName.parse("cgr.dev/chainguard/minio:latest").asCompatibleSubstituteFor("minio/minio"),
    ).apply { start() }

    /**
     * 컨테이너를 대기 상태로 띄워 두고 매 변환을 exec으로 실행합니다.
     * Linux에서 root 소유 결과물이 남아 삭제에 실패하지 않도록 [workDir] 소유자 UID·GID로 실행합니다.
     */
    val ffmpeg: GenericContainer<*> = GenericContainer(DockerImageName.parse("jrottenberg/ffmpeg:7.1-ubuntu2404"))
        .withCreateContainerCmdModifier {
            it.withEntrypoint("sleep").withCmd("infinity")
                .withUser("${Files.getAttribute(workDir, "unix:uid")}:${Files.getAttribute(workDir, "unix:gid")}")
        }
        .withFileSystemBind(workDir.toString(), workDir.toString(), BindMode.READ_WRITE)
        .apply { start() }

    val storage: S3Client = S3Client.builder()
        .endpointOverride(URI.create(minio.s3URL))
        .region(Region.US_EAST_1)
        .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(minio.userName, minio.password)))
        .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
        .build()
        .apply { createBucket { it.bucket(BUCKET) } }

    private val fixtures = mutableMapOf<String, Path>()

    /**
     * ffmpeg 내장 소스로 [height] 해상도(16:9), [seconds]초 길이의 테스트용 영상을 조합별로 1회 생성합니다.
     */
    fun sample(height: Int, seconds: Int, withAudio: Boolean): Path = synchronized(fixtures) {
        val name = "sample-$height-$seconds-$withAudio.mp4"
        fixtures.getOrPut(name) {
            val target = Files.createDirectories(workDir.resolve("fixtures")).resolve(name)
            val width = height * 16 / 9 / 2 * 2
            val command = mutableListOf("ffmpeg", "-y", "-f", "lavfi", "-i", "testsrc=size=${width}x$height:rate=24:duration=$seconds")
            if (withAudio) command += listOf("-f", "lavfi", "-i", "sine=frequency=440:duration=$seconds", "-c:a", "aac")
            command += listOf("-c:v", "libx264", "-pix_fmt", "yuv420p", target.toString())
            val result = ffmpeg.execInContainer(*command.toTypedArray())
            check(result.exitCode == 0) { result.stderr.takeLast(500) }
            target
        }
    }

    fun execute(sql: String, vararg args: Any?) {
        DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { connection ->
            connection.prepareStatement(sql).use { statement ->
                args.forEachIndexed { i, arg -> statement.setObject(i + 1, arg) }
                statement.executeUpdate()
            }
        }
    }

    /** [sql] 실행 결과의 첫 행을 컬럼명-값 맵으로 반환하며, 결과가 없으면 null을 반환합니다. */
    fun row(sql: String, vararg args: Any?): Map<String, Any?>? =
        DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { connection ->
            connection.prepareStatement(sql).use { statement ->
                args.forEachIndexed { i, arg -> statement.setObject(i + 1, arg) }
                statement.executeQuery().use { result ->
                    if (!result.next()) null else (1..result.metaData.columnCount).associate { result.metaData.getColumnLabel(it) to result.getObject(it) }
                }
            }
        }

    fun register(registry: DynamicPropertyRegistry) {
        registry.add("spring.datasource.url") { postgres.jdbcUrl }
        registry.add("spring.datasource.username") { postgres.username }
        registry.add("spring.datasource.password") { postgres.password }
        registry.add("contentria.media.public-base-url") { "${minio.s3URL}/$BUCKET" }
        registry.add("contentria.media.storage.endpoint") { minio.s3URL }
        registry.add("contentria.media.storage.bucket") { BUCKET }
        registry.add("contentria.media.storage.region") { "us-east-1" }
        registry.add("contentria.media.storage.access-key-id") { minio.userName }
        registry.add("contentria.media.storage.secret-access-key") { minio.password }
        registry.add("contentria.media.worker.transcode.work-dir") { workDir.resolve("jobs").toString() }
    }
}
