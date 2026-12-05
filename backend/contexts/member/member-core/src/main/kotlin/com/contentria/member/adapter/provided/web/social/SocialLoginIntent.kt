package com.contentria.member.adapter.provided.web.social

import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest
import java.util.UUID

/**
 * 브라우저가 소셜 공급자로 이동한 목적을 나타냅니다.
 * 로그인과 수동 연동이 동일한 콜백 경로로 돌아오므로 서명된 인가 요청 내부에 의도를 담아 전달합니다 (`docs/contexts/member/01-rules.md`, 흐름 3).
 */
enum class SocialLoginIntent {
    LOGIN,
    LINK;

    companion object {
        const val PARAMETER = "intent"
        const val MOBILE_REDIRECT_PARAMETER = "redirect_uri"
        internal const val ATTRIBUTE = "contentria.intent"
        internal const val LINKING_ACCOUNT_ATTRIBUTE = "contentria.linking-account"
        internal const val MOBILE_REDIRECT_ATTRIBUTE = "contentria.mobile-redirect-uri"

        fun of(request: OAuth2AuthorizationRequest?): SocialLoginIntent =
            request?.getAttribute<String>(ATTRIBUTE)?.let(::valueOf) ?: LOGIN

        /** 연동 시작 시점에 로그인되어 있던 계정 ID를 반환하며, 비로그인 상태였다면 `null`을 반환합니다. */
        fun linkingAccountOf(request: OAuth2AuthorizationRequest?): UUID? =
            request?.getAttribute<String>(LINKING_ACCOUNT_ATTRIBUTE)?.let(UUID::fromString)

        /** 모바일 앱 소셜 로그인 시작 시 허용된 딥링크 콜백 주소를 반환하며, 웹 요청이면 `null`입니다. */
        fun mobileRedirectUriOf(request: OAuth2AuthorizationRequest?): String? =
            request?.getAttribute<String>(MOBILE_REDIRECT_ATTRIBUTE)
    }
}
