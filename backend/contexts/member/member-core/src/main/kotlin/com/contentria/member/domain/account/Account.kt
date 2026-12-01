package com.contentria.member.domain.account

import com.contentria.member.domain.MemberSchema
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.CascadeType
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.NamedQuery
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.util.UUID

/**
 * 사용자의 계정 식별 정보와 인증 수단을 관리하는 Account 애그리거트 루트입니다.
 *
 * 이메일 주소, 계정 생명주기 상태, 부여된 권한, [Credential] 목록을 소유합니다.
 * 표시 이름이나 프로필 이미지처럼 화면에 노출되는 공개 정보는 Profile 애그리거트가 담당하므로,
 * 게시글 작성자를 렌더링할 때 이메일이나 권한 목록을 불필요하게 조회하지 않습니다.
 *
 * 다른 모든 애그리거트는 이 계정을 [id]로만 참조하며, 애그리거트 경계를 넘는 JPA 연관관계는 두지 않습니다.
 * 이 클래스가 보장하는 도메인 규칙은 `docs/contexts/member/01-rules.md`의 `도메인` 계층 항목에 정의되어 있습니다.
 */
@Entity
@Table(name = "accounts", schema = MemberSchema.NAME)
// AccountRepository.findBySocialIdentity 호출 시 이름 규칙으로 매칭되어 실행됩니다.
// 위치 기반 파라미터를 사용하므로 리포지토리 메서드에 별도 Spring Data 어노테이션이 필요하지 않습니다.
@NamedQuery(
    name = "Account.findBySocialIdentity",
    query = "select c.account from Credential c where c.provider = ?1 and c.providerId = ?2",
)
@NamedQuery(
    name = "Account.countActiveByRole",
    query = "select count(a) from Account a where ?1 member of a.roleSet and " +
        "a.status <> com.contentria.member.domain.account.AccountStatus.DELETED",
)
@NamedQuery(
    name = "Account.findForAdmin",
    query = "select a from Account a left join Profile p on p.id = a.id where " +
        "(lower(a.email) like ?1 or lower(coalesce(p.displayName, '')) like ?1) and a.status in ?2 " +
        "order by a.createdAt desc, a.id desc limit ?3 offset ?4",
)
@NamedQuery(
    name = "Account.countForAdmin",
    query = "select count(a) from Account a left join Profile p on p.id = a.id where " +
        "(lower(a.email) like ?1 or lower(coalesce(p.displayName, '')) like ?1) and a.status in ?2",
)
@NamedQuery(
    name = "Account.findAdminsForAdmin",
    query = "select a from Account a left join Profile p on p.id = a.id where " +
        "(lower(a.email) like ?1 or lower(coalesce(p.displayName, '')) like ?1) and a.status in ?2 and ?3 member of a.roleSet " +
        "order by a.createdAt desc, a.id desc limit ?4 offset ?5",
)
@NamedQuery(
    name = "Account.countAdminsForAdmin",
    query = "select count(a) from Account a left join Profile p on p.id = a.id where " +
        "(lower(a.email) like ?1 or lower(coalesce(p.displayName, '')) like ?1) and a.status in ?2 and ?3 member of a.roleSet",
)
class Account private constructor(
    id: UUID,
    email: String,
    status: AccountStatus,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    /**
     * 계정의 연락처이자 로그인 식별자로, 소유권 확인 절차를 거친 이메일 주소만 할당됩니다.
     * [Credential]에 이메일 사본을 중복 저장하지 않고 이곳에서만 관리하므로 단일 대입만으로 변경됩니다.
     */
    @Column(name = "email", nullable = false, unique = true, length = EMAIL_MAX_LENGTH)
    var email: String = email
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    var status: AccountStatus = status
        protected set

    @OneToMany(
        mappedBy = "account",
        cascade = [CascadeType.ALL],
        orphanRemoval = true,
        fetch = FetchType.LAZY,
    )
    private val credentialList: MutableList<Credential> = mutableListOf()

    /** 외부에서 불변식을 우회해 자격증명을 직접 추가하거나 제거할 수 없도록 사본을 반환합니다. */
    val credentials: List<Credential>
        get() = credentialList.toList()

    /** 인증된 모든 요청에서 권한을 참조하며 개수가 적으므로 즉시 로딩합니다. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "account_roles",
        schema = MemberSchema.NAME,
        joinColumns = [JoinColumn(name = "account_id")],
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private val roleSet: MutableSet<Role> = mutableSetOf()

    val roles: Set<Role>
        get() = roleSet.toSet()

    /**
     * 평문 비밀번호를 이 계정의 이메일 자격증명과 대조합니다.
     * 성공 시 별도 값을 반환하지 않아 해시나 내부 엔티티가 애그리거트 밖으로 노출되지 않습니다.
     */
    fun authenticateWithPassword(rawPassword: String, hasher: PasswordHasher) {
        if (!status.canAuthenticate) throw AccountException.NotAuthenticatable(status)

        val credential = credentialFor(AuthProvider.EMAIL)
            ?: throw AccountException.InvalidCredentials()

        if (!credential.matchesPassword(rawPassword, hasher)) {
            throw AccountException.InvalidCredentials()
        }
    }

    /**
     * 소셜 공급자를 통해 이 계정이 세션을 시작할 수 있는지 검증합니다.
     *
     * 공급자 측에서 이미 사용자 신원을 확인했으므로 해당 신원이 이 계정에 연동되어 있는지와 계정이 로그인 가능한 상태인지만 검사합니다.
     * 최초 연동 시점에 이미 검증을 마친 자격증명이므로 공급자의 `email_verified` 클레임은 다시 확인하지 않습니다.
     */
    fun authenticateWithSocialProvider(provider: AuthProvider, providerId: String) {
        if (!status.canAuthenticate) throw AccountException.NotAuthenticatable(status)

        val credential = credentialFor(provider)
            ?: throw AccountException.ProviderNotLinked(provider)

        if (credential.providerId != providerId) throw AccountException.InvalidCredentials()
    }

    /**
     * [confirmedEmail]로 발송된 인증 코드를 확인한 사용자가 세션을 시작할 수 있는지 검증합니다.
     *
     * 별도 자격증명 없이 이메일 주소 소유 자체가 인증 근거이므로 비밀번호 유무와 무관하게 로그인할 수 있습니다.
     * 코드 일치 여부는 유스케이스가 검증하며, 이 메서드는 계정 이메일 일치 여부와 로그인 가능한 계정 상태만 확인합니다.
     */
    fun authenticateWithEmailCode(confirmedEmail: String) {
        if (!status.canAuthenticate) throw AccountException.NotAuthenticatable(status)
        require(EmailAddresses.normalize(confirmedEmail) == email) {
            "A code login needs the confirmed address to be this account's address"
        }
    }

    /**
     * 설정 화면에서 수행하는 소셜 공급자 수동 연동입니다.
     * 로그인된 사용자가 공급자 인증까지 마친 상태이므로 양측 신원이 모두 입증되어 `email_verified`는 요구하지 않으며, 계정 이메일도 변경하지 않습니다.
     */
    fun linkSocialProvider(provider: AuthProvider, providerId: String) {
        require(!provider.usesPassword) { "$provider is not a social provider" }
        if (credentialFor(provider) != null) throw AccountException.ProviderAlreadyLinked(provider)
        credentialList.add(Credential.withSocialProvider(this, provider, providerId))
    }

    /**
     * 소셜 로그인 중 이메일 주소가 일치하는 기존 계정에 소셜 공급자를 자동 연동합니다.
     *
     * [linkSocialProvider]와 달리 비로그인 상태에서 이메일 주소 하나만으로 연결하므로,
     * 공급자가 이메일 소유를 확인했는지, 이 계정의 주소와 일치하는지, 계정이 활성 상태인지를 모두 검증합니다.
     * 정지되었거나 탈퇴한 계정에는 새 소셜 신원을 연결하지 않습니다.
     */
    fun autoLinkSocialProvider(
        provider: AuthProvider,
        providerId: String,
        providerEmail: String,
        emailVerifiedByProvider: Boolean,
    ) {
        if (!emailVerifiedByProvider) throw AccountException.EmailNotVerifiedByProvider(provider)
        if (!status.canAuthenticate) throw AccountException.NotAuthenticatable(status)
        require(EmailAddresses.normalize(providerEmail) == email) {
            "Automatic linking needs the provider's address to be this account's address"
        }
        linkSocialProvider(provider, providerId)
    }

    /** 마지막 로그인 수단까지 제거되어 계정에 접근할 수 없게 되는 상황을 막고, 제거된 자격증명은 고아 객체 제거로 삭제합니다. */
    fun unlinkProvider(provider: AuthProvider) {
        val credential = credentialFor(provider)
            ?: throw AccountException.ProviderNotLinked(provider)

        if (credentialList.size == 1) throw AccountException.LastCredentialRemoval()
        credentialList.remove(credential)
    }

    /**
     * 비밀번호 해시를 설정하며, 이메일 자격증명이 아직 없으면 새로 생성합니다.
     *
     * 평문 비밀번호는 유스케이스에서만 다루고 애그리거트에는 해시만 전달합니다.
     * 소셜 전용 계정의 최초 비밀번호 설정, 재설정, 변경에 모두 사용되며, 변경 전 현재 비밀번호 확인은 유스케이스가 [authenticateWithPassword]로 수행합니다.
     */
    fun setPassword(passwordHash: String) {
        val credential = credentialFor(AuthProvider.EMAIL)
        if (credential == null) {
            credentialList.add(Credential.withPassword(this, passwordHash))
        } else {
            credential.replacePasswordHash(passwordHash)
        }
    }

    fun hasCredentialFor(provider: AuthProvider): Boolean = credentialFor(provider) != null

    private fun credentialFor(provider: AuthProvider): Credential? =
        credentialList.firstOrNull { it.provider == provider }

    fun suspend() = transitionTo(AccountStatus.SUSPENDED)

    fun reinstate() = transitionTo(AccountStatus.ACTIVE)

    /**
     * 계정을 탈퇴 상태로 전환하고 소유자를 식별할 수 있는 모든 인증 정보와 이메일을 비웁니다.
     *
     * 상태만 변경하면 기존 이메일과 소셜 신원이 계속 점유되어 동일 사용자가 재가입할 수 없게 됩니다.
     * 다른 애그리거트가 보유한 [id] 참조가 깨지지 않도록 계정 행 자체는 유지합니다.
     */
    fun close() {
        transitionTo(AccountStatus.DELETED)
        credentialList.clear()
        email = "deleted+$id@$ANONYMISED_EMAIL_DOMAIN"
    }

    /**
     * 소유권 확인을 마친 새 이메일 주소로 교체합니다.
     *
     * 새 주소 코드 검증과 기존 주소 알림은 유스케이스가 수행합니다.
     * 계정 이메일은 소셜 자동 연동의 기준이 되므로 반드시 검증된 주소만 반영해야 합니다.
     */
    fun changeToVerifiedEmail(verifiedEmail: String) {
        email = EmailAddresses.normalize(verifiedEmail)
    }

    private fun transitionTo(next: AccountStatus) {
        if (!status.canTransitionTo(next)) {
            throw AccountException.StatusTransitionNotAllowed(status, next)
        }
        status = next
    }

    fun grant(role: Role) {
        roleSet.add(role)
    }

    fun revoke(role: Role) {
        if (roleSet.size == 1 && role in roleSet) throw AccountException.LastRoleRemoval()
        roleSet.remove(role)
    }

    fun hasRole(role: Role): Boolean = role in roleSet

    override fun equals(other: Any?): Boolean =
        this === other || (other is Account && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        const val EMAIL_MAX_LENGTH = EmailAddresses.MAX_LENGTH

        /** RFC 2606에 의해 예약된 도메인으로, 실제 메일함이 존재할 수 없습니다. */
        private const val ANONYMISED_EMAIL_DOMAIN = "deleted.invalid"

        /**
         * 가입 코드 검증을 마친 뒤 호출되는 로컬 이메일 가입 팩토리입니다.
         * 이메일 소유가 이미 입증되었으므로 즉시 `ACTIVE` 상태로 시작하며, 평문 대신 비밀번호 해시만 전달받습니다.
         */
        fun registerWithPassword(email: String, passwordHash: String): Account {
            val account = Account(
                id = Ids.newId(),
                email = EmailAddresses.normalize(email),
                status = AccountStatus.ACTIVE,
            )
            account.roleSet.add(Role.USER)
            account.credentialList.add(Credential.withPassword(account, passwordHash))
            return account
        }

        /**
         * 소셜 가입 팩토리로, 공급자가 이메일 소유를 확인한 경우에만 즉시 `ACTIVE` 상태로 생성합니다.
         * 계정 이메일은 추후 자동 연동의 기준이 되므로 미확인 이메일로 가입을 허용하면 실제 주소 소유자에게 계정이 넘어갈 수 있습니다.
         */
        fun registerWithSocialProvider(
            email: String,
            provider: AuthProvider,
            providerId: String,
            emailVerifiedByProvider: Boolean,
        ): Account {
            if (!emailVerifiedByProvider) throw AccountException.EmailNotVerifiedByProvider(provider)

            val account = Account(
                id = Ids.newId(),
                email = EmailAddresses.normalize(email),
                status = AccountStatus.ACTIVE,
            )
            account.roleSet.add(Role.USER)
            account.credentialList.add(
                Credential.withSocialProvider(account, provider, providerId),
            )
            return account
        }
    }
}
