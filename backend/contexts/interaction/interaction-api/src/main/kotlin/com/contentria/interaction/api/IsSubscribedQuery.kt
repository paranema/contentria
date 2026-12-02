package com.contentria.interaction.api

import java.util.UUID

/**
 * 커피챗 신청 등 구독자 전용 기능에서 특정 회원의 블로그 구독 여부를 단건으로 확인하는 공개 포트입니다.
 */
interface IsSubscribedQuery {
    fun isSubscribed(subscriberId: UUID, blogId: UUID): Boolean
}
