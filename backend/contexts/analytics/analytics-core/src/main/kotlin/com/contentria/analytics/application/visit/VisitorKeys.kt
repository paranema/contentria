package com.contentria.analytics.application.visit

import java.time.LocalDate
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * 하루 동안만 독자를 식별하기 위한 익명 방문자 키 생성기입니다 (docs/contexts/analytics/01-rules.md, IP를 남기지 않는다).
 * 날짜, IP, User-Agent를 조합해 HMAC-SHA256 해시를 생성하므로 비밀 키 없이는 IP를 복원할 수 없고, 날짜가 바뀌면 동일 독자도 다른 키를 갖습니다.
 */
class VisitorKeys(secret: String) {

    private val key = SecretKeySpec(secret.toByteArray(), ALGORITHM)

    init {
        require(secret.length >= MIN_SECRET_LENGTH) { "The visitor key secret is at least $MIN_SECRET_LENGTH characters" }
    }

    fun of(day: LocalDate, ip: String, userAgent: String?): String {
        val mac = Mac.getInstance(ALGORITHM).apply { init(key) }
        // 입력값 내부에 포함될 수 없는 구분자를 사용하여 경계 이동에 따른 해시 충돌("a|b"+"c" == "a"+"b|c")을 방지합니다.
        val input = "$day\u0000$ip\u0000${userAgent.orEmpty()}"
        return mac.doFinal(input.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val ALGORITHM = "HmacSHA256"
        const val MIN_SECRET_LENGTH = 32
    }
}
