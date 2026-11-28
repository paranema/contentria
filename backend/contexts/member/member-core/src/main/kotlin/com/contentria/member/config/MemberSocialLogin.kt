package com.contentria.member.config

import com.contentria.member.adapter.provided.web.social.SignedAuthorizationRequestRepository
import com.contentria.member.adapter.provided.web.social.SocialAuthorizationRequestResolver
import com.contentria.member.adapter.provided.web.social.SocialLoginFailureHandler
import com.contentria.member.adapter.provided.web.social.SocialLoginSuccessHandler
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository

/**
 * Spring Security OAuth2 로그인을 `member` 컨텍스트에 연결합니다.
 * 호스트 애플리케이션의 보안 필터 체인은 내부 어댑터를 직접 알 필요 없이 [applyTo]만 호출합니다.
 *
 * | 엔드포인트 | 설명 |
 * |---|---|
 * | `GET /oauth2/authorization/{provider}` | 공급자로 리다이렉트합니다 (`?intent=link` 지정 시 로그인 대신 계정 연동 수행). |
 * | `GET /login/oauth2/code/{provider}` | 공급자 인증 콜백을 처리합니다. |
 */
class MemberSocialLogin internal constructor(
    private val resolver: SocialAuthorizationRequestResolver,
    private val requests: SignedAuthorizationRequestRepository,
    private val success: SocialLoginSuccessHandler,
    private val failure: SocialLoginFailureHandler,
) {

    fun applyTo(http: HttpSecurity) {
        http.oauth2Login {
            // 커스텀 경로를 지정해 기본 생성 로그인 페이지를 비활성화하며, 미인증 요청에는 호스트 엔트리 포인트가 401을 응답합니다.
            it.loginPage(LOGIN_PAGE)
            it.authorizationEndpoint { endpoint ->
                endpoint.authorizationRequestResolver(resolver)
                endpoint.authorizationRequestRepository(requests)
            }
            it.authorizedClientRepository(DiscardingAuthorizedClientRepository)
            // ID 토큰의 클레임만 사용하므로 공급자의 userinfo 엔드포인트는 호출하지 않습니다.
            it.userInfoEndpoint { endpoint -> endpoint.oidcUserService(OidcUserService().apply { setRetrieveUserInfo { false } }) }
            it.successHandler(success)
            it.failureHandler(failure)
        }
    }

    /**
     * 로그인 이후에는 공급자의 액세스 토큰을 사용하지 않으며,
     * 기본 저장소가 프로세스 종료 전까지 로그인마다 토큰을 메모리에 쌓아 두지 않도록 버립니다.
     */
    private object DiscardingAuthorizedClientRepository : OAuth2AuthorizedClientRepository {
        override fun <T : OAuth2AuthorizedClient> loadAuthorizedClient(
            clientRegistrationId: String,
            principal: Authentication,
            request: HttpServletRequest,
        ): T? = null

        override fun saveAuthorizedClient(
            authorizedClient: OAuth2AuthorizedClient,
            principal: Authentication,
            request: HttpServletRequest,
            response: HttpServletResponse,
        ) = Unit

        override fun removeAuthorizedClient(
            clientRegistrationId: String,
            principal: Authentication,
            request: HttpServletRequest,
            response: HttpServletResponse,
        ) = Unit
    }

    private companion object {
        const val LOGIN_PAGE = "/auth/login"
    }
}
