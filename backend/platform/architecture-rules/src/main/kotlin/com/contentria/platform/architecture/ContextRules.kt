package com.contentria.platform.architecture

import com.tngtech.archunit.base.DescribedPredicate.not
import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.domain.properties.HasName.Predicates.name
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.Architectures.layeredArchitecture

/**
 * 컨텍스트 이름을 인자로 받아 검증하는 내부 아키텍처 규칙 모음입니다 (docs/architecture/02-context-architecture.md).
 *
 * 컨텍스트는 계층별로 점진적으로 구현되므로, 아직 인바운드 어댑터 등 특정 계층이 없더라도 규칙이 실패하지 않도록
 * 모든 규칙에 `allowEmptyShould(true)`를 적용합니다.
 *
 * 다른 컨텍스트의 `-core` 모듈 의존 여부는 Gradle 모듈 의존성 그래프에서 이미 컴파일 타임에 차단되므로 여기서 중복 검증하지 않습니다.
 */
object ContextRules {

    private const val SPRING_DATA_REPOSITORY = "org.springframework.data.repository.Repository"

    /** 각 내부 아키텍처 구조에서 다른 컨텍스트의 `-api` 참조가 허용되는 번역 계층 및 메시지 소비자 패키지입니다. */
    enum class InternalStructure(internal val translationLayer: String, internal val messageConsumers: String) {
        HEXAGONAL("adapter.required", "adapter.provided.messaging"),
        LAYERED("infra.client", "presentation.messaging"),
    }

    /** 내부 아키텍처 구조와 무관하게 모든 컨텍스트가 공통으로 준수해야 하는 규칙을 반환합니다. */
    fun forEveryContext(context: String, structure: InternalStructure): List<ArchRule> = listOf(
        otherContextApisOnlyFromTranslationLayer(context, structure),
        apiModuleIsFrameworkFree(context),
        springDataOnlyThroughRepositoryMarker(context),
    )

    /** 공통 규칙을 포함하여 헥사고날 아키텍처 컨텍스트에 적용되는 규칙을 반환합니다. */
    fun forHexagonal(context: String): List<ArchRule> =
        forEveryContext(context, InternalStructure.HEXAGONAL) + listOf(
            hexagonalDomainDependsOnlyOnAllowedPackages(context),
            springDataMarkerOnlyInRequiredPorts(context),
            innerLayersDoNotKnowAdapters(context),
            providedAdaptersDoNotKnowServiceImplementations(context),
        )

    /** 공통 규칙을 포함하여 레이어드 아키텍처 컨텍스트에 적용되는 규칙을 반환합니다. */
    fun forLayered(context: String): List<ArchRule> =
        forEveryContext(context, InternalStructure.LAYERED) + listOf(
            layersDependInOneDirection(context),
            layeredDomainDependsOnlyOnAllowedPackages(context),
        )

    /**
     * `presentation → application → infra` 단방향 의존성과 모든 계층의 `domain` 참조 허용 규칙을 검증합니다 (docs/architecture/02-context-architecture.md, 레이어드).
     * `presentation` 계층은 식별자 같은 값 타입 참조를 위해 `domain` 접근이 허용되며, 리포지토리 직접 호출 여부는 코드 리뷰로 통제합니다.
     * 컨텍스트가 필요한 계층부터 점진적으로 추가될 수 있도록 선택적 계층(`withOptionalLayers(true)`)으로 설정합니다.
     */
    fun layersDependInOneDirection(context: String): ArchRule =
        layeredArchitecture().consideringOnlyDependenciesInLayers()
            .withOptionalLayers(true)
            .layer("Presentation").definedBy(ContextPackages.of(context, "presentation"))
            .layer("Application").definedBy(ContextPackages.of(context, "application"))
            .layer("Domain").definedBy(ContextPackages.of(context, "domain"))
            .layer("Infra").definedBy(ContextPackages.of(context, "infra"))
            .whereLayer("Presentation").mayNotBeAccessedByAnyLayer()
            .whereLayer("Application").mayOnlyBeAccessedByLayers("Presentation")
            .whereLayer("Infra").mayOnlyBeAccessedByLayers("Application")
            .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Infra", "Presentation")
            .because("레이어드 컨텍스트의 계층은 한 방향으로만 의존한다 (architecture/02)")

    /** 레이어드 아키텍처에서는 도메인 계층에 리포지토리를 선언하므로 헥사고날 도메인 허용 패키지에 Spring Data 마커를 추가로 허용합니다. */
    fun layeredDomainDependsOnlyOnAllowedPackages(context: String): ArchRule =
        classes()
            .that().resideInAPackage(ContextPackages.of(context, "domain"))
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "java..",
                "kotlin..",
                "org.jetbrains.annotations..",
                "jakarta.persistence..",
                "org.springframework.data.repository..",
                "com.contentria.shared..",
                ContextPackages.of(context, "domain"),
            )
            .because("레이어드의 domain은 JPA 애노테이션, Spring Data 마커, 공유 커널 외에 아무것도 의존하지 않는다 (architecture/02)")
            .allowEmptyShould(true)

    fun otherContextApisOnlyFromTranslationLayer(context: String, structure: InternalStructure): ArchRule =
        noClasses()
            .that().resideInAPackage(ContextPackages.of(context, ""))
            .and().resideOutsideOfPackages(
                ContextPackages.of(context, structure.translationLayer),
                ContextPackages.of(context, structure.messageConsumers),
            )
            .should().dependOnClassesThat(ContextPackages.anotherContextsApi(context))
            .because("다른 컨텍스트 호출은 번역 계층 한 곳에서만 한다 (architecture/03 호출 규칙 2)")
            .allowEmptyShould(true)

    fun apiModuleIsFrameworkFree(context: String): ArchRule =
        noClasses()
            .that().resideInAPackage(ContextPackages.of(context, "api"))
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..")
            .because("-api 모듈은 서비스로 분리하면 그대로 클라이언트 라이브러리가 된다 (architecture/01)")
            .allowEmptyShould(true)

    fun springDataOnlyThroughRepositoryMarker(context: String): ArchRule =
        noClasses()
            .that().resideInAnyPackage(ContextPackages.of(context, "domain"), ContextPackages.of(context, "application"))
            .should().dependOnClassesThat(
                resideInAPackage("org.springframework.data..").and(not(name(SPRING_DATA_REPOSITORY)))
            )
            .because("Spring Data에서는 Repository 마커만 허용한다 (architecture/02 리포지토리)")
            .allowEmptyShould(true)

    fun hexagonalDomainDependsOnlyOnAllowedPackages(context: String): ArchRule =
        classes()
            .that().resideInAPackage(ContextPackages.of(context, "domain"))
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                "java..",
                "kotlin..",
                "org.jetbrains.annotations..",
                "jakarta.persistence..",
                "com.contentria.shared..",
                ContextPackages.of(context, "domain"),
            )
            .because("헥사고날의 domain은 JPA 애노테이션과 공유 커널 외에 아무것도 의존하지 않는다 (architecture/02)")
            .allowEmptyShould(true)

    fun springDataMarkerOnlyInRequiredPorts(context: String): ArchRule =
        noClasses()
            .that().resideInAPackage(ContextPackages.of(context, "application"))
            .and().resideOutsideOfPackage(ContextPackages.of(context, "application.required"))
            .should().dependOnClassesThat().resideInAPackage("org.springframework.data..")
            .because("헥사고날에서 Spring Data 마커는 application/required의 리포지토리에서만 쓴다 (architecture/02)")
            .allowEmptyShould(true)

    fun innerLayersDoNotKnowAdapters(context: String): ArchRule =
        noClasses()
            .that().resideInAnyPackage(ContextPackages.of(context, "domain"), ContextPackages.of(context, "application"))
            .should().dependOnClassesThat().resideInAPackage(ContextPackages.of(context, "adapter"))
            .because("의존 방향은 안쪽으로만 향한다 (architecture/02)")
            .allowEmptyShould(true)

    fun providedAdaptersDoNotKnowServiceImplementations(context: String): ArchRule =
        noClasses()
            .that().resideInAPackage(ContextPackages.of(context, "adapter.provided"))
            .should().dependOnClassesThat().resideInAPackage(ContextPackages.of(context, "application.service"))
            .because("진입점은 application/provided나 -api의 포트만 호출한다 (architecture/02)")
            .allowEmptyShould(true)
}
