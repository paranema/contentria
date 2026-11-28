package com.contentria.member.domain.verification

enum class CodeVerification {
    VERIFIED,

    /** 코드가 일치하지 않지만 남은 시도 횟수가 있는 상태입니다. */
    MISMATCH,

    /** 오입력 횟수 한도를 초과해 잠긴 상태이며, 새 코드를 다시 요청해야 합니다. */
    LOCKED,

    EXPIRED,
}
