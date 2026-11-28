package com.contentria.member.adapter.provided.web

import com.contentria.member.application.provided.GetMyCredentialsQuery
import com.contentria.member.application.provided.UnlinkSocialProviderUseCase
import com.contentria.member.domain.account.AuthProvider
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * 설정 화면에서 계정의 로그인 수단을 조회하고 소셜 연동을 해제하는 컨트롤러입니다.
 * 소셜 계정 연동 시작은 이곳이 아니라 브라우저에서 `/oauth2/authorization/{provider}?intent=link`로 이동하여 수행합니다.
 */
@RestController
@RequestMapping("/me/credentials")
class MyCredentialsController(
    private val credentials: GetMyCredentialsQuery,
    private val unlinkProvider: UnlinkSocialProviderUseCase,
    private val cookies: SessionCookies,
) {

    @GetMapping
    fun get(@AuthenticationPrincipal accountId: UUID): MyCredentialsResponse =
        MyCredentialsResponse(credentials.get(accountId).map { it.name }.sorted())

    /**
     * 소셜 공급자만 연동 해제할 수 있으며 비밀번호 제거 경로는 제공하지 않습니다.
     * 연동 해제 시 다른 세션이 모두 종료되므로 새 세션을 응답합니다.
     */
    @DeleteMapping("/{provider}")
    fun unlink(@AuthenticationPrincipal accountId: UUID, @PathVariable provider: String): ResponseEntity<SessionResponse> {
        val social = AuthProvider.entries.firstOrNull { !it.usesPassword && it.name.equals(provider, ignoreCase = true) }
            ?: return ResponseEntity.notFound().build()
        return cookies.respond(ResponseEntity.ok(), unlinkProvider.unlink(accountId, social))
    }
}
