package com.contentria.notification.domain.push

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

class PushTokenTest {

    @Test
    @DisplayName("유효한 Expo Push Token 형식을 검증하고 기기 소유자를 교체할 수 있다")
    fun `validates expo token format and reassigns owner`() {
        val firstAccount = UUID.randomUUID()
        val secondAccount = UUID.randomUUID()
        val createdAt = Instant.parse("2026-12-05T10:00:00Z")
        val updatedAt = Instant.parse("2026-12-05T11:00:00Z")

        val token = PushToken.register(firstAccount, "ExponentPushToken[abc123_XYZ-9]", PushPlatform.ANDROID, createdAt)
        assertThat(token.accountId).isEqualTo(firstAccount)
        assertThat(token.platform).isEqualTo(PushPlatform.ANDROID)

        token.reassign(secondAccount, PushPlatform.IOS, updatedAt)
        assertThat(token.accountId).isEqualTo(secondAccount)
        assertThat(token.platform).isEqualTo(PushPlatform.IOS)
        assertThat(token.updatedAt).isEqualTo(updatedAt)

        assertThat(PushToken.isValidExpoToken("ExpoPushToken[token-123]")).isTrue()
        assertThat(PushToken.isValidExpoToken("not-a-valid-token")).isFalse()
        assertThatThrownBy {
            PushToken.register(firstAccount, "invalid-token", PushPlatform.ANDROID, createdAt)
        }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
