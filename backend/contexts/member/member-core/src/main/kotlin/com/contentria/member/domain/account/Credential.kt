package com.contentria.member.domain.account

import com.contentria.member.domain.MemberSchema
import com.contentria.shared.id.Ids
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.util.UUID

/**
 * 비밀번호 또는 소셜 공급자 연동으로 [Account]의 소유권을 증명하는 자격증명 엔티티입니다.
 *
 * 애그리거트 루트가 아닌 Account 애그리거트의 내부 엔티티이므로 소속 계정 밖에서는 독자적인 정체성을 갖지 않으며,
 * 항상 [Account]를 통해서만 접근합니다. 따라서 생성과 변경 메서드는 모두 `internal`로 제한합니다.
 *
 * 이메일 주소는 [Account]만 소유하며 이곳에는 중복 저장하지 않습니다.
 */
@Entity
@Table(
    name = "credentials",
    schema = MemberSchema.NAME,
    uniqueConstraints = [
        // 계정당 공급자별 자격증명은 최대 하나만 허용하며, 동시 트랜잭션 경쟁을 DB 제약조건으로 최종 방어합니다.
        UniqueConstraint(
            name = "uq_credentials_account_provider",
            columnNames = ["account_id", "provider"],
        ),
        // 하나의 소셜 신원은 오직 한 계정에만 속하며, PostgreSQL에서 null provider_id(EMAIL 자격증명)는 서로 충돌하지 않습니다.
        UniqueConstraint(
            name = "uq_credentials_provider_id",
            columnNames = ["provider", "provider_id"],
        ),
    ],
)
class Credential private constructor(
    id: UUID,
    account: Account,
    provider: AuthProvider,
    passwordHash: String?,
    providerId: String?,
) : AuditableEntity() {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    /**
     * [Account.credentials]의 `mappedBy`에 필요한 역방향 참조입니다.
     * 동일한 애그리거트 내부 엔티티이므로 객체 참조를 허용하며, 애그리거트 경계를 넘는 참조는 UUID 값으로만 보관합니다.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    val account: Account = account

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false, length = 20)
    val provider: AuthProvider = provider

    /** [AuthProvider.EMAIL]인 경우에만 설정되며, 해시값이 외부로 노출되지 않도록 `private`으로 보관합니다. */
    @Column(name = "password_hash", length = 255)
    private var passwordHash: String? = passwordHash

    /**
     * 소셜 공급자가 발급한 고유 주체 식별자(`sub`)이며, [AuthProvider.EMAIL]에서는 `null`입니다.
     * 공급자 계정의 이메일은 바뀔 수 있으므로 이메일이 아니라 이 값을 소셜 신원의 불변 식별자로 사용합니다.
     */
    @Column(name = "provider_id", length = 255)
    val providerId: String? = providerId

    internal fun matchesPassword(rawPassword: String, hasher: PasswordHasher): Boolean {
        val hash = passwordHash ?: return false
        return hasher.matches(rawPassword, hash)
    }

    internal fun replacePasswordHash(newHash: String) {
        check(provider.usesPassword) { "A $provider credential cannot hold a password" }
        require(newHash.isNotBlank()) { "passwordHash must not be blank" }
        passwordHash = newHash
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Credential && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        internal fun withPassword(account: Account, passwordHash: String): Credential {
            require(passwordHash.isNotBlank()) { "passwordHash must not be blank" }
            return Credential(
                id = Ids.newId(),
                account = account,
                provider = AuthProvider.EMAIL,
                passwordHash = passwordHash,
                providerId = null,
            )
        }

        internal fun withSocialProvider(
            account: Account,
            provider: AuthProvider,
            providerId: String,
        ): Credential {
            require(!provider.usesPassword) { "$provider is not a social provider" }
            require(providerId.isNotBlank()) { "providerId must not be blank" }
            return Credential(
                id = Ids.newId(),
                account = account,
                provider = provider,
                passwordHash = null,
                providerId = providerId,
            )
        }
    }
}
