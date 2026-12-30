plugins {
    id("contentria-spring-boot-app-conventions")
}

dependencies {
    implementation(project(":contexts:member:member-core"))
    implementation(project(":contexts:publishing:publishing-core"))
    implementation(project(":contexts:interaction:interaction-core"))
    implementation(project(":contexts:notification:notification-core"))
    implementation(project(":contexts:media:media-core"))
    implementation(project(":contexts:analytics:analytics-core"))
    implementation(project(":contexts:coffeechat:coffeechat-core"))
    implementation(project(":contexts:curation:curation-core"))

    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-opentelemetry")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-client")
    // 컨텍스트 간 이벤트 릴레이와 소비자를 구성합니다(platform/messaging).
    implementation(project(":platform:messaging"))
    implementation("org.springframework.boot:spring-boot-starter-kafka")

    runtimeOnly("org.postgresql:postgresql")
    runtimeOnly("io.micrometer:micrometer-registry-prometheus")

    // bootRun 실행 시에만 compose.yaml 의존 서비스를 기동하며 실행 JAR와 테스트에는 포함되지 않습니다.
    developmentOnly("org.springframework.boot:spring-boot-docker-compose")

    testImplementation(project(":platform:architecture-rules"))
    testImplementation(libs.archunit.junit5)

    // 실제 PostgreSQL, Kafka, S3 호환 저장소(MinIO) 컨테이너로 통합 테스트를 수행합니다.
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-kafka")
    testImplementation("org.testcontainers:testcontainers-minio")
    testImplementation(platform(libs.aws.bom))
    testImplementation(libs.aws.s3)
    testImplementation("org.flywaydb:flyway-core")
    testImplementation("org.flywaydb:flyway-database-postgresql")
}
