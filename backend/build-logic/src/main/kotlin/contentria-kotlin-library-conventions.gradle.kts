// Spring 런타임에 의존하지 않는 순수 Kotlin 라이브러리 컨벤션입니다.
// 다른 컨텍스트나 향후 분리된 서비스의 클라이언트가 참조하는 <컨텍스트>-api 및 shared-kernel 모듈에서 사용하며,
// 의존성 버전 관리만 Spring Boot BOM을 통해 수행합니다.
plugins {
    id("contentria-kotlin-common-conventions")
    id("io.spring.dependency-management")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencyManagement {
    imports {
        val springBootVersion = libs.findVersion("spring-boot").get().requiredVersion
        mavenBom("org.springframework.boot:spring-boot-dependencies:$springBootVersion")
    }
}
