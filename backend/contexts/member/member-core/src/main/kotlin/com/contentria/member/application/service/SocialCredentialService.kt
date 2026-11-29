package com.contentria.member.application.service

import com.contentria.member.application.provided.GetMyCredentialsQuery
import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.LinkSocialProviderUseCase
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.UnlinkSocialProviderUseCase
import com.contentria.member.application.provided.VerifiedSocialIdentity
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.AuthProvider
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/** 소셜 공급자 수동 연동과 연동 해제를 처리하는 서비스입니다 (`docs/contexts/member/01-rules.md`, 흐름 3 및 흐름 4). */
@Service
class SocialCredentialService(
    private val accounts: AccountRepository,
    private val profiles: ProfileService,
    private val sessions: SessionService,
    private val events: ApplicationEventPublisher,
) : LinkSocialProviderUseCase, UnlinkSocialProviderUseCase, GetMyCredentialsQuery {

    /** 이미 로그인된 상태에서 공급자 인증까지 통과했으므로 `email_verified` 클레임은 확인하지 않습니다. */
    @Transactional
    override fun link(accountId: UUID, identity: VerifiedSocialIdentity) {
        // 다른 계정에 연동된 신원이면 거부하며, 같은 계정에 이미 연동된 경우는 아래 도메인 메서드에서 거부합니다 (흐름 3의 1~3번).
        val owner = accounts.findBySocialIdentity(identity.provider, identity.providerUserId)
        if (owner != null && owner.id != accountId) throw MemberUseCaseException.SocialIdentityLinkedElsewhere()

        val account = load(accountId)
        account.linkSocialProvider(identity.provider, identity.providerUserId)
        profiles.fillPictureIfAbsent(account.id, identity.pictureUrl)
        events.publishEvent(AccountNoticeRequested(account.email, AccountNotice.SocialProviderLinked(identity.provider, automatic = false)))
    }

    /** 소셜 공급자만 연동 해제할 수 있으며 비밀번호 제거는 대상이 아닙니다. */
    @Transactional
    override fun unlink(accountId: UUID, provider: AuthProvider): IssuedSession {
        require(!provider.usesPassword) { "$provider is not a social provider" }

        val account = load(accountId)
        account.unlinkProvider(provider)
        events.publishEvent(AccountNoticeRequested(account.email, AccountNotice.SocialProviderUnlinked(provider)))
        return sessions.restartFor(account)
    }

    @Transactional(readOnly = true)
    override fun get(accountId: UUID): Set<AuthProvider> =
        load(accountId).credentials.map { it.provider }.toSet()

    /** 액세스 토큰이 아직 만료되지 않았더라도 계정이 존재하지 않으면 유효하지 않은 세션으로 처리합니다. */
    private fun load(accountId: UUID): Account =
        accounts.findById(accountId) ?: throw MemberUseCaseException.InvalidSession()
}
