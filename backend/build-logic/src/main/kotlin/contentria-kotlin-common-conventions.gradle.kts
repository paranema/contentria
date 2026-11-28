plugins {
    kotlin("jvm")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

group = "com.contentria"
version = "1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.slf4j:slf4j-api")
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        val javaVersion = libs.findVersion("java").get().requiredVersion
        languageVersion = JavaLanguageVersion.of(javaVersion)
    }
}

tasks {
    // IDE 편의를 위해 src/main/resources에 둔 .env 파일이 BOOT-INF/classes나 Docker 이미지 레이어에 포함되어
    // 실제 비밀정보가 유출되지 않도록 패키징에서 제외합니다. 런타임 JAR에 불필요한 .env.sample도 함께 제외합니다.
    withType<ProcessResources> {
        exclude("**/.env", "**/.env.sample")
    }

    named<Test>("test") {
        useJUnitPlatform()

        maxHeapSize = "1G"

        // 실행할 @Test 메서드가 없더라도 빌드가 실패하지 않도록 설정합니다.
        failOnNoDiscoveredTests = false

        testLogging {
            events("passed", "skipped", "failed")
        }
    }
}