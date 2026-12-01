package com.contentria.member.application.provided

import com.contentria.shared.exception.DomainException

/** 단일 애그리거트가 아니라 유스케이스 수준에서 판단하는 실패를 나타냅니다. */
sealed class MemberUseCaseException(message: String) : DomainException(message) {

    /** 가입 시 이미 등록된 이메일이면 409로 응답하며 가입된 공급자 목록을 함께 전달합니다 (`docs/contexts/member/01-rules.md`, 공통). */
    class EmailAlreadyRegistered(val providers: Set<String>) :
        MemberUseCaseException("An account already uses this email address")

    class VerificationFailed(val reason: Reason) :
        MemberUseCaseException("The code could not be verified: $reason") {
        enum class Reason { MISMATCH, LOCKED, EXPIRED }
    }

    /** 보이지 않는 확인만으로는 부족하여 체크박스 확인 후 재요청해야 하는 경우입니다 (`docs/contexts/member/01-rules.md`, 사람 확인). */
    class HumanCheckRequired :
        MemberUseCaseException("A checkbox check is required")

    /** 체크박스 사람 확인 토큰을 공급자가 거부한 경우입니다 (`docs/contexts/member/01-rules.md`, 사람 확인). */
    class HumanCheckFailed :
        MemberUseCaseException("The human check failed")

    /** 사람 확인 공급자와 통신할 수 없어 요청을 통과시키지 않는 경우입니다 (`docs/contexts/member/01-rules.md`, 사람 확인). */
    class HumanCheckUnavailable :
        MemberUseCaseException("The human check is unavailable")

    /** 공급자가 이메일 클레임을 제공하지 않은 경우로, 공급자 동의 화면 안내가 필요합니다 (`docs/contexts/member/01-rules.md`, 흐름 2의 3번). */
    class SocialEmailMissing :
        MemberUseCaseException("The provider did not share an email address")

    /** 해당 소셜 신원이 이미 다른 계정에 연동되어 있는 경우로, 계정을 병합하지 않고 거부합니다 (`docs/contexts/member/01-rules.md`, 흐름 3의 1번). */
    class SocialIdentityLinkedElsewhere :
        MemberUseCaseException("This social identity belongs to another account")

    /** 비밀번호 변경 시 현재 비밀번호가 일치하지 않는 경우이며, 로그인 실패와 달리 기존 세션은 유지됩니다 (`docs/contexts/member/01-rules.md`, 흐름 4). */
    class CurrentPasswordMismatch :
        MemberUseCaseException("The current password does not match")

    /** 비밀번호가 없는 소셜 전용 계정이 비밀번호 변경을 요청한 경우로, 설정 링크를 사용해야 합니다. */
    class PasswordNotSet :
        MemberUseCaseException("This account has no password yet")

    /** 이미 비밀번호가 있는 계정이 최초 설정 링크를 요청한 경우로, 비밀번호 변경을 사용해야 합니다. */
    class PasswordAlreadySet :
        MemberUseCaseException("This account already has a password")

    /** 존재하지 않거나 만료되었거나 이미 사용된 비밀번호 링크 토큰이거나, 대상 계정이 더 이상 유효하지 않은 경우입니다. */
    class InvalidPasswordToken :
        MemberUseCaseException("The link is not valid")

    /** 이메일 변경 시 이미 다른 계정이 사용 중인 주소인 경우이며, 가입과 달리 가입 수단은 노출하지 않습니다. */
    class EmailInUse :
        MemberUseCaseException("Another account uses this email address")

    class EmailUnchanged :
        MemberUseCaseException("The new address is the current one")

    class DisplayNameTaken :
        MemberUseCaseException("Another member already uses this display name")

    /** 존재하지 않거나 만료되었거나 이미 회전된 리프레시 토큰이거나, 대상 계정이 더 이상 로그인할 수 없는 경우입니다. */
    class InvalidSession :
        MemberUseCaseException("The session is no longer valid")

    /** 인증 코드·비밀번호 링크 발송 빈도 한도를 초과했을 때 발생하며, 재시도 가능 시점까지 남은 초를 담습니다. */
    class MailRateLimited(val retryAfterSeconds: Long) :
        MemberUseCaseException("Too many verification requests; retry after ${retryAfterSeconds}s")
}
