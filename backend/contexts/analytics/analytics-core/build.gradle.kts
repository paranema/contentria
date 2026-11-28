plugins {
    id("contentria-spring-library-conventions")
    id("contentria-jpa-conventions")
}

dependencies {
    api(project(":contexts:analytics:analytics-api"))
    implementation(project(":shared-kernel"))

    // infra/client 패키지에서만 사용합니다 (ArchUnit으로 강제합니다).
    implementation(project(":contexts:publishing:publishing-api"))

    implementation("org.springframework.boot:spring-boot-starter-data-jpa")

    // 일별 집계 배치 잡용 의존성이며, 실제 Spring Batch 런타임은 잡을 실행하는 apps/batch가 가집니다.
    compileOnly("org.springframework.boot:spring-boot-starter-batch")

    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.springframework.security:spring-security-core")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation(project(":platform:architecture-rules"))
    testImplementation(libs.archunit.junit5)

    // 마이그레이션 스키마와 엔티티 매핑의 정합성을 실제 PostgreSQL로 검증합니다.
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.flywaydb:flyway-core")
    testImplementation("org.flywaydb:flyway-database-postgresql")
    testRuntimeOnly("org.postgresql:postgresql")
}
