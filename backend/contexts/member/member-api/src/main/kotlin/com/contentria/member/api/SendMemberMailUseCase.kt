package com.contentria.member.api

import java.util.UUID

/**
 * 타 컨텍스트에 회원의 비공개 이메일 주소를 노출하지 않고 활성 계정(`ACTIVE`) 수신자에게 안내 이메일을 발송하는 공개 포트입니다.
 */
interface SendMemberMailUseCase {
    fun sendIfActive(recipientAccountId: UUID, mail: MemberMailMessage)
}

data class MemberMailMessage(
    val category: String,
    val subject: String,
    val preheader: String,
    val heading: String,
    val paragraphs: List<String>,
    val quoteBox: String? = null,
    val actionLabel: String? = null,
    val actionUrl: String? = null,
    val footerNotice: String,
)
