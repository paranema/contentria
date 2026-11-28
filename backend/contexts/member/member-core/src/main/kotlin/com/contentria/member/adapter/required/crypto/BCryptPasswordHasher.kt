package com.contentria.member.adapter.required.crypto

import com.contentria.member.domain.account.PasswordHasher
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component

/** BCrypt 기반 비밀번호 해시 구현체입니다 (`docs/conventions/security.md`, 비밀번호). */
@Component
class BCryptPasswordHasher : PasswordHasher {

    private val encoder = BCryptPasswordEncoder()

    override fun hash(rawPassword: String): String = encoder.encode(rawPassword)!!

    override fun matches(rawPassword: String, passwordHash: String): Boolean =
        encoder.matches(rawPassword, passwordHash)
}
