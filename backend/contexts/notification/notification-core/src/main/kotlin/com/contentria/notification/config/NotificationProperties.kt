package com.contentria.notification.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("contentria.notification")
data class NotificationProperties(
    val coffeeChatUrl: String = "http://localhost:3000/dashboard/coffee-chats",
)
