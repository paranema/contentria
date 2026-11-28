package com.contentria.interaction.config

import com.contentria.interaction.domain.InteractionSchema
import com.contentria.interaction.presentation.messaging.InteractionInbox
import com.contentria.platform.messaging.Inbox
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock

/** interaction 컨텍스트의 이벤트 소비자와 전용 인박스를 등록하며, apps/api에서 로드됩니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.interaction.presentation.messaging")
class InteractionMessagingConfiguration {

    @Bean(InteractionInbox.BEAN)
    fun interactionInbox(jdbc: JdbcTemplate, transactions: TransactionTemplate, clock: Clock) =
        Inbox(jdbc, transactions, InteractionSchema.NAME, clock)
}
