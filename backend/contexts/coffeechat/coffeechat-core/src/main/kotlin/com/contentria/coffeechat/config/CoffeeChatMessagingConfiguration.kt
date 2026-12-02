package com.contentria.coffeechat.config

import com.contentria.coffeechat.adapter.provided.messaging.CoffeeChatInbox
import com.contentria.coffeechat.domain.CoffeeChatSchema
import com.contentria.platform.messaging.Inbox
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock

/** coffeechat 컨텍스트의 이벤트 소비자와 전용 인박스를 등록하며, apps/api에서 로드됩니다. */
@Configuration(proxyBeanMethods = false)
@ComponentScan("com.contentria.coffeechat.adapter.provided.messaging")
class CoffeeChatMessagingConfiguration {

    @Bean(CoffeeChatInbox.BEAN)
    fun coffeeChatInbox(jdbc: JdbcTemplate, transactions: TransactionTemplate, clock: Clock) =
        Inbox(jdbc, transactions, CoffeeChatSchema.NAME, clock)
}
