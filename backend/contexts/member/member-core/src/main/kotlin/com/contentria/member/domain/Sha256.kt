package com.contentria.member.domain

import java.security.MessageDigest

/** 인증 코드나 리프레시 토큰처럼 추후 비교 목적으로만 저장하는 값을 16진수 SHA-256 해시로 변환합니다. */
internal object Sha256 {
    fun hex(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
