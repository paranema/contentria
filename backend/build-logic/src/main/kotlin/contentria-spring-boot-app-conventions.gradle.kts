import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    id("contentria-kotlin-common-conventions")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    id("org.jetbrains.kotlin.plugin.spring") // 컨벤션 스크립트에서는 정식 플러그인 ID를 사용합니다.
}

// Dockerfile과 CI에서 모든 앱의 실행 JAR를 동일한 경로(build/libs/application.jar)로 참조합니다.
// 버전이 포함된 파일명은 -plain.jar나 이전 버전 산출물과 혼동될 수 있어 고정된 이름을 사용합니다.
tasks.named<BootJar>("bootJar") {
    archiveFileName = "application.jar"
}

// 클래스패스 외부에 있는 .env.sample 파일만 변경되었을 때도 테스트가 UP-TO-DATE로 생략되지 않도록 테스트 입력으로 등록합니다.
tasks.named<Test>("test") {
    inputs.files(layout.projectDirectory.file(".env.sample"))
        .withPropertyName("envSample")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
