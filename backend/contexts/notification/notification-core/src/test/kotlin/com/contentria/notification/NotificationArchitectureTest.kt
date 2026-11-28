package com.contentria.notification

import com.contentria.platform.architecture.ContextRules
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.CompositeArchRule

/** notification 컨텍스트가 계층형 아키텍처 규칙을 준수하는지 검증합니다 (docs/architecture/02-context-architecture.md, 컨텍스트별 배정). */
@AnalyzeClasses(packages = ["com.contentria.notification"], importOptions = [ImportOption.DoNotIncludeTests::class])
class NotificationArchitectureTest {

    @ArchTest
    val layered: ArchRule = CompositeArchRule.of(ContextRules.forLayered("notification"))
}
