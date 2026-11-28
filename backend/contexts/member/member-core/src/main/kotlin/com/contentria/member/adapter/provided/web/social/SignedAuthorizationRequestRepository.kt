package com.contentria.member.adapter.provided.web.social

import com.contentria.member.config.MemberProperties
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames
import org.springframework.stereotype.Component
import tools.jackson.module.kotlin.jacksonObjectMapper
import tools.jackson.module.kotlin.readValue
import java.security.MessageDigest
import java.time.Clock
import java.time.Duration
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * 서버가 HTTP 세션을 유지하지 않으므로 진행 중인 인가 요청(`state`, `nonce`, PKCE 검증자, 요청 의도)을 쿠키에 보관합니다.
 *
 * 쿠키는 액세스 토큰 비밀키에서 파생한 키로 서명합니다. 서명이 없으면 공격자가 연동 대상 계정을 변조해
 * 타인의 계정에 자신의 소셜 신원을 연결할 수 있습니다. 쿠키 내용은 이미 브라우저에 노출되는 값이므로 별도로 암호화하지 않습니다.
 *
 * 쿠키에서 제거한 인가 요청은 콜백 요청 속성에 남겨 두어 성공 핸들러가 [completed]로 요청 의도를 읽을 수 있게 합니다.
 */
@Component
class SignedAuthorizationRequestRepository(
    private val properties: MemberProperties,
    private val clock: Clock,
) : AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private val key = SecretKeySpec(
        hmac(SecretKeySpec(Base64.getDecoder().decode(properties.accessToken.secret), HMAC), KEY_PURPOSE.toByteArray()),
        HMAC,
    )

    private val json = jacksonObjectMapper()

    override fun loadAuthorizationRequest(request: HttpServletRequest): OAuth2AuthorizationRequest? {
        val state = request.getParameter(OAuth2ParameterNames.STATE) ?: return null
        return read(request)?.takeIf { it.state == state }
    }

    override fun saveAuthorizationRequest(
        authorizationRequest: OAuth2AuthorizationRequest,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(sign(authorizationRequest), MAX_AGE))
    }

    override fun removeAuthorizationRequest(request: HttpServletRequest, response: HttpServletResponse): OAuth2AuthorizationRequest? {
        expire(response)
        val loaded = loadAuthorizationRequest(request) ?: return null
        request.setAttribute(COMPLETED_ATTRIBUTE, loaded)
        return loaded
    }

    private fun sign(request: OAuth2AuthorizationRequest): String {
        val stored = Stored(
            authorizationUri = request.authorizationUri,
            clientId = request.clientId,
            redirectUri = request.redirectUri,
            scopes = request.scopes,
            state = checkNotNull(request.state) { "The default resolver always sets a state" },
            additionalParameters = request.additionalParameters.mapValues { it.value.toString() },
            attributes = request.attributes.mapValues { it.value.toString() },
            authorizationRequestUri = request.authorizationRequestUri,
            issuedAt = clock.instant().epochSecond,
        )
        val payload = BASE64.encodeToString(json.writeValueAsBytes(stored))
        return "$payload.${BASE64.encodeToString(hmac(key, payload.toByteArray()))}"
    }

    private fun read(request: HttpServletRequest): OAuth2AuthorizationRequest? {
        val value = request.cookies?.firstOrNull { it.name == COOKIE }?.value ?: return null
        val payload = value.substringBefore('.', missingDelimiterValue = "")
        val signature = runCatching { Base64.getUrlDecoder().decode(value.substringAfter('.')) }.getOrNull() ?: return null
        if (!MessageDigest.isEqual(hmac(key, payload.toByteArray()), signature)) return null

        val stored = runCatching { json.readValue<Stored>(Base64.getUrlDecoder().decode(payload)) }.getOrNull() ?: return null
        if (clock.instant().epochSecond - stored.issuedAt > MAX_AGE.seconds) return null

        return OAuth2AuthorizationRequest.authorizationCode()
            .authorizationUri(stored.authorizationUri)
            .clientId(stored.clientId)
            .redirectUri(stored.redirectUri)
            .scopes(stored.scopes)
            .state(stored.state)
            .additionalParameters(stored.additionalParameters)
            .attributes(stored.attributes)
            .authorizationRequestUri(stored.authorizationRequestUri)
            .build()
    }

    private fun expire(response: HttpServletResponse) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
    }

    private fun cookie(value: String, maxAge: Duration): String =
        ResponseCookie.from(COOKIE, value)
            .httpOnly(true)
            .secure(properties.cookie.secure)
            // 공급자가 최상위 GET 탐색으로 브라우저를 돌려보내므로 SameSite=Lax로도 쿠키가 전송됩니다.
            .sameSite("Lax")
            .path("/")
            .maxAge(maxAge)
            .build()
            .toString()

    /** OIDC와 PKCE를 사용하는 인가 코드 흐름 요청의 필수 문자열 필드만 직렬화합니다. */
    private data class Stored(
        val authorizationUri: String,
        val clientId: String,
        val redirectUri: String?,
        val scopes: Set<String>,
        val state: String,
        val additionalParameters: Map<String, String>,
        val attributes: Map<String, String>,
        val authorizationRequestUri: String,
        val issuedAt: Long,
    )

    companion object {
        private const val COOKIE = "oauth2AuthRequest"
        private const val COMPLETED_ATTRIBUTE = "com.contentria.member.oauth2.completed-authorization-request"
        private const val HMAC = "HmacSHA256"

        /** 동일한 비밀키를 공유하더라도 액세스 토큰 서명 키와 용도를 분리하기 위한 상수입니다. */
        private const val KEY_PURPOSE = "contentria.member.oauth2-authorization-request"

        private val MAX_AGE: Duration = Duration.ofMinutes(10)
        private val BASE64 = Base64.getUrlEncoder().withoutPadding()

        /** 저장소가 제거를 마친 현재 콜백의 완료된 인가 요청을 반환합니다. */
        fun completed(request: HttpServletRequest): OAuth2AuthorizationRequest? =
            request.getAttribute(COMPLETED_ATTRIBUTE) as? OAuth2AuthorizationRequest

        private fun hmac(key: SecretKeySpec, data: ByteArray): ByteArray =
            Mac.getInstance(HMAC).apply { init(key) }.doFinal(data)
    }
}
