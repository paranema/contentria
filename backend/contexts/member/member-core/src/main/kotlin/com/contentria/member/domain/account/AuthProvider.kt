package com.contentria.member.domain.account

enum class AuthProvider {

    /** 이메일·비밀번호 기반 인증 수단으로, 유일하게 비밀번호 해시를 저장합니다. */
    EMAIL,

    GOOGLE;

    val usesPassword: Boolean get() = this == EMAIL
}
