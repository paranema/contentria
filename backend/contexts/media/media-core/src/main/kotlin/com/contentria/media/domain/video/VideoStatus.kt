package com.contentria.media.domain.video

/** 영상 생명주기 상태입니다 (`docs/contexts/media/01-rules.md`, 영상의 상태). */
enum class VideoStatus {
    /** 업로드 URL이 발급되어 원본 파일 업로드 또는 트랜스코더의 처리를 기다리는 상태입니다. */
    PENDING,

    /** 워커 트랜스코더가 변환을 진행 중인 상태입니다. */
    PROCESSING,

    /** HLS 스트리밍 산출물과 포스터 이미지가 생성되어 재생 가능한 상태입니다. */
    COMPLETED,

    /** 유효한 영상이 아니거나, 최대 길이를 초과했거나, 변환이 너무 오래 정체되어 영구 실패한 상태입니다. */
    FAILED,
    ;

    val isFinal: Boolean get() = this == COMPLETED || this == FAILED
}
