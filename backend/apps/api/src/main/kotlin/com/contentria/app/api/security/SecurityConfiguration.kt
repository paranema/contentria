package com.contentria.app.api.security

import com.contentria.member.api.AuthenticateAccessTokenQuery
import com.contentria.member.api.GetAdminMembersQuery
import com.contentria.member.config.MemberSocialLogin
import jakarta.servlet.DispatcherType
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.HttpStatusAccessDeniedHandler
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import java.util.UUID

/**
 * 요청 인증 및 인가 필터 체인을 구성합니다.
 * 매 요청이 액세스 토큰을 전달하는 무상태 구조이며, 브라우저가 자동 전송하는 쿠키에는 SameSite=Lax가 적용되므로 CSRF 보호는 비활성화합니다.
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        accessTokens: AuthenticateAccessTokenQuery,
        memberAdmin: GetAdminMembersQuery,
        socialLogin: MemberSocialLogin,
    ): SecurityFilterChain =
        http
            .csrf { it.disable() }
            .httpBasic { it.disable() }
            .formLogin { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                // SSE(SseEmitter) 비동기 완료·오류 재디스패치 시 불필요한 401/403을 방지합니다.
                it.dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                // 처리 실패 요청이 /error로 포워딩될 때 액세스 토큰 필터는 재실행되지 않으므로,
                // 404·500 응답이 401로 바뀌어 세션 만료로 오인되지 않도록 /error를 열어 둡니다.
                it.requestMatchers("/error").permitAll()
                // 내부 관리 포트(8081)의 Kubernetes 헬스 프로브 및 Prometheus 메트릭 수집 경로입니다.
                it.requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**", "/actuator/prometheus").permitAll()
                it.requestMatchers("/auth/**").permitAll()
                // 블로그와 카테고리 조회는 공개하며 변경만 인증을 요구합니다.
                it.requestMatchers(HttpMethod.GET, "/blogs/**").permitAll()
                // 홈 화면의 전체 블로그 최신 글 목록입니다.
                it.requestMatchers(HttpMethod.GET, "/posts").permitAll()
                // 알림함 등의 화면에서 사용하는 발행 글 제목 일괄 조회입니다.
                it.requestMatchers(HttpMethod.GET, "/posts/titles").permitAll()
                // 목록 카드에 표시할 발행 글의 영상 포스터·본문 이미지 미리보기 일괄 조회입니다.
                it.requestMatchers(HttpMethod.GET, "/posts/media-previews").permitAll()
                // 누구나 조회할 수 있는 좋아요·댓글·구독자 수입니다.
                it.requestMatchers(HttpMethod.GET, "/interactions/counts").permitAll()
                // 발행된 글의 댓글 목록입니다.
                it.requestMatchers(HttpMethod.GET, "/posts/*/comments").permitAll()
                // 로그인 여부와 무관한 블로그·게시글 방문 기록입니다.
                it.requestMatchers(HttpMethod.POST, "/analytics/visits").permitAll()
                // 발행된 글의 첨부 영상 정보입니다.
                it.requestMatchers(HttpMethod.GET, "/posts/*/video").permitAll()
                // 게시글·댓글 작성자 표시를 위한 회원 공개 프로필입니다.
                it.requestMatchers(HttpMethod.GET, "/members/profiles").permitAll()
                // GitHub Trending 등 공개 IT 큐레이션 조회입니다.
                it.requestMatchers(HttpMethod.GET, "/curation/**").permitAll()
                // 플랫폼 운영자 콘솔 전용 API는 기발급 토큰의 정적 클레임 대신 현재 활성 계정과 ADMIN 보유 여부를 실시간으로 확인합니다.
                it.requestMatchers("/admin/**").access { authentication, _ ->
                    val accountId = authentication.get()
                        .takeIf { auth -> auth.isAuthenticated }
                        ?.principal as? UUID
                    AuthorizationDecision(accountId != null && memberAdmin.isActiveAdmin(accountId))
                }
                it.anyRequest().authenticated()
            }
            .exceptionHandling {
                it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                it.accessDeniedHandler(HttpStatusAccessDeniedHandler(HttpStatus.FORBIDDEN))
            }
            .addFilterBefore(AccessTokenAuthenticationFilter(accessTokens), UsernamePasswordAuthenticationFilter::class.java)
            // /oauth2/authorization/{provider} 및 /login/oauth2/code/{provider}는 전용 필터에서 처리합니다.
            .also(socialLogin::applyTo)
            .build()
}
