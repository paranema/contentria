package com.contentria.notification.application

import com.contentria.shared.exception.DomainException

sealed class NotificationException(message: String) : DomainException(message) {

    /** 알림이 없거나 다른 회원의 알림에 접근할 때 동일하게 발생합니다 (01-rules 흐름 3의 3번). */
    class NotFound :
        NotificationException("No such notification")

    class InvalidCursor :
        NotificationException("Not a page cursor")

    class InvalidPushToken :
        NotificationException("Not a valid Expo push token")
}
