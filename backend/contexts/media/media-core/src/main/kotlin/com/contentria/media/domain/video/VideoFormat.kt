package com.contentria.media.domain.video

/** 게시글에 첨부할 수 있는 영상 컨테이너 형식입니다 (`docs/contexts/media/01-rules.md`, 영상의 처음 정하는 값). */
enum class VideoFormat(val contentType: String, val extension: String) {
    MP4("video/mp4", "mp4"),
    MOV("video/quicktime", "mov"),
    WEBM("video/webm", "webm"),
    MKV("video/x-matroska", "mkv"),
    ;

    companion object {
        /** 선언된 [contentType]에 해당하는 형식을 반환하며, 허용하지 않는 형식이면 `null`을 반환합니다. */
        fun of(contentType: String): VideoFormat? = entries.firstOrNull { it.contentType == contentType.trim().lowercase() }
    }
}
