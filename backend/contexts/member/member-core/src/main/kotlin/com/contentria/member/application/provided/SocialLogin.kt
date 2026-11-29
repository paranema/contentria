package com.contentria.member.application.provided

import com.contentria.member.domain.account.AuthProvider
import java.util.UUID

/**
 * 서명·발급자·대상(`aud`)·만료 시각·`nonce` 검증을 마친 ID 토큰에서 추출한 소셜 신원 정보입니다 (`docs/contexts/member/01-rules.md`, 흐름 2의 1번, 어댑터).
 *
 * `email_verified` 클레임이 없으면 [emailVerified]는 `false`이며, 실명 노출 방지를 위해 `name`은 읽지 않고 [pictureUrl]만 선택적으로 전달합니다.
 */
data class VerifiedSocialIdentity(
    val provider: AuthProvider,
    val providerUserId: String,
    val email: String?,
    val emailVerified: Boolean,
    val pictureUrl: String? = null,
)

/** 소셜 로그인(신규 가입 겸용) 유스케이스입니다 (`docs/contexts/member/01-rules.md`, 흐름 2. 소셜 로그인). */
interface LoginWithSocialProviderUseCase {
    fun login(identity: VerifiedSocialIdentity): IssuedSession
}

/** 로그인된 [accountId] 계정에 소셜 공급자를 수동 연동하며, 새 계정은 생성하지 않습니다 (`docs/contexts/member/01-rules.md`, 흐름 3. 수동 연동). */
interface LinkSocialProviderUseCase {
    fun link(accountId: UUID, identity: VerifiedSocialIdentity)
}

/** 소셜 공급자 연동을 해제하며, 다른 세션을 모두 종료하고 호출자를 위한 새 세션을 반환합니다 (`docs/contexts/member/01-rules.md`, 흐름 4, 공통). */
interface UnlinkSocialProviderUseCase {
    fun unlink(accountId: UUID, provider: AuthProvider): IssuedSession
}

interface GetMyCredentialsQuery {
    /** 계정에 등록된 로그인 수단 목록을 반환하며, 비밀번호가 설정되어 있으면 `EMAIL`도 포함합니다. */
    fun get(accountId: UUID): Set<AuthProvider>
}
