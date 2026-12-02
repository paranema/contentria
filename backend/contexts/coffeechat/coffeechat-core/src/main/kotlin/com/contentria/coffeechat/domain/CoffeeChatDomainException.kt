package com.contentria.coffeechat.domain

import com.contentria.shared.exception.DomainException

/** 커피챗 도메인 불변식 위반을 표현하는 예외입니다. */
sealed class CoffeeChatDomainException(message: String) : DomainException(message) {
    class InvalidIntroLength : CoffeeChatDomainException("Intro must be at most 500 characters.")
    class SelfApplicationNotAllowed : CoffeeChatDomainException("Cannot request a coffee chat with yourself.")
    class InvalidApplicationMessage : CoffeeChatDomainException("Application message must be between 10 and 1,000 characters.")
    class InvalidDeclineReason : CoffeeChatDomainException("Decline reason must be at most 300 characters.")
    class InvalidMessageBody : CoffeeChatDomainException("Message body must be between 1 and 2,000 characters.")
    class NotParticipant : CoffeeChatDomainException("Account is not a participant of this coffee chat.")
    class OnlyHostAllowed : CoffeeChatDomainException("Only the host can perform this action.")
    class OnlyGuestAllowed : CoffeeChatDomainException("Only the guest can perform this action.")
    class InvalidSessionState(message: String) : CoffeeChatDomainException(message)
}
