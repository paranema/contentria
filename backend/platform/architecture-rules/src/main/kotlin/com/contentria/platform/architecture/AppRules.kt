package com.contentria.platform.architecture

import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses

/** `apps/` 하위 조립 모듈에 적용되는 아키텍처 규칙입니다 (docs/architecture/01-module-structure.md). */
object AppRules {

    private const val APP_PACKAGE = "com.contentria.app.."

    fun forApps(): List<ArchRule> = listOf(
        usesOnlyContextApisAndConfigurations(),
        hasNoEntities(),
    )

    /**
     * 앱 모듈은 빌드 시점에 각 컨텍스트의 `-core` 모듈에 의존하므로 Gradle만으로는 내부 패키지 접근을 막을 수 없습니다.
     * 따라서 컨텍스트가 공개한 `-api` 타입과 설정 클래스 외의 내부 계층 참조를 ArchUnit으로 차단합니다.
     */
    fun usesOnlyContextApisAndConfigurations(): ArchRule =
        noClasses()
            .that().resideInAPackage(APP_PACKAGE)
            .should().dependOnClassesThat(ContextPackages.anyContextsInternals())
            .because("app은 컨텍스트의 -api 타입과 공개된 설정 클래스만 쓴다 (architecture/01)")
            .allowEmptyShould(true)

    fun hasNoEntities(): ArchRule =
        noClasses()
            .that().resideInAPackage(APP_PACKAGE)
            .should().beAnnotatedWith("jakarta.persistence.Entity")
            .because("app은 도메인 로직을 담지 않는다 (architecture/01)")
            .allowEmptyShould(true)
}
