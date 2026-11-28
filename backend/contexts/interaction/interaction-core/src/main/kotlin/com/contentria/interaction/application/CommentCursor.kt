package com.contentria.interaction.application

import java.time.Instant
import java.util.Base64
import java.util.UUID

/** 댓글 페이지의 끝 위치를 나타내는 커서로, 마지막 최상위 댓글의 작성 시각과 ID를 담으며 클라이언트에는 불투명한 문자열로 전달됩니다. */
internal data class CommentCursor(val at: Instant, val id: UUID) {

    fun encode(): String = BASE64.encodeToString("${at.epochSecond}.${at.nano}.$id".toByteArray())

    companion object {

        private val BASE64 = Base64.getUrlEncoder().withoutPadding()

        /** 첫 페이지 조회를 위해 모든 댓글보다 앞서는 시작 커서입니다. */
        val START = CommentCursor(Instant.EPOCH, UUID(0L, 0L))

        fun decode(raw: String?): CommentCursor {
            if (raw.isNullOrBlank()) return START
            return runCatching {
                val (seconds, nanos, id) = String(Base64.getUrlDecoder().decode(raw)).split('.')
                CommentCursor(Instant.ofEpochSecond(seconds.toLong(), nanos.toLong()), UUID.fromString(id))
            }.getOrElse { throw InteractionException.InvalidCursor() }
        }
    }
}
