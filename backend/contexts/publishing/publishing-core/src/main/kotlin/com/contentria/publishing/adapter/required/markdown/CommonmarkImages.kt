package com.contentria.publishing.adapter.required.markdown

import com.contentria.publishing.application.required.MarkdownImages
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Image
import org.commonmark.parser.Parser
import org.springframework.stereotype.Component

/**
 * CommonMark 구문 트리에서 `![alt](url)` 및 참조 이미지 노드의 주소만 추출합니다.
 * 코드 블록 안의 텍스트나 원시 HTML `<img>` 태그는 이미지로 취급하지 않습니다.
 */
@Component
class CommonmarkImages : MarkdownImages {

    private val parser = Parser.builder().extensions(listOf(TablesExtension.create(), StrikethroughExtension.create())).build()

    override fun urlsIn(markdown: String): List<String> {
        val urls = mutableListOf<String>()
        parser.parse(markdown).accept(object : AbstractVisitor() {
            override fun visit(image: Image) {
                image.destination?.takeIf { it.isNotBlank() }?.let(urls::add)
                visitChildren(image)
            }
        })
        return urls
    }
}
