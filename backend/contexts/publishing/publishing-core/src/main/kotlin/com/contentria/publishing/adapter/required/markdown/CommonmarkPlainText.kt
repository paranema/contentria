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

    /** 요약문은 한 줄 텍스트로 다루므로 콜아웃 지시자 구문을 걷어 내고 줄바꿈과 연속 공백을 단일 공백으로 치환합니다. */
    override fun of(markdown: String): String {
        val normalized = unwrapAdmonitionDirectives(markdown)
        return TextCollector().also { parser.parse(normalized).accept(it) }.text.replace(WHITESPACE, " ").trim()
    }

    /**
     * 에디터가 저장하는 `remark-directive` 콜아웃(`:::note`, `:::tip`, `:::danger` 등)은 CommonMark 표준 문법이 아니므로
     * 파싱 전에 여닫는 펜스 줄을 벗겨 내부 마크다운만 남깁니다. 코드 블록 펜스(``` · ~~~) 내부는 건드리지 않습니다.
     */
    private fun unwrapAdmonitionDirectives(markdown: String): String {
        if (!markdown.contains(":::")) return markdown

        val out = StringBuilder(markdown.length)
        var codeFenceMarker: Char? = null
        var codeFenceLength = 0

        for (line in markdown.lineSequence()) {
            val trimmed = line.trimStart()
            val fenceMatch = CODE_FENCE_LINE.matchEntire(trimmed)
            if (fenceMatch != null) {
                val marker = fenceMatch.groupValues[1][0]
                val length = fenceMatch.groupValues[1].length
                if (codeFenceMarker == null) {
                    codeFenceMarker = marker
                    codeFenceLength = length
                } else if (codeFenceMarker == marker && length >= codeFenceLength && fenceMatch.groupValues[2].isBlank()) {
                    codeFenceMarker = null
                    codeFenceLength = 0
                }
                out.append(line).append('\n')
                continue
            }

            if (codeFenceMarker != null) {
                out.append(line).append('\n')
                continue
            }

            val openMatch = ADMONITION_OPEN_LINE.matchEntire(trimmed)
            if (openMatch != null) {
                val label = openMatch.groupValues[1].trim()
                val inlineBody = openMatch.groupValues[2].trim()
                if (label.isNotEmpty()) out.append(label).append('\n')
                if (inlineBody.isNotEmpty()) out.append(inlineBody).append('\n')
                out.append('\n')
                continue
            }

            if (ADMONITION_CLOSE_LINE.matches(trimmed)) {
                out.append('\n')
                continue
            }

            out.append(line.replace(TRAILING_DIRECTIVE_CLOSE, "")).append('\n')
        }

        return out.toString()
    }

    private class TextCollector : AbstractVisitor() {
        private val out = StringBuilder()
        val text: String get() = out.toString()

        override fun visit(text: Text) {
            out.append(stripInlineAdmonitionDirectives(text.literal))
        }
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

        private fun stripInlineAdmonitionDirectives(literal: String): String {
            if (!literal.contains(":::")) return literal
            return literal
                .replace(INLINE_ADMONITION_OPEN) { match ->
                    val label = match.groupValues[1].trim()
                    if (label.isNotEmpty()) "$label " else " "
                }
                .replace(INLINE_DIRECTIVE_CLOSE, " ")
        }
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
        val CODE_FENCE_LINE = Regex("^(`{3,}|~{3,})(.*)$")
        val ADMONITION_OPEN_LINE = Regex(
            "^:{3,}\\s*(?:note|tip|info|caution|warning|danger)\\b(?:\\[([^\\]]*)])?(?:\\{[^}]*})?\\s*(.*?)\\s*(?:::{3,}\\s*)?$",
            RegexOption.IGNORE_CASE,
        )
        val ADMONITION_CLOSE_LINE = Regex("^:{3,}\\s*$")
        val TRAILING_DIRECTIVE_CLOSE = Regex("\\s+:{3,}\\s*$")
        val INLINE_ADMONITION_OPEN = Regex(
            ":{3,}\\s*(?:note|tip|info|caution|warning|danger)\\b(?:\\[([^\\]]*)])?(?:\\{[^}]*})?",
            RegexOption.IGNORE_CASE,
        )
        val INLINE_DIRECTIVE_CLOSE = Regex("(?<=\\s|^):{3,}(?=\\s|$)")
    }
}
