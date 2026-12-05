package com.contentria.member.adapter.provided.web.social

import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.config.MemberProperties
import org.springframework.stereotype.Component
import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 모바일 소셜 로그인 콜백 딥링크에 액세스·리프레시 토큰 원문을 직접 노출하지 않기 위한 단기 암호화 교환 코드 코덱입니다.
 *
 * 액세스 토큰 비밀키에서 파생한 256비트 키로 세션을 AES-GCM 암호화하고 60초 만료 시각과 고유 ID(`jti`)를 담아 발급합니다.
 * 모바일 앱이 `POST /auth/mobile/social/exchange`로 코드를 제출하면 복호화·만료·재사용 여부를 검증한 뒤 세션을 반환합니다.
 */
@Component
class MobileSocialCodeCodec(
    properties: MemberProperties,
    private val clock: Clock,
) {

    private val key: SecretKeySpec = run {
        val mac = Mac.getInstance("HmacSHA256").apply {
            init(SecretKeySpec(Base64.getDecoder().decode(properties.accessToken.secret), "HmacSHA256"))
        }
        SecretKeySpec(mac.doFinal(KEY_PURPOSE.toByteArray()), "AES")
    }

    private val json = jacksonObjectMapper()
    private val random = SecureRandom()
    private val consumedJtis = ConcurrentHashMap<String, Long>()

    fun issue(session: IssuedSession): String {
        val now = clock.instant().epochSecond
        val payload = Payload(
            jti = UUID.randomUUID().toString(),
            exp = now + TTL.seconds,
            accountId = session.accountId.toString(),
            accessToken = session.accessToken,
            accessTokenExpiresAt = session.accessTokenExpiresAt.toString(),
            refreshToken = session.refreshToken,
            refreshTokenExpiresAt = session.refreshTokenExpiresAt.toString(),
        )
        val plaintext = json.writeValueAsBytes(payload)
        val iv = ByteArray(IV_LENGTH).also(random::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        }
        val ciphertext = cipher.doFinal(plaintext)
        return BASE64.encodeToString(iv + ciphertext)
    }

    fun consume(code: String): IssuedSession {
        val now = clock.instant().epochSecond
        pruneExpired(now)

        val raw = runCatching { Base64.getUrlDecoder().decode(code) }.getOrNull()
            ?.takeIf { it.size > IV_LENGTH }
            ?: throw MemberUseCaseException.InvalidSession()

        val iv = raw.copyOfRange(0, IV_LENGTH)
        val ciphertext = raw.copyOfRange(IV_LENGTH, raw.size)
        val plaintext = runCatching {
            Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            }.doFinal(ciphertext)
        }.getOrNull() ?: throw MemberUseCaseException.InvalidSession()

        val payload = runCatching { json.readValue<Payload>(plaintext) }.getOrNull()
            ?: throw MemberUseCaseException.InvalidSession()

        if (now > payload.exp) {
            throw MemberUseCaseException.InvalidSession()
        }
        if (consumedJtis.putIfAbsent(payload.jti, payload.exp) != null) {
            throw MemberUseCaseException.InvalidSession()
        }

        return IssuedSession(
            accountId = UUID.fromString(payload.accountId),
            accessToken = payload.accessToken,
            accessTokenExpiresAt = Instant.parse(payload.accessTokenExpiresAt),
            refreshToken = payload.refreshToken,
            refreshTokenExpiresAt = Instant.parse(payload.refreshTokenExpiresAt),
        )
    }

    private fun pruneExpired(now: Long) {
        consumedJtis.entries.removeIf { it.value < now }
    }

    private data class Payload(
        val jti: String,
        val exp: Long,
        val accountId: String,
        val accessToken: String,
        val accessTokenExpiresAt: String,
        val refreshToken: String,
        val refreshTokenExpiresAt: String,
    )

    companion object {
        private const val KEY_PURPOSE = "contentria.member.mobile-social-code"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12
        private const val TAG_BITS = 128
        private val TTL: Duration = Duration.ofSeconds(60)
        private val BASE64 = Base64.getUrlEncoder().withoutPadding()
    }
}
