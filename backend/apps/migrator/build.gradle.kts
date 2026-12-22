plugins {
    id("contentria-spring-boot-app-conventions")
}

// 각 컨텍스트 코어 모듈의 JPA 자동 설정이 활성화되지 않도록 Spring 컨텍스트 없이 일반 main 함수를 실행합니다.
springBoot {
    mainClass = "com.contentria.app.migrator.MigratorKt"
}

dependencies {
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")
    runtimeOnly("ch.qos.logback:logback-classic")

    // 각 컨텍스트의 마이그레이션 리소스(db/migration/<컨텍스트>)만 참조합니다.
    runtimeOnly(project(":contexts:member:member-core"))
    runtimeOnly(project(":contexts:publishing:publishing-core"))
    runtimeOnly(project(":contexts:interaction:interaction-core"))
    runtimeOnly(project(":contexts:notification:notification-core"))
    runtimeOnly(project(":contexts:media:media-core"))
    runtimeOnly(project(":contexts:analytics:analytics-core"))
    runtimeOnly(project(":contexts:coffeechat:coffeechat-core"))
    runtimeOnly(project(":contexts:curation:curation-core"))

    testImplementation("org.assertj:assertj-core")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation(project(":platform:architecture-rules"))
    testImplementation(libs.archunit.junit5)
}
