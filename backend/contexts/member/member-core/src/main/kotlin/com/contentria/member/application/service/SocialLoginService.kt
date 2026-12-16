package com.contentria.member.application.service

import com.contentria.member.application.provided.IssuedSession
import com.contentria.member.application.provided.LoginWithSocialProviderUseCase
import com.contentria.member.application.provided.MemberUseCaseException
import com.contentria.member.application.provided.VerifiedSocialIdentity
import com.contentria.member.application.required.AccountNotice
import com.contentria.member.application.required.AccountRepository
import com.contentria.member.domain.account.Account
import com.contentria.member.domain.account.EmailAddresses
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** 신규 소셜 가입 시 운영자 알림 메일을 받을 수신자 정책입니다. [recipientEmail]이 null이면 발송하지 않습니다. */
data class AdminSignupNotifyPolicy(val recipientEmail: String? = null)

/** 소셜 로그인(신규 가입 겸용) 유스케이스 구현체입니다. */
@Service
class SocialLoginService(
    private val accounts: AccountRepository,
    private val profiles: ProfileService,
    private val sessions: SessionService,
    private val events: ApplicationEventPublisher,
    private val signupNotifyPolicy: AdminSignupNotifyPolicy = AdminSignupNotifyPolicy(),
) : LoginWithSocialProviderUseCase {

    @Transactional
    override fun login(identity: VerifiedSocialIdentity): IssuedSession {
        val provider = identity.provider
        val providerUserId = identity.providerUserId

        // 이미 연동된 신원은 공급자 사용자 ID로만 판별하며 `email_verified` 클레임은 확인하지 않습니다 (흐름 2의 2번).
        accounts.findBySocialIdentity(provider, providerUserId)?.let { account ->
            account.authenticateWithSocialProvider(provider, providerUserId)
            profiles.fillPictureIfAbsent(account.id, identity.pictureUrl)
            return sessions.startFor(account)
        }

        // 미연동 신원인데 공급자가 이메일 클레임을 제공하지 않으면 거부합니다 (흐름 2의 3번).
        val email = identity.email ?: throw MemberUseCaseException.SocialEmailMissing()

        val sameAddress = accounts.findByEmail(EmailAddresses.normalize(email))
        if (sameAddress == null) {
            // 공급자가 이메일 소유를 확인하지 않은 경우 계정 생성 전에 거부합니다 (흐름 2의 4~5번).
            val account = accounts.save(Account.registerWithSocialProvider(email, provider, providerUserId, identity.emailVerified))
            val profile = profiles.createFor(account.id, identity.pictureUrl)
            signupNotifyPolicy.recipientEmail?.let { adminEmail ->
                events.publishEvent(
                    AccountNoticeRequested(
                        email = adminEmail,
                        notice = AccountNotice.SocialSignUpOccurred(
                            provider = provider,
                            memberEmail = account.email,
                            displayName = profile.displayName,
                            providerFullName = identity.fullName,
                        ),
                    ),
                )
            }
            return sessions.startFor(account)
        }

        // 공급자의 이메일 확인 여부와 기존 계정의 활성(`ACTIVE`) 상태를 검증한 뒤 자동 연동합니다 (흐름 2의 4, 6, 7번).
        sameAddress.autoLinkSocialProvider(provider, providerUserId, email, identity.emailVerified)
        profiles.fillPictureIfAbsent(sameAddress.id, identity.pictureUrl)
        events.publishEvent(AccountNoticeRequested(sameAddress.email, AccountNotice.SocialProviderLinked(provider, automatic = true)))
        return sessions.startFor(sameAddress)
    }
}
