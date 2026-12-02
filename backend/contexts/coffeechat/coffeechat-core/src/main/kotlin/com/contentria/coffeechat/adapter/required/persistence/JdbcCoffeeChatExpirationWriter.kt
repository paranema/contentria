package com.contentria.coffeechat.adapter.required.persistence

import com.contentria.coffeechat.application.required.CoffeeChatExpirationWriter
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.sql.Timestamp
import java.time.Instant

/** 만료 시각이 지난 대기(`PENDING`) 세션을 단일 UPDATE 쿼리로 일괄 만료(`EXPIRED`) 처리합니다. */
@Component
class JdbcCoffeeChatExpirationWriter(private val jdbc: JdbcTemplate) : CoffeeChatExpirationWriter {

    override fun expirePendingBefore(now: Instant): Int {
        val ts = Timestamp.from(now)
        return jdbc.update(
            "UPDATE coffeechat.sessions SET status = 'EXPIRED', closed_at = ?, updated_at = ? " +
                "WHERE status = 'PENDING' AND expires_at <= ?",
            ts, ts, ts,
        )
    }
}
