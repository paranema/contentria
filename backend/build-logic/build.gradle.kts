plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

// Precompiled script plugin(src/main/kotlin/*.gradle.kts)에서는 plugins 블록에 버전을 명시할 수 없습니다.
// 플러그인 구현체가 build-logic 클래스패스에 먼저 로드되어야 하므로 컨벤션 스크립트에서 사용할 플러그인 의존성을 이곳에 선언합니다.
dependencies {
    implementation("org.springframework.boot:spring-boot-gradle-plugin:${libs.versions.spring.boot.get()}")
    implementation("io.spring.gradle:dependency-management-plugin:${libs.versions.spring.dependency.management.get()}")

    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.asProvider().get()}")
    implementation("org.jetbrains.kotlin:kotlin-allopen:${libs.versions.kotlin.asProvider().get()}")
    implementation("org.jetbrains.kotlin:kotlin-noarg:${libs.versions.kotlin.asProvider().get()}")
}