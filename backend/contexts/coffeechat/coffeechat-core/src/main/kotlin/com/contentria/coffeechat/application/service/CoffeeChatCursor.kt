package com.contentria.coffeechat.application.service

import com.contentria.coffeechat.application.provided.CoffeeChatUseCaseException
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Base64
import java.util.UUID

/** 최신순 커서(Keyset) 페이징에 사용하는 `(시각, 식별자)` 복합 커서입니다. */
internal data class CoffeeChatCursor(val at: Instant, val id: UUID) {

    fun encode(): String {
        val raw = "${at.epochSecond}.${at.nano}|$id"
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.toByteArray(StandardCharsets.UTF_8))
    }

    companion object {
        private val MAX_INSTANT = Instant.parse("9999-12-31T23:59:59.999999Z")
        private val MAX_UUID = UUID(-1L, -1L)

        fun decodeOrInitial(encoded: String?): CoffeeChatCursor {
            if (encoded.isNullOrBlank()) return CoffeeChatCursor(MAX_INSTANT, MAX_UUID)
            return try {
                val decoded = String(Base64.getUrlDecoder().decode(encoded.trim()), StandardCharsets.UTF_8)
                val parts = decoded.split('|')
                if (parts.size != 2) throw CoffeeChatUseCaseException.InvalidCursor()
                val timeParts = parts[0].split('.')
                if (timeParts.size != 2) throw CoffeeChatUseCaseException.InvalidCursor()
                val instant = Instant.ofEpochSecond(timeParts[0].toLong(), timeParts[1].toLong())
                val id = UUID.fromString(parts[1])
                CoffeeChatCursor(instant, id)
            } catch (ex: CoffeeChatUseCaseException) {
                throw ex
            } catch (_: Exception) {
                throw CoffeeChatUseCaseException.InvalidCursor()
            }
        }
    }
}
