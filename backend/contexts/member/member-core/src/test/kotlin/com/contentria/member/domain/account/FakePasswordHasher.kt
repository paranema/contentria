package com.contentria.member.domain.account

/**
 * BCrypt 결과값 대신 애그리거트 동작 자체를 검증하기 위한 테스트 전용 결정론적 해시 대역입니다.
 * 테스트 밖에서는 절대 사용하지 않습니다.
 */
class FakePasswordHasher : PasswordHasher {

    override fun hash(rawPassword: String): String = "hashed:$rawPassword"

    override fun matches(rawPassword: String, passwordHash: String): Boolean =
        passwordHash == hash(rawPassword)
}
