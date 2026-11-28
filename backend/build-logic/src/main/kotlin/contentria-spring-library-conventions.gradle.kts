import org.gradle.jvm.tasks.Jar
import org.gradle.kotlin.dsl.named
import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    id("contentria-kotlin-common-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    id("org.jetbrains.kotlin.plugin.spring") // 컨벤션 스크립트에서는 정식 플러그인 ID를 사용합니다.
}

// 라이브러리 모듈은 다른 모듈에서 참조할 수 있도록 bootJar를 비활성화하고 일반 JAR만 생성합니다.
tasks.named<BootJar>("bootJar") {
    enabled = false
}

tasks.named<Jar>("jar") {
    enabled = true
}