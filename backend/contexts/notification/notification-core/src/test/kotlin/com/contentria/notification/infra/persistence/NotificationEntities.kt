package com.contentria.notification.infra.persistence

import com.contentria.notification.domain.notification.Notification
import com.contentria.notification.domain.push.PushToken
import org.hibernate.boot.MetadataSources

/** 컨텍스트의 모든 JPA 엔티티를 등록하며, 새 엔티티를 추가하면 두 매핑 테스트에 함께 반영됩니다. */
internal fun MetadataSources.withNotificationEntities(): MetadataSources =
    addAnnotatedClass(Notification::class.java)
        .addAnnotatedClass(PushToken::class.java)
