package com.contentria.media

import com.contentria.platform.architecture.ContextRules
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.CompositeArchRule

/** 미디어 컨텍스트가 헥사고날 아키텍처 규칙을 준수하는지 검증합니다 (`docs/architecture/02-context-architecture.md`, 컨텍스트별 배정). */
@AnalyzeClasses(packages = ["com.contentria.media"], importOptions = [ImportOption.DoNotIncludeTests::class])
class MediaArchitectureTest {

    @ArchTest
    val hexagonal: ArchRule = CompositeArchRule.of(ContextRules.forHexagonal("media"))
}
