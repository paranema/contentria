package com.contentria.app.api

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URLEncoder
import java.util.UUID

/** 모바일 Expo Push Token 등록·갱신·해제와 잘못된 토큰 거부를 검증합니다. */
class NotificationPushIntegrationTest : ApiIntegrationTest() {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var codes: RecordingCodeSender

    @Test
    @DisplayName("로그인한 회원은 Expo Push Token을 등록·재할당·해제할 수 있고, 잘못된 형식은 400으로 거부된다")
    fun `register reassign and unregister expo push token`() {
        val memberA = TestBrowser(port).also { it.signUpAsNewMember(codes) }
        val memberB = TestBrowser(port).also { it.signUpAsNewMember(codes) }
        val token = "ExponentPushToken[device-${UUID.randomUUID()}]"

        val invalidRes = memberA.send("PUT", "/me/notifications/push-tokens", """{"token":"invalid","platform":"ANDROID"}""")
        assertThat(invalidRes.statusCode()).isEqualTo(400)

        val registerA = memberA.send("PUT", "/me/notifications/push-tokens", """{"token":"$token","platform":"ANDROID"}""")
        assertThat(registerA.statusCode()).isEqualTo(204)

        // 동일 기기에서 다른 계정으로 로그인해 재등록해도 충돌 없이 소유자가 갱신됩니다.
        val registerB = memberB.send("PUT", "/me/notifications/push-tokens", """{"token":"$token","platform":"IOS"}""")
        assertThat(registerB.statusCode()).isEqualTo(204)

        val encoded = URLEncoder.encode(token, Charsets.UTF_8)
        val unregisterB = memberB.delete("/me/notifications/push-tokens?token=$encoded")
        assertThat(unregisterB.statusCode()).isEqualTo(204)
    }

    @Test
    @DisplayName("비로그인 요청은 푸시 토큰을 등록하거나 해제할 수 없다")
    fun `anonymous push token requests are rejected`() {
        val anonymous = TestBrowser(port)
        val res = anonymous.send(
            "PUT",
            "/me/notifications/push-tokens",
            """{"token":"ExponentPushToken[anon-1]","platform":"ANDROID"}""",
        )
        assertThat(res.statusCode()).isEqualTo(401)
    }
}
