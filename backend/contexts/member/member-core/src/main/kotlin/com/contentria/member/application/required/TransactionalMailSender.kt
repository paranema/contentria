package com.contentria.member.application.required

import com.contentria.member.api.MemberMailMessage

/** 회원 계정 이메일 주소로 일반 트랜잭션 안내 메일을 전송하는 아웃바운드 포트입니다. */
interface TransactionalMailSender {
    fun send(email: String, mail: MemberMailMessage)
}
