package com.contentria.media.domain.video

import com.contentria.shared.exception.DomainException

sealed class VideoException(message: String) : DomainException(message) {

    /** 지원하지 않는 영상 형식일 때 발생합니다 (`01-rules` 흐름 V1의 1번). */
    class UnsupportedFormat :
        VideoException("Videos are MP4, MOV, WebM or MKV")

    /** 영상 파일 크기가 허용 범위를 벗어났을 때 발생합니다 (`01-rules` 흐름 V1의 2번). */
    class InvalidSize :
        VideoException("A video is 1 byte to ${Video.MAX_SIZE_BYTES} bytes")

    class InvalidFileName :
        VideoException("A file name is 1-${Video.FILE_NAME_MAX_LENGTH} characters")

    /** 트랜스코딩 진행 중이 아닌 영상을 완료 처리하려 할 때 발생합니다. */
    class NotTranscoding :
        VideoException("Only a video being transcoded can be completed")
}
