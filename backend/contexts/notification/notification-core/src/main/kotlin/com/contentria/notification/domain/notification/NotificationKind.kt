package com.contentria.notification.domain.notification

/** 알림의 종류를 나타냅니다 (docs/contexts/notification/01-rules.md, 알림 종류). */
enum class NotificationKind {

    /** 구독 중인 블로그에 새 글이 발행되었음을 알립니다. */
    NEW_POST,

    /** 수신자의 게시글에 댓글이나 답글이 달렸음을 알립니다. */
    COMMENT_ON_POST,

    /** 수신자의 댓글에 답글이 달렸음을 알립니다. */
    REPLY_TO_COMMENT,

    /** 수신자가 운영하는 블로그에 새 커피챗 신청이 도착했음을 알립니다. */
    COFFEE_CHAT_REQUESTED,

    /** 수신자가 신청한 커피챗을 블로거가 수락했음을 알립니다. */
    COFFEE_CHAT_ACCEPTED,

    /** 수신자가 신청한 커피챗을 블로거가 거절했음을 알립니다. */
    COFFEE_CHAT_DECLINED,
}
