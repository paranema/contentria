package com.contentria.media.application.provided

/** 만료되거나 미사용 상태인 이미지를 오래된 순서대로 일괄 정리합니다 (`docs/contexts/media/01-rules.md`, 흐름 6). */
interface CleanUpImagesUseCase {
    fun cleanUp(): CleanupReport
}

/** [failed] 건의 이미지는 DB 레코드를 유지하며 다음 실행에서 다시 정리를 시도합니다. */
data class CleanupReport(val removed: Int, val failed: Int)
