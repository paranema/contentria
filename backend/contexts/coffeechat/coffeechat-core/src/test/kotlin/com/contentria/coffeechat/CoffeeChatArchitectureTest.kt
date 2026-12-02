package com.contentria.coffeechat

import com.contentria.platform.architecture.ContextRules
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.CompositeArchRule

/** coffeechat 컨텍스트의 헥사고날 아키텍처 규칙을 검증합니다. */
@AnalyzeClasses(packages = ["com.contentria.coffeechat"], importOptions = [ImportOption.DoNotIncludeTests::class])
class CoffeeChatArchitectureTest {

    @ArchTest
    val hexagonal: ArchRule = CompositeArchRule.of(ContextRules.forHexagonal("coffeechat"))
}
