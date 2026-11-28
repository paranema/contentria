package com.contentria.platform.architecture

import com.tngtech.archunit.base.DescribedPredicate
import com.tngtech.archunit.core.domain.JavaClass

/**
 * 컨텍스트 패키지 명명 규칙을 정의합니다 (docs/architecture/01-module-structure.md).
 * 컨텍스트 코드는 `com.contentria.<context>` 하위에, 외부 공개 계약은 `com.contentria.<context>.api` 하위에 위치합니다.
 */
internal object ContextPackages {

    private const val ROOT = "com.contentria"

    /** [ROOT] 하위 최상위 패키지 중 바운디드 컨텍스트가 아닌 패키지 목록입니다. */
    private val NOT_CONTEXTS = setOf("app", "shared", "platform")

    /** 컨텍스트 외부에서 직접 접근할 수 없는 컨텍스트 내부 계층 목록입니다. */
    private val INTERNAL_LAYERS = setOf("domain", "application", "adapter", "presentation", "infra")

    /** [context]의 [subPackage]를 가리키는 ArchUnit 패키지 패턴을 반환합니다. [subPackage]가 비어 있으면 컨텍스트 전체를 의미합니다. */
    fun of(context: String, subPackage: String): String =
        if (subPackage.isEmpty()) "$ROOT.$context.." else "$ROOT.$context.$subPackage.."

    fun anotherContextsApi(context: String): DescribedPredicate<JavaClass> =
        object : DescribedPredicate<JavaClass>("belong to another context's -api") {
            override fun test(input: JavaClass): Boolean {
                val (owner, layer) = contextAndLayerOf(input) ?: return false
                return owner != context && layer == "api"
            }
        }

    fun anyContextsInternals(): DescribedPredicate<JavaClass> =
        object : DescribedPredicate<JavaClass>("belong to a context's internal layer") {
            override fun test(input: JavaClass): Boolean {
                val (_, layer) = contextAndLayerOf(input) ?: return false
                return layer in INTERNAL_LAYERS
            }
        }

    /** `com.contentria.<context>.<layer>...` 패키지에서 `(context, layer)` 쌍을 추출하며, 컨텍스트 외부 패키지면 null을 반환합니다. */
    private fun contextAndLayerOf(javaClass: JavaClass): Pair<String, String>? {
        val parts = javaClass.packageName.split('.')
        if (parts.size < 4 || parts[0] != "com" || parts[1] != "contentria") return null
        if (parts[2] in NOT_CONTEXTS) return null
        return parts[2] to parts[3]
    }
}
