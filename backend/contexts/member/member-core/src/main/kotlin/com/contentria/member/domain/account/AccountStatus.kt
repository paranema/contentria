package com.contentria.member.domain.account

/**
 * 계정의 생명주기 상태입니다.
 * 이메일 소유 확인(로컬 가입 코드 또는 소셜 공급자의 `email_verified` 클레임)을 마친 뒤에만 계정을 생성하므로
 * 별도의 미인증 상태 없이 모든 계정은 `ACTIVE`로 시작합니다.
 */
enum class AccountStatus {

    ACTIVE,

    /** 관리자에 의해 정지된 상태이며, 다시 활성화할 수 있습니다. */
    SUSPENDED,

    /** 소유자가 탈퇴하여 종료된 최종 상태입니다. */
    DELETED;

    val canAuthenticate: Boolean get() = this == ACTIVE

    fun canTransitionTo(next: AccountStatus): Boolean = this != next && this != DELETED
}
