package com.contentria.member.domain.account

import com.contentria.shared.exception.DomainException

sealed class AccountException(message: String) : DomainException(message) {

    class InvalidEmail(value: String) :
        AccountException("Not a usable email address: $value")

    /**
     * 가입된 이메일 주소를 유추할 수 없도록 계정 존재 여부나 불일치 원인을 구체적으로 드러내지 않습니다.
     */
    class InvalidCredentials :
        AccountException("Email or password does not match")

    /**
     * 공급자가 이메일 소유를 확인하지 않은 경우입니다.
     * 소셜 신원을 어떤 계정과 연결할지는 이메일 주소로 결정되므로, 미확인 주소로는 새 계정을 만들거나 기존 계정에 연동할 수 없습니다.
     */
    class EmailNotVerifiedByProvider(provider: AuthProvider) :
        AccountException("$provider did not verify this email address")

    class NotAuthenticatable(status: AccountStatus) :
        AccountException("An account in status $status cannot start a session")

    class StatusTransitionNotAllowed(from: AccountStatus, to: AccountStatus) :
        AccountException("Cannot move an account from $from to $to")

    class ProviderAlreadyLinked(provider: AuthProvider) :
        AccountException("This account already has a $provider credential")

    class ProviderNotLinked(provider: AuthProvider) :
        AccountException("This account has no $provider credential")

    class LastCredentialRemoval :
        AccountException("Removing the last credential would leave the account unreachable")

    class LastRoleRemoval :
        AccountException("An account must keep at least one role")
}
