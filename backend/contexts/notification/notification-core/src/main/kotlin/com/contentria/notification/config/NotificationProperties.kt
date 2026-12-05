package com.contentria.notification.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("contentria.notification")
data class NotificationProperties(
    val coffeeChatUrl: String = "http://localhost:3000/dashboard/coffee-chats",
    val push: Push = Push(),
) {
    data class Push(
        val enabled: Boolean = true,
        val expoApiUrl: String = "https://exp.host/--/api/v2/push/send",
    )
}
