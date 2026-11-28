package com.contentria.publishing.application.service

import com.contentria.publishing.domain.category.CategoryTreeEdit
import com.contentria.publishing.domain.category.CategoryTreeEdit.Node

/**
 * 새 블로그 개설 시 함께 생성되는 초기 샘플 데이터입니다 (docs/contexts/publishing/01-rules.md, 샘플).
 * 기본 카테고리와 임시 저장 상태의 샘플 글 두 편을 제공하며, 임시 저장 상태이므로 홈페이지에는 노출되지 않습니다.
 */
internal object BlogSamples {

    val categories = CategoryTreeEdit(
        listOf(
            Node(key = "record", name = "기록"),
            Node(key = "reading", name = "독서", parentKey = "record"),
            Node(key = "daily", name = "일상"),
        ),
    )

    val posts = listOf(
        SamplePost(title = "책 한 권을 읽고 남기는 첫 기록", categoryName = "독서", resource = "/samples/reading.md"),
        SamplePost(title = "새로운 시작, 나의 공간에 오신 것을 환영합니다", categoryName = "일상", resource = "/samples/daily.md"),
    )

    class SamplePost(val title: String, val categoryName: String, resource: String) {
        val body: String = checkNotNull(BlogSamples::class.java.getResource(resource)) { "Missing sample $resource" }.readText()
    }
}
