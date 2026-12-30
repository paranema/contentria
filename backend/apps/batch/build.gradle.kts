plugins {
    id("contentria-spring-boot-app-conventions")
}

dependencies {
    // 배치 잡을 제공하는 컨텍스트의 코어 모듈입니다.
    implementation(project(":contexts:media:media-core"))
    implementation(project(":contexts:analytics:analytics-core"))
    implementation(project(":contexts:curation:curation-core"))

    implementation("org.springframework.boot:spring-boot-starter-batch")
    implementation("org.springframework.boot:spring-boot-starter-opentelemetry")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation(project(":platform:architecture-rules"))
    testImplementation(libs.archunit.junit5)

    // 실제 PostgreSQL과 S3 호환 저장소(MinIO) 컨테이너로 배치 잡을 검증합니다.
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-minio")
    testImplementation("org.flywaydb:flyway-core")
    testImplementation("org.flywaydb:flyway-database-postgresql")
    testImplementation(platform(libs.aws.bom))
    testImplementation(libs.aws.s3)
}
