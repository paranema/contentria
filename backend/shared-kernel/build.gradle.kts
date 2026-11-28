plugins {
    id("contentria-kotlin-library-conventions")
    id("contentria-jpa-conventions")
}

dependencies {
    // AuditableEntity의 매핑 애노테이션만 컴파일 시점에 참조하며, 실제 JPA 구현체는 각 컨텍스트에서 제공합니다.
    compileOnly("jakarta.persistence:jakarta.persistence-api")

    testImplementation("org.assertj:assertj-core")
}
