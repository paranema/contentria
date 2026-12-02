package com.contentria.coffeechat.application.provided

/** 커피챗 응용 계층 유스케이스 정책 위반을 나타내는 예외입니다. */
sealed class CoffeeChatUseCaseException(message: String) : RuntimeException(message) {
    class AccountNotActive : CoffeeChatUseCaseException("Account is not active.")
    class BlogNotFound : CoffeeChatUseCaseException("Blog was not found.")
    class NotBlogOwner : CoffeeChatUseCaseException("Only the blog owner can update coffee chat settings.")
    class CoffeeChatDisabled : CoffeeChatUseCaseException("Coffee chat is disabled for this blog.")
    class SubscriptionRequired : CoffeeChatUseCaseException("Only subscribers of this blog can request a coffee chat.")
    class InvalidOriginPost : CoffeeChatUseCaseException("Origin post was not found or is not published in this blog.")
    class DuplicateOpenSession(val existingSessionId: java.util.UUID) :
        CoffeeChatUseCaseException("An open coffee chat session already exists with this blog.")
    class SessionNotFound : CoffeeChatUseCaseException("Coffee chat session was not found.")
    class InvalidCursor : CoffeeChatUseCaseException("Cursor is malformed.")
}
