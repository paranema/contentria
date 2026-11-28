package com.contentria.media.application.provided

/** 장기 정체된 변환 건이나 미사용 영상을 오래된 순서대로 일괄 정리합니다 (`docs/contexts/media/01-rules.md`, 흐름 V5). */
interface CleanUpVideosUseCase {
    fun cleanUp(): VideoCleanupReport
}

/**
 * [markedFailed]는 변환이 너무 오래 지연되어 실패로 전환한 영상 수이고, [removed]는 스토리지 파일과 함께 삭제한 영상 수입니다.
 * [failed] 건의 영상은 DB 레코드를 유지하며 다음 실행에서 다시 정리를 시도합니다.
 */
data class VideoCleanupReport(val markedFailed: Int, val removed: Int, val failed: Int)
