package com.contentria.platform.architecture

import java.nio.file.Path
import kotlin.io.path.readLines
import kotlin.io.path.readText

/**
 * 앱의 `.env.sample`에 문서화된 환경 변수와 설정 파일이 실제로 읽는 환경 변수를 추출합니다 (backend/README.md, "설정").
 * 주석 처리된 줄도 기본값을 문서화한 항목이므로 유효한 환경 변수 목록으로 간주합니다.
 */
object EnvSample {

    private val listed = Regex("""^#?\s*([A-Z][A-Z0-9_]*)=""")
    private val placeholder = Regex("""\$\{([A-Z][A-Z0-9_]*)""")

    fun variablesListedIn(sample: Path): Set<String> =
        sample.readLines().mapNotNull { listed.find(it.trim())?.groupValues?.get(1) }.toSet()

    /** 속성 참조를 제외하고 `${DATABASE_URL:...}` 형태의 환경 변수 플레이스홀더만 추출합니다. */
    fun variablesReadBy(config: Path): Set<String> =
        placeholder.findAll(config.readText()).map { it.groupValues[1] }.toSet()
}
