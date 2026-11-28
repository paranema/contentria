package com.contentria.member.domain.account

/**
 * 도메인 계층이 선언하고 아웃바운드 어댑터(Spring Security `PasswordEncoder`)가 구현하는 비밀번호 해시 인터페이스입니다.
 *
 * [Account]가 직접 호출하므로 애플리케이션 계층 포트가 아닌 `domain` 패키지에 위치합니다.
 * 이를 통해 비밀번호 해시를 애그리거트 밖으로 꺼내지 않고 평문 입력에 대해 일치 여부나 예외만 돌려줄 수 있습니다.
 */
interface PasswordHasher {

    fun hash(rawPassword: String): String

    fun matches(rawPassword: String, passwordHash: String): Boolean
}
