// 각 컨텍스트와 앱 모듈의 아키텍처 테스트에서 testImplementation으로 사용하는 테스트 전용 규칙 라이브러리입니다.
plugins {
    id("contentria-kotlin-library-conventions")
}

dependencies {
    api(libs.archunit)

    testImplementation("org.assertj:assertj-core")

    // 아키텍처 규칙 자체를 검증하는 테스트 픽스처에서 참조하는 의존성입니다.
    testImplementation("jakarta.persistence:jakarta.persistence-api")
    testImplementation("org.springframework:spring-web")
    testImplementation("org.springframework.data:spring-data-commons")
}
