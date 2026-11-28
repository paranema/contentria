plugins {
    id("contentria-spring-library-conventions")
}

// 모든 컨텍스트가 공유하는 아웃박스, 릴레이, 인박스 메시징 인프라 모듈입니다 (docs/architecture/03-context-integration.md, 이벤트).
dependencies {
    implementation(project(":shared-kernel"))

    implementation("org.springframework:spring-jdbc")
    api("tools.jackson.module:jackson-module-kotlin")
    // 릴레이의 KafkaTemplate 전송 및 리스너의 재시도·DLT 설정을 제공합니다.
    api("org.springframework.kafka:spring-kafka")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testRuntimeOnly("org.postgresql:postgresql")
}
