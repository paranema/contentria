package com.contentria.member.config

import com.contentria.member.adapter.provided.web.social.SignedAuthorizationRequestRepository
import com.contentria.member.adapter.provided.web.social.SocialAuthorizationRequestResolver
import com.contentria.member.adapter.provided.web.social.SocialLoginFailureHandler
import com.contentria.member.adapter.provided.web.social.SocialLoginSuccessHandler
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration

/**
 * `member` 컨텍스트의 HTTP 엔드포인트와 소셜 로그인 콜백을 등록합니다.
 * 이를 로드하는 `apps/api`는 지원하는 모든 소셜 공급자에 대해 OAuth2 클라이언트 등록 정보를 설정해야 합니다.
 */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.member.adapter.provided.web")
class MemberWebConfiguration {

    @Bean
    fun memberSocialLogin(
        resolver: SocialAuthorizationRequestResolver,
        requests: SignedAuthorizationRequestRepository,
        success: SocialLoginSuccessHandler,
        failure: SocialLoginFailureHandler,
    ) = MemberSocialLogin(resolver, requests, success, failure)
}
