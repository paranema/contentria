package com.contentria.media.domain.image

/** 이미지 생명주기 상태입니다 (`docs/contexts/media/02-implementation.md`, 애그리거트 경계). 거부되거나 삭제된 이미지는 별도 상태를 남기지 않고 즉시 제거됩니다. */
enum class MediaStatus {

    /** 업로드 URL이 발급되었으나 아직 파일 검증이 완료되지 않은 상태입니다. */
    UPLOADING,

    /** 파일 검증을 통과하여 게시글에 첨부할 수 있는 상태입니다. */
    READY,
}
