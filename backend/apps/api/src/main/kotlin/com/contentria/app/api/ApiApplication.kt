package com.contentria.app.api

import com.contentria.analytics.config.AnalyticsCoreConfiguration
import com.contentria.analytics.config.AnalyticsWebConfiguration
import com.contentria.coffeechat.config.CoffeeChatCoreConfiguration
import com.contentria.coffeechat.config.CoffeeChatMessagingConfiguration
import com.contentria.coffeechat.config.CoffeeChatSchedulingConfiguration
import com.contentria.coffeechat.config.CoffeeChatWebConfiguration
import com.contentria.curation.config.CurationCoreConfiguration
import com.contentria.curation.config.CurationWebConfiguration
import com.contentria.interaction.config.InteractionCoreConfiguration
import com.contentria.interaction.config.InteractionMessagingConfiguration
import com.contentria.interaction.config.InteractionWebConfiguration
import com.contentria.media.config.MediaCoreConfiguration
import com.contentria.media.config.MediaWebConfiguration
import com.contentria.member.config.MemberCoreConfiguration
import com.contentria.member.config.MemberWebConfiguration
import com.contentria.notification.config.NotificationCoreConfiguration
import com.contentria.notification.config.NotificationMessagingConfiguration
import com.contentria.notification.config.NotificationSchedulingConfiguration
import com.contentria.notification.config.NotificationWebConfiguration
import com.contentria.publishing.config.PublishingCoreConfiguration
import com.contentria.platform.messaging.MessagingConfiguration
import com.contentria.publishing.config.PublishingWebConfiguration
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import java.time.Clock
import java.time.Duration

@SpringBootApplication
@Import(
    MemberCoreConfiguration::class,
    MemberWebConfiguration::class,
    PublishingCoreConfiguration::class,
    PublishingWebConfiguration::class,
    InteractionCoreConfiguration::class,
    InteractionWebConfiguration::class,
    InteractionMessagingConfiguration::class,
    NotificationCoreConfiguration::class,
    NotificationMessagingConfiguration::class,
    NotificationWebConfiguration::class,
    NotificationSchedulingConfiguration::class,
    MediaCoreConfiguration::class,
    MediaWebConfiguration::class,
    AnalyticsCoreConfiguration::class,
    AnalyticsWebConfiguration::class,
    CoffeeChatCoreConfiguration::class,
    CoffeeChatMessagingConfiguration::class,
    CoffeeChatWebConfiguration::class,
    CoffeeChatSchedulingConfiguration::class,
    CurationCoreConfiguration::class,
    CurationWebConfiguration::class,
    MessagingConfiguration::class,
)
class ApiApplication {

    /**
     * 프로세스가 호스팅하는 모든 컨텍스트가 공유하는 시계입니다.
     * PostgreSQL 타임스탬프 정밀도와 일치하도록 마이크로초 단위로 절삭해 저장 전후 시각 차이를 방지합니다.
     */
    @Bean
    fun clock(): Clock = Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000))
}

fun main(args: Array<String>) {
    runApplication<ApiApplication>(*args)
}
