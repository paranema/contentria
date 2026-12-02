plugins {
    id("contentria-spring-library-conventions")
    id("contentria-jpa-conventions")
}

dependencies {
    api(project(":contexts:coffeechat:coffeechat-api"))
    implementation(project(":shared-kernel"))

    // adapter/required/<상대 컨텍스트> 패키지에서만 참조합니다 (ArchUnit으로 강제합니다).
    implementation(project(":contexts:member:member-api"))
    implementation(project(":contexts:publishing:publishing-api"))
    implementation(project(":contexts:interaction:interaction-api"))

    // 아웃박스 이벤트 기록에 사용합니다.
    implementation(project(":platform:messaging"))

    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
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
