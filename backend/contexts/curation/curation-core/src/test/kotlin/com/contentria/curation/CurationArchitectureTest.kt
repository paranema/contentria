package com.contentria.curation

import com.contentria.platform.architecture.ContextRules
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.CompositeArchRule

/** curation 컨텍스트의 헥사고날 아키텍처 규칙을 검증합니다. */
@AnalyzeClasses(packages = ["com.contentria.curation"], importOptions = [ImportOption.DoNotIncludeTests::class])
class CurationArchitectureTest {

    @ArchTest
    val hexagonal: ArchRule = CompositeArchRule.of(ContextRules.forHexagonal("curation"))
}
