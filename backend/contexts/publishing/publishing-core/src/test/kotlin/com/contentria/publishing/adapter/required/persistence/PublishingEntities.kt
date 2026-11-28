package com.contentria.publishing.adapter.required.persistence

import com.contentria.publishing.domain.blog.Blog
import com.contentria.publishing.domain.category.Category
import com.contentria.publishing.domain.category.CategoryTree
import com.contentria.publishing.domain.post.Post
import com.contentria.publishing.domain.post.PostSlug
import org.hibernate.boot.MetadataSources

/** 컨텍스트의 모든 JPA 엔티티를 등록합니다. 여기에 추가된 엔티티는 두 매핑 테스트에 자동으로 반영됩니다. */
internal fun MetadataSources.withPublishingEntities(): MetadataSources =
    addAnnotatedClass(Blog::class.java)
        .addAnnotatedClass(CategoryTree::class.java)
        .addAnnotatedClass(Category::class.java)
        .addAnnotatedClass(Post::class.java)
        .addAnnotatedClass(PostSlug::class.java)
