package com.contentria.member.domain.profile

import com.contentria.member.domain.MemberSchema
import com.contentria.shared.persistence.AuditableEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/**
 * 다른 사용자에게 공개되는 회원의 표시 이름과 프로필 이미지를 관리하는 단일 엔티티 애그리거트입니다.
 *
 * 조회 주체와 목적이 다르므로 Account와 분리되어 있습니다. 프로필은 인가 없이 모든 게시글·블로그 헤더에서 빈번하게 조회되는 공개 정보인 반면,
 * 계정은 로그인 시점에만 읽히는 비공개 정보(이메일, 권한)를 담습니다. 둘을 분리함으로써 작성자 조회 시 불필요한 이메일·권한 조인을 피하고,
 * 정지된 작성자의 기존 발행 글도 정상적으로 표시할 수 있습니다.
 */
@Entity
@Table(name = "profiles", schema = MemberSchema.NAME)
class Profile private constructor(
    id: UUID,
    displayName: String,
    pictureUrl: String?,
) : AuditableEntity() {

    /**
     * 소유 계정의 ID와 동일한 식별자입니다.
     * 다른 컨텍스트가 작성자·소유자 참조로 이미 계정 ID를 보관하므로, 별도 매핑 테이블이나 추가 식별자 없이 보유한 ID로 곧바로 프로필을 조회할 수 있습니다.
     */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    val id: UUID = id

    /** 작성자나 소유자 계정을 해석하는 호출부에서 의미가 명확히 드러나도록 제공하는 별칭 프로퍼티입니다. */
    val accountId: UUID
        get() = id

    @Column(name = "display_name", nullable = false, unique = true, length = DISPLAY_NAME_MAX_LENGTH)
    var displayName: String = displayName
        protected set

    @Column(name = "picture_url", length = PICTURE_URL_MAX_LENGTH)
    var pictureUrl: String? = pictureUrl
        protected set

    /**
     * 회원 탈퇴 시각이며, 활동 중인 회원은 `null`입니다.
     * 탈퇴 후에도 기존 게시글과 댓글의 작성자를 표시할 수 있도록 프로필의 이름과 이미지는 그대로 유지하며 (`docs/contexts/member/01-rules.md`, 흐름 5, 탈퇴한 회원의 프로필),
     * 탈퇴 작성자의 화면 표기 방식은 프론트엔드가 결정합니다.
     */
    @Column(name = "withdrawn_at")
    var withdrawnAt: Instant? = null
        protected set

    val isWithdrawn: Boolean
        get() = withdrawnAt != null

    /** 멱등하게 동작하며, 이미 탈퇴 시각이 기록되어 있으면 최초 시각을 유지합니다. */
    fun markWithdrawn(at: Instant) {
        if (withdrawnAt == null) withdrawnAt = at
    }

    fun rename(newDisplayName: String) {
        displayName = normalizeDisplayName(newDisplayName)
    }

    fun changePicture(newPictureUrl: String?) {
        pictureUrl = normalizePictureUrl(newPictureUrl)
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is Profile && id == other.id)

    override fun hashCode(): Int = id.hashCode()

    companion object {

        const val DISPLAY_NAME_MIN_LENGTH = 2
        const val DISPLAY_NAME_MAX_LENGTH = 50
        const val PICTURE_URL_MAX_LENGTH = 2048

        /**
         * [accountId]를 이 프로필의 식별자로 사용하여 생성합니다.
         * Account와는 별도 애그리거트이므로 `profiles.id`에서 `accounts.id`로 향하는 외래 키가 없으며,
         * 가입 유스케이스가 단일 트랜잭션에서 계정을 먼저 생성한 뒤 호출합니다.
         */
        fun create(
            accountId: UUID,
            displayName: String,
            pictureUrl: String? = null,
        ): Profile = Profile(
            id = accountId,
            displayName = normalizeDisplayName(displayName),
            pictureUrl = normalizePictureUrl(pictureUrl),
        )

        private fun normalizeDisplayName(raw: String): String {
            val normalized = raw.trim()
            if (normalized.length !in DISPLAY_NAME_MIN_LENGTH..DISPLAY_NAME_MAX_LENGTH) {
                throw ProfileException.InvalidDisplayName(raw)
            }
            return normalized
        }

        /**
         * 값이 없거나 공백뿐인 문자열은 모두 `null`로 통일해 저장합니다.
         * 허용 길이를 초과한 URL을 조용히 `null`로 버리면 호출자가 실패를 인지할 수 없으므로 예외로 거부합니다.
         */
        private fun normalizePictureUrl(raw: String?): String? {
            val normalized = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (normalized.length > PICTURE_URL_MAX_LENGTH) {
                throw ProfileException.InvalidPictureUrl(normalized.length)
            }
            return normalized
        }
    }
}
