package com.contentria.media.application.provided

/** 버킷에서 이벤트 알림이 올 때마다 워커가 실행하는 영상 트랜스코딩 유스케이스입니다 (`docs/contexts/media/01-rules.md`, 흐름 V2). */
interface TranscodeVideoUseCase {
    /**
     * [rawKey]에 대한 버킷 알림을 처리합니다.
     * 결과와 무관하게 정상 반환되면 메시지 처리가 끝난 것이며, 예외가 던져지면 일시적 실패로 보아 큐가 메시지를 다시 전달합니다.
     */
    fun handle(rawKey: String): TranscodingOutcome
}

enum class TranscodingOutcome { SKIPPED, COMPLETED, FAILED }
