plugins {
    id("contentria-spring-boot-app-conventions")
}

dependencies {
    // 영상 변환 기능을 제공하는 컨텍스트의 코어 모듈입니다.
    implementation(project(":contexts:media:media-core"))

    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-opentelemetry")

    runtimeOnly("org.postgresql:postgresql")

    testImplementation(project(":platform:architecture-rules"))
    testImplementation(libs.archunit.junit5)

    // 실제 PostgreSQL, S3 호환 저장소(MinIO), ffmpeg 컨테이너로 영상 변환을 검증합니다.
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-minio")
    testImplementation("org.flywaydb:flyway-core")
    testImplementation("org.flywaydb:flyway-database-postgresql")
    testImplementation(platform(libs.aws.bom))
    testImplementation(libs.aws.s3)
}
