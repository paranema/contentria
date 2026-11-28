plugins {
    id("contentria-spring-library-conventions")
    id("contentria-jpa-conventions")
}

dependencies {
    api(project(":contexts:media:media-api"))
    implementation(project(":shared-kernel"))

    implementation("org.springframework.boot:spring-boot-starter-data-jpa")

    // S3 호환 API를 통해 Cloudflare R2 스토리지를 사용합니다.
    implementation(platform(libs.aws.bom))
    implementation(libs.aws.s3)

    // 정리 배치 잡 정의용이며, Spring Batch 런타임은 잡을 실행하는 apps/batch만 보유합니다.
    compileOnly("org.springframework.boot:spring-boot-starter-batch")

    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.springframework.security:spring-security-core")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation(project(":platform:architecture-rules"))
    testImplementation(libs.archunit.junit5)

    // Flyway 마이그레이션과 JPA 엔티티 매핑의 정합성을 실제 PostgreSQL 컨테이너로 검증합니다.
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.flywaydb:flyway-core")
    testImplementation("org.flywaydb:flyway-database-postgresql")
    testRuntimeOnly("org.postgresql:postgresql")
}
