package com.contentria.member.adapter.provided.web.social

import com.contentria.member.api.AuthenticateAccessTokenQuery
import com.contentria.member.api.SessionCookieNames
import com.contentria.member.config.MemberProperties
import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest
import org.springframework.stereotype.Component

/**
 * Spring Security 기본 인가 요청(`state`, OIDC `nonce`)에 PKCE와 요청 의도를 추가해 소셜 공급자 리다이렉트 요청을 구성합니다.
 *
 * `/oauth2/authorization/{provider}`는 로그인을 수행하고, `?intent=link`는 현재 로그인된 계정에 공급자를 연동합니다.
 * 모바일 앱이 `?redirect_uri=contentria://...`처럼 허용된 접두사로 요청하면 서명된 인가 요청 속성에 기록해 콜백에서 딥링크로 돌려보냅니다.
 * 이 필터는 호스트 애플리케이션의 인증 필터보다 먼저 실행되므로 액세스 토큰 쿠키에서 연동 대상 계정을 직접 읽습니다.
 * 비로그인 상태에서 시작된 연동 요청도 일단 공급자로 보낸 뒤 콜백에서 거부하여 브라우저가 항상 프론트엔드 화면으로 돌아오게 합니다.
 */
@Component
class SocialAuthorizationRequestResolver(
    clients: ClientRegistrationRepository,
    private val accessTokens: AuthenticateAccessTokenQuery,
    private val properties: MemberProperties,
) : OAuth2AuthorizationRequestResolver {

    private val delegate = DefaultOAuth2AuthorizationRequestResolver(clients, AUTHORIZATION_BASE_URI).apply {
        setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce())
    }

    override fun resolve(request: HttpServletRequest): OAuth2AuthorizationRequest? =
        delegate.resolve(request)?.let { withIntent(it, request) }

    override fun resolve(request: HttpServletRequest, clientRegistrationId: String): OAuth2AuthorizationRequest? =
        delegate.resolve(request, clientRegistrationId)?.let { withIntent(it, request) }

    private fun withIntent(authorizationRequest: OAuth2AuthorizationRequest, request: HttpServletRequest): OAuth2AuthorizationRequest {
        val intent = if (request.getParameter(SocialLoginIntent.PARAMETER) == "link") SocialLoginIntent.LINK else SocialLoginIntent.LOGIN
        val linkingAccount = if (intent == SocialLoginIntent.LINK) signedInAccount(request) else null
        val mobileRedirectUri = if (intent == SocialLoginIntent.LOGIN) allowedMobileRedirectUri(request) else null

        return OAuth2AuthorizationRequest.from(authorizationRequest)
            .attributes { attributes ->
                attributes[SocialLoginIntent.ATTRIBUTE] = intent.name
                if (linkingAccount != null) attributes[SocialLoginIntent.LINKING_ACCOUNT_ATTRIBUTE] = linkingAccount
                if (mobileRedirectUri != null) attributes[SocialLoginIntent.MOBILE_REDIRECT_ATTRIBUTE] = mobileRedirectUri
            }
            .build()
    }

    private fun allowedMobileRedirectUri(request: HttpServletRequest): String? {
        val candidate = request.getParameter(SocialLoginIntent.MOBILE_REDIRECT_PARAMETER)?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        if (candidate.contains('\r') || candidate.contains('\n')) return null
        return candidate.takeIf { uri ->
            properties.social.allowedMobileRedirectPrefixes.any { prefix -> prefix.isNotEmpty() && uri.startsWith(prefix) }
        }
    }

    private fun signedInAccount(request: HttpServletRequest): String? =
        request.cookies?.firstOrNull { it.name == SessionCookieNames.ACCESS_TOKEN }?.value
            ?.let(accessTokens::authenticate)
            ?.accountId
            ?.toString()

    companion object {
        const val AUTHORIZATION_BASE_URI = "/oauth2/authorization"
    }
}
