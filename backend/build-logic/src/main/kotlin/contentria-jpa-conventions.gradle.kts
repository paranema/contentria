plugins {
    id("org.jetbrains.kotlin.plugin.jpa")        // JPA 엔티티용 기본 생성자를 합성합니다.
    id("org.jetbrains.kotlin.plugin.allopen")    // 지연 로딩 프록시 생성을 위해 클래스를 open으로 변경합니다.
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}