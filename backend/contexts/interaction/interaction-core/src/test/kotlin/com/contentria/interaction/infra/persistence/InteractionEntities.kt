package com.contentria.interaction.infra.persistence

import com.contentria.interaction.domain.comment.Comment
import com.contentria.interaction.domain.like.Like
import com.contentria.interaction.domain.subscription.Subscription
import org.hibernate.boot.MetadataSources

/** 컨텍스트의 모든 JPA 엔티티를 등록하며, 새 엔티티를 추가하면 두 매핑 테스트에 함께 반영됩니다. */
internal fun MetadataSources.withInteractionEntities(): MetadataSources =
    addAnnotatedClass(Subscription::class.java)
        .addAnnotatedClass(Like::class.java)
        .addAnnotatedClass(Comment::class.java)
