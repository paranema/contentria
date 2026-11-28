package com.contentria.media.domain.image

/**
 * 게시글에 첨부할 수 있는 이미지 형식과 각 파일의 매직 바이트 시그니처입니다 (`docs/contexts/media/01-rules.md`, 처음 정하는 값).
 * 실제 파일 형식은 브라우저가 선언한 Content-Type이 아니라 파일 첫 바이트의 시그니처로 판별합니다.
 */
enum class ImageFormat(val contentType: String, val extension: String) {

    /** 매직 바이트 시그니처는 `FF D8 FF`입니다. */
    JPEG("image/jpeg", "jpg") {
        override fun matches(header: ByteArray) = header.startsWith(0xFF, 0xD8, 0xFF)
    },

    /** 매직 바이트 시그니처는 `89 50 4E 47 0D 0A 1A 0A`입니다. */
    PNG("image/png", "png") {
        override fun matches(header: ByteArray) = header.startsWith(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    },

    /** `"RIFF"` 시그니처와 4바이트 크기 필드 뒤에 `"WEBP"` 마커가 이어집니다. */
    WEBP("image/webp", "webp") {
        override fun matches(header: ByteArray) =
            header.startsWith(0x52, 0x49, 0x46, 0x46) && header.size >= 12 && header.copyOfRange(8, 12).startsWith(0x57, 0x45, 0x42, 0x50)
    },

    /** `"GIF87a"` 또는 `"GIF89a"` 시그니처로 시작합니다. */
    GIF("image/gif", "gif") {
        override fun matches(header: ByteArray) =
            header.startsWith(0x47, 0x49, 0x46, 0x38, 0x37, 0x61) || header.startsWith(0x47, 0x49, 0x46, 0x38, 0x39, 0x61)
    },
    ;

    /** 파일의 시작 바이트 배열 [header](최소 [HEADER_BYTES] 길이 권장)가 현재 이미지 형식의 시그니처와 일치하는지 판별합니다. */
    abstract fun matches(header: ByteArray): Boolean

    companion object {

        /** 지원하는 모든 이미지 형식을 구분하는 데 필요한 최소 헤더 바이트 수입니다. */
        const val HEADER_BYTES = 12

        /** 선언된 [contentType]에 해당하는 형식을 반환하며, 허용하지 않는 형식이면 `null`을 반환합니다. */
        fun of(contentType: String): ImageFormat? = entries.firstOrNull { it.contentType == contentType.trim().lowercase() }

        private fun ByteArray.startsWith(vararg prefix: Int): Boolean =
            size >= prefix.size && prefix.indices.all { this[it] == prefix[it].toByte() }
    }
}
