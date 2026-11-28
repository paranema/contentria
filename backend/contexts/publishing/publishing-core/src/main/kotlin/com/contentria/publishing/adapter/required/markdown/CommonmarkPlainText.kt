package com.contentria.publishing.adapter.required.markdown

import com.contentria.publishing.application.required.MarkdownPlainText
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Code
import org.commonmark.node.CustomBlock
import org.commonmark.node.CustomNode
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.Text
import org.commonmark.parser.Parser
import org.springframework.stereotype.Component

/**
 * CommonMark 구문 트리에서 독자에게 실제로 보이는 일반 텍스트만 수집합니다.
 *
 * CommonMark 기본 `TextContentRenderer`는 링크 주소를 노출하거나 취소선을 `/text/`로 감싸 요약문을 오염시키므로 사용하지 않습니다.
 * 링크 주소, 이미지, 코드 블록, 원시 HTML은 제외하고 링크의 표시 텍스트만 유지합니다.
 */
@Component
class CommonmarkPlainText : MarkdownPlainText {

    private val parser = Parser.builder().extensions(listOf(TablesExtension.create(), StrikethroughExtension.create())).build()

    /** 요약문은 한 줄 텍스트로 다루므로 줄바꿈과 연속 공백을 단일 공백으로 치환합니다. */
    override fun of(markdown: String): String =
        TextCollector().also { parser.parse(markdown).accept(it) }.text.replace(WHITESPACE, " ").trim()

    private class TextCollector : AbstractVisitor() {
        private val out = StringBuilder()
        val text: String get() = out.toString()

        override fun visit(text: Text) { out.append(text.literal) }
        override fun visit(code: Code) { out.append(code.literal) }
        override fun visit(softLineBreak: SoftLineBreak) { out.append(' ') }
        override fun visit(hardLineBreak: HardLineBreak) { out.append(' ') }

        // 이전 블록의 마지막 단어와 다음 블록의 첫 단어가 붙지 않도록 블록 끝에 공백을 추가합니다.
        override fun visit(paragraph: Paragraph) { visitChildren(paragraph); out.append(' ') }
        override fun visit(heading: Heading) { visitChildren(heading); out.append(' ') }
        override fun visit(customBlock: CustomBlock) { visitChildren(customBlock); out.append(' ') }
        override fun visit(customNode: CustomNode) { visitChildren(customNode); out.append(' ') }

        // 이미지 대체 텍스트, 코드 블록, 원시 HTML은 본문 산문이 아니므로 제외합니다.
        override fun visit(image: Image) = Unit
        override fun visit(fencedCodeBlock: FencedCodeBlock) = Unit
        override fun visit(indentedCodeBlock: IndentedCodeBlock) = Unit
        override fun visit(htmlBlock: HtmlBlock) = Unit
        override fun visit(htmlInline: HtmlInline) = Unit
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}
