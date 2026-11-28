plugins {
    id("contentria-spring-library-conventions")
    id("contentria-jpa-conventions")
}

dependencies {
    api(project(":contexts:publishing:publishing-api"))
    implementation(project(":shared-kernel"))

    // adapter/required/member, adapter/required/media 패키지에서만 사용합니다 (ArchUnit으로 강제합니다).
    implementation(project(":contexts:member:member-api"))
    implementation(project(":contexts:media:media-api"))

    // 아웃박스 이벤트 기록에 사용합니다.
    implementation(project(":platform:messaging"))

    implementation("org.springframework.boot:spring-boot-starter-data-jpa")

    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("org.springframework.security:spring-security-core")

    // 마크다운 본문에서 요약 텍스트와 이미지 주소를 추출할 때 사용합니다.
    implementation(libs.commonmark)
    implementation(libs.commonmark.ext.gfm.tables)
    implementation(libs.commonmark.ext.gfm.strikethrough)

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation(project(":platform:architecture-rules"))
    testImplementation(libs.archunit.junit5)

    // 마이그레이션 스키마와 엔티티 매핑의 정합성을 실제 PostgreSQL로 검증합니다.
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.flywaydb:flyway-core")
    testImplementation("org.flywaydb:flyway-database-postgresql")
    testRuntimeOnly("org.postgresql:postgresql")
}
