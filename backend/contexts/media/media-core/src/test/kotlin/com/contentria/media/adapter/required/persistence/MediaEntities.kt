package com.contentria.media.adapter.required.persistence

import com.contentria.media.domain.image.Media
import com.contentria.media.domain.video.Video
import org.hibernate.boot.MetadataSources

/** 미디어 컨텍스트의 모든 JPA 엔티티를 등록하며, 새 엔티티를 추가하면 두 매핑 테스트에 함께 반영됩니다. */
internal fun MetadataSources.withMediaEntities(): MetadataSources =
    addAnnotatedClass(Media::class.java)
        .addAnnotatedClass(Video::class.java)
