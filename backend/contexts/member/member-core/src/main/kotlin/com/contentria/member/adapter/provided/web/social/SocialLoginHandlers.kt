package com.contentria.member.adapter.provided.web.social

import com.contentria.member.adapter.provided.web.SessionCookies
import com.contentria.member.application.provided.LinkSocialProviderUseCase
import com.contentria.member.application.provided.LoginWithSocialProviderUseCase
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.VerifiedSocialIdentity
import com.contentria.member.config.MemberProperties
import com.contentria.member.domain.account.AccountException
import com.contentria.member.domain.account.AuthProvider
import com.contentria.shared.exception.DomainException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpHeaders
import org.springframework.security.core.Authentication
import org.springframework.security.core.AuthenticationException
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.oidc.StandardClaimNames
import org.springframework.security.oauth2.core.oidc.user.OidcUser
import org.springframework.security.web.authentication.AuthenticationFailureHandler
import org.springframework.security.web.authentication.AuthenticationSuccessHandler
import org.springframework.stereotype.Component
import org.springframework.web.util.HtmlUtils
import org.springframework.web.util.UriComponentsBuilder

/**
 * 공급자 콜백에서 Spring Security가 ID 토큰 검증을 마친 뒤 호출되는 성공 핸들러입니다.
 * 토큰을 [VerifiedSocialIdentity]로 변환해 흐름 2(소셜 로그인) 또는 흐름 3(수동 연동)을 실행하고 프론트엔드로 리다이렉트합니다.
 * 실패 시 예외 메시지 대신 사전에 정의된 오류 코드만 쿼리 문자열로 전달합니다.
 */
@Component
class SocialLoginSuccessHandler(
    private val login: LoginWithSocialProviderUseCase,
    private val link: LinkSocialProviderUseCase,
    private val cookies: SessionCookies,
    private val mobileCodes: MobileSocialCodeCodec,
    private val redirects: SocialLoginRedirects,
) : AuthenticationSuccessHandler {

    override fun onAuthenticationSuccess(request: HttpServletRequest, response: HttpServletResponse, authentication: Authentication) {
        val authorizationRequest = SignedAuthorizationRequestRepository.completed(request)
        val intent = SocialLoginIntent.of(authorizationRequest)
        val mobileRedirectUri = SocialLoginIntent.mobileRedirectUriOf(authorizationRequest)

        val target = try {
            val identity = identityOf(authentication as OAuth2AuthenticationToken)
            when (intent) {
                SocialLoginIntent.LOGIN -> {
                    val session = login.login(identity)
                    if (mobileRedirectUri != null) {
                        redirects.mobileSucceeded(mobileRedirectUri, mobileCodes.issue(session))
                    } else {
                        cookies.write(response, session)
                        redirects.loginSucceeded()
                    }
                }
                SocialLoginIntent.LINK -> {
                    val accountId = SocialLoginIntent.linkingAccountOf(authorizationRequest)
                        ?: throw MemberUseCaseException.InvalidSession()
                    link.link(accountId, identity)
                    redirects.linked()
                }
            }
        } catch (e: DomainException) {
            if (mobileRedirectUri != null) {
                redirects.mobileFailed(mobileRedirectUri, errorCodeOf(e))
            } else {
                redirects.failed(intent, errorCodeOf(e))
            }
        } catch (e: DataIntegrityViolationException) {
            // 두 요청이 동시에 애플리케이션 검증을 통과해 DB 유일성 제약조건에 걸린 경우를 처리합니다.
            if (mobileRedirectUri != null) {
                redirects.mobileFailed(mobileRedirectUri, FAILED)
            } else {
                redirects.failed(intent, FAILED)
            }
        }
        if (mobileRedirectUri != null) {
            redirects.writeMobileBridgePage(request, response, target)
        } else {
            response.sendRedirect(target)
        }
    }

    /** `userinfo` 응답을 호출하지 않고 ID 토큰의 클레임만 사용합니다. [VerifiedSocialIdentity.fullName]은 DB에 저장하지 않습니다. */
    private fun identityOf(token: OAuth2AuthenticationToken): VerifiedSocialIdentity {
        val provider = AuthProvider.entries.single { !it.usesPassword && it.name.equals(token.authorizedClientRegistrationId, ignoreCase = true) }
        val idToken = (token.principal as OidcUser).idToken
        return VerifiedSocialIdentity(
            provider = provider,
            providerUserId = checkNotNull(idToken.subject) { "An ID token always carries sub" },
            email = idToken.email,
            emailVerified = idToken.getClaimAsBoolean(StandardClaimNames.EMAIL_VERIFIED) == true,
            pictureUrl = idToken.picture,
            fullName = idToken.fullName?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    private fun errorCodeOf(e: DomainException): String = when (e) {
        is MemberUseCaseException.SocialEmailMissing -> "SOCIAL_EMAIL_MISSING"
        is AccountException.EmailNotVerifiedByProvider -> "SOCIAL_EMAIL_NOT_VERIFIED"
        is AccountException.NotAuthenticatable -> "ACCOUNT_NOT_ACTIVE"
        is AccountException.ProviderAlreadyLinked -> "PROVIDER_ALREADY_LINKED"
        is MemberUseCaseException.SocialIdentityLinkedElsewhere -> "SOCIAL_IDENTITY_TAKEN"
        is MemberUseCaseException.InvalidSession -> "SIGN_IN_REQUIRED"
        else -> FAILED
    }

    private companion object {
        const val FAILED = "SOCIAL_LOGIN_FAILED"
    }
}

/**
 * 사용자가 공급자 화면에서 동의하지 않았거나, `state`가 일치하지 않거나, ID 토큰 검증에 실패해
 * Spring Security가 인증 교환을 완료하지 못했을 때 호출되는 실패 핸들러입니다.
 */
@Component
class SocialLoginFailureHandler(private val redirects: SocialLoginRedirects) : AuthenticationFailureHandler {

    override fun onAuthenticationFailure(request: HttpServletRequest, response: HttpServletResponse, exception: AuthenticationException) {
        val authorizationRequest = SignedAuthorizationRequestRepository.completed(request)
        val intent = SocialLoginIntent.of(authorizationRequest)
        val mobileRedirectUri = SocialLoginIntent.mobileRedirectUriOf(authorizationRequest)
        val target = if (mobileRedirectUri != null) {
            redirects.mobileFailed(mobileRedirectUri, "SOCIAL_LOGIN_FAILED")
        } else {
            redirects.failed(intent, "SOCIAL_LOGIN_FAILED")
        }
        if (mobileRedirectUri != null) {
            redirects.writeMobileBridgePage(request, response, target)
        } else {
            response.sendRedirect(target)
        }
    }
}

/** 모든 이동 대상 URL은 설정값으로 고정하며, 요청에서 온 값은 사용하지 않고 정해진 코드만 쿼리에 추가합니다. */
@Component
class SocialLoginRedirects(private val properties: MemberProperties) {

    fun loginSucceeded(): String = properties.social.loginSuccessUrl

    fun mobileSucceeded(redirectUri: String, code: String): String = withQuery(redirectUri, "code", code)

    fun mobileFailed(redirectUri: String, code: String): String = withQuery(redirectUri, "error", code)

    /**
     * Android Chrome Custom Tabs는 커스텀 스킴(`exp://`, `contentria://`)에 대해
     * Android Intent URI(`intent://...#Intent;scheme=...;package=...;end`) 형식이어야 앱으로 안정적으로 복귀합니다.
     * 자동 이동 스크립트와 수동 복귀 버튼을 함께 담은 HTML 브리지 페이지를 반환합니다.
     */
    fun writeMobileBridgePage(request: HttpServletRequest, response: HttpServletResponse, targetUrl: String) {
        val launchUrl = mobileLaunchUrl(request, targetUrl)
        val htmlUrl = HtmlUtils.htmlEscape(launchUrl)
        val jsUrl = launchUrl
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("<", "\\u003c")
            .replace(">", "\\u003e")

        response.status = HttpServletResponse.SC_OK
        response.contentType = "text/html; charset=UTF-8"
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store")
        response.writer.write(
            """
            <!doctype html>
            <html lang="ko">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1" />
              <title>Contentria 로그인</title>
              <style>
                body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, sans-serif; background: #f9fafb; color: #111827; display: flex; min-height: 100vh; align-items: center; justify-content: center; padding: 24px; box-sizing: border-box; }
                .card { width: 100%; max-width: 360px; background: #fff; border: 1px solid #e5e7eb; border-radius: 16px; padding: 28px 24px; text-align: center; box-shadow: 0 4px 16px rgba(17, 24, 39, 0.06); }
                h1 { margin: 0 0 8px; font-size: 18px; font-weight: 800; }
                p { margin: 0 0 20px; font-size: 14px; line-height: 1.5; color: #6b7280; }
                a { display: block; background: #4f46e5; color: #fff; text-decoration: none; font-weight: 700; font-size: 15px; padding: 13px 16px; border-radius: 10px; }
              </style>
            </head>
            <body>
              <div class="card">
                <h1>Contentria 앱으로 이동 중</h1>
                <p>자동으로 앱으로 돌아가지 않으면 아래 버튼을 눌러주세요.</p>
                <a id="return-link" href="$htmlUrl">Contentria 앱으로 돌아가기</a>
              </div>
              <script>window.location.replace("$jsUrl");</script>
            </body>
            </html>
            """.trimIndent(),
        )
    }

    private fun mobileLaunchUrl(request: HttpServletRequest, targetUrl: String): String {
        val userAgent = request.getHeader(HttpHeaders.USER_AGENT).orEmpty()
        if (!userAgent.contains("Android", ignoreCase = true)) {
            return targetUrl
        }
        return when {
            targetUrl.startsWith("exp://") ->
                "intent://${targetUrl.removePrefix("exp://")}#Intent;scheme=exp;package=host.exp.exponent;end"
            targetUrl.startsWith("contentria://") ->
                "intent://${targetUrl.removePrefix("contentria://")}#Intent;scheme=contentria;package=com.contentria.app;end"
            else -> targetUrl
        }
    }

    fun linked(): String = withQuery(properties.social.linkResultUrl, "linked", "true")

    fun failed(intent: SocialLoginIntent, code: String): String = when (intent) {
        SocialLoginIntent.LOGIN -> withQuery(properties.social.loginFailureUrl, "error", code)
        SocialLoginIntent.LINK -> withQuery(properties.social.linkResultUrl, "error", code)
    }

    private fun withQuery(url: String, name: String, value: String): String =
        UriComponentsBuilder.fromUriString(url).queryParam(name, value).build().toUriString()
}
