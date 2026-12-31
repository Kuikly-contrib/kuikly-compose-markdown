package com.tencent.kuiklybase.markdown

import com.tencent.kuikly.compose.ui.text.AnnotatedString
import com.tencent.kuikly.compose.ui.text.LinkAnnotation
import com.tencent.kuikly.compose.ui.text.SpanStyle
import com.tencent.kuikly.compose.ui.text.TextLinkStyles
import com.tencent.kuikly.compose.ui.text.buildAnnotatedString
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.text.style.TextDecoration
import com.tencent.kuiklybase.markdown.annotator.AnnotatorSettings
import com.tencent.kuiklybase.markdown.annotator.buildMarkdownAnnotatedString
import com.tencent.kuiklybase.markdown.compose.elements.ColumnSizing
import com.tencent.kuiklybase.markdown.compose.elements.extractCodeFenceBody
import com.tencent.kuiklybase.markdown.compose.elements.resolveColumnWidths
import com.tencent.kuiklybase.markdown.model.DefaultMarkdownAnnotator
import com.tencent.kuiklybase.markdown.model.DefaultMarkdownAnnotatorConfig
import com.tencent.kuiklybase.markdown.model.Input
import com.tencent.kuiklybase.markdown.model.MarkdownState
import com.tencent.kuiklybase.markdown.model.ReferenceLinkHandler
import com.tencent.kuiklybase.markdown.model.ReferenceLinkHandlerImpl
import com.tencent.kuiklybase.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import com.tencent.kuiklybase.markdown.utils.findChildOfTypeRecursive
import com.tencent.kuiklybase.markdown.utils.resolveImageLink
import kotlinx.coroutines.runBlocking
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MarkdownBugfixRegressionTest {
    private val flavour = GFMFlavourDescriptor()

    private fun settings(handler: ReferenceLinkHandler? = null) = object : AnnotatorSettings {
        override val linkTextSpanStyle: TextLinkStyles = TextLinkStyles()
        override val codeSpanStyle: SpanStyle = SpanStyle()
        override val annotator = DefaultMarkdownAnnotator(null, null, DefaultMarkdownAnnotatorConfig())
        override val referenceLinkHandler = handler
        override val linkInteractionListener = null
    }

    private fun parseState(markdown: String): MarkdownState = runBlocking {
        val handler = ReferenceLinkHandlerImpl()
        val state = MarkdownState(
            Input(
                content = "",
                shareModel = false,
                lookupLinks = true,
                flavour = flavour,
                parser = MarkdownParser(flavour, cancellationToken = CancellationToken.NonCancellable),
                referenceLinkHandler = handler,
            )
        )
        state.parse(markdown, immediate = true)
        state
    }

    private fun renderParagraph(markdown: String, handler: ReferenceLinkHandler? = null): AnnotatedString {
        val tree = MarkdownParser(flavour, cancellationToken = CancellationToken.NonCancellable)
            .buildMarkdownTreeFromString(markdown as CharSequence)
        val paragraph = tree.children.first { it.type == MarkdownElementTypes.PARAGRAPH }
        return buildAnnotatedString {
            buildMarkdownAnnotatedString(markdown, paragraph, settings(handler))
        }
    }

    // 1. Reference-style images
    @Test
    fun `reference style image resolves destination from link definitions`() {
        val markdown = "![营收][chart]\n\n[chart]: https://example.com/report.png"
        val state = parseState(markdown)
        val imageNode = state.blocks.firstNotNullOf { it.findChildOfTypeRecursive(MarkdownElementTypes.IMAGE) }

        assertEquals(
            "https://example.com/report.png",
            imageNode.resolveImageLink(state.getContent(), state.referenceLinkHandler),
        )

        val rendered = buildAnnotatedString {
            buildMarkdownAnnotatedString(
                state.getContent(),
                state.blocks.first(),
                settings(state.referenceLinkHandler),
            )
        }
        val imageAnn = rendered.getStringAnnotations(0, rendered.length)
            .firstOrNull { it.item == MARKDOWN_TAG_IMAGE_URL }
        assertTrue(imageAnn != null, "Expected inline image annotation for reference image")
        assertEquals("https://example.com/report.png", rendered.text.substring(imageAnn.start, imageAnn.end))
    }

    @Test
    fun `reference style image supports shortcut syntax and case insensitive labels`() {
        val markdown = "![CHART]\n\n[chart]: https://example.com/chart.png"
        val state = parseState(markdown)
        val imageNode = state.blocks.firstNotNullOf { it.findChildOfTypeRecursive(MarkdownElementTypes.IMAGE) }

        assertEquals(
            "https://example.com/chart.png",
            imageNode.resolveImageLink(state.getContent(), state.referenceLinkHandler),
        )
    }

    // 2. Reference link conflicts
    @Test
    fun `inline links do not overwrite or conflict with reference link definitions`() {
        val markdown = """
            [doc](https://inline.example.com) and [doc]

            [doc]: https://reference.example.com
        """.trimIndent()
        val state = parseState(markdown)
        assertEquals("https://reference.example.com", state.referenceLinkHandler.find("[doc]"))

        val rendered = buildAnnotatedString {
            buildMarkdownAnnotatedString(
                state.getContent(),
                state.blocks.first { it.type == MarkdownElementTypes.PARAGRAPH },
                settings(state.referenceLinkHandler),
            )
        }
        val links = rendered.getLinkAnnotations(0, rendered.length)
        assertEquals(2, links.size)
        assertEquals("https://inline.example.com", assertIs<LinkAnnotation.Url>(links[0].item).url)
        assertEquals("https://reference.example.com", assertIs<LinkAnnotation.Url>(links[1].item).url)
    }

    @Test
    fun `inline link does not turn undefined short reference into a link`() {
        val markdown = "[foo](https://inline.example.com) and [foo]"
        val state = parseState(markdown)

        val rendered = buildAnnotatedString {
            buildMarkdownAnnotatedString(
                state.getContent(),
                state.blocks.first { it.type == MarkdownElementTypes.PARAGRAPH },
                settings(state.referenceLinkHandler),
            )
        }
        assertEquals("foo and [foo]", rendered.text)
        val links = rendered.getLinkAnnotations(0, rendered.length)
        assertEquals(1, links.size)
        assertEquals("https://inline.example.com", assertIs<LinkAnnotation.Url>(links[0].item).url)
    }

    // 3. CRLF line endings
    @Test
    fun `crlf and bare cr tables parse into GFM table nodes`() {
        val crlfTable = "| 指标 | 数值 |\r\n| --- | --- |\r\n| 营收 | 100亿 |\r\n"
        val crlfState = parseState(crlfTable)
        val tableNode = crlfState.blocks.firstOrNull { it.type == GFMElementTypes.TABLE }
        assertTrue(tableNode != null, "Expected CRLF table to parse as GFM TABLE")
        assertTrue(tableNode.children.any { it.type == GFMElementTypes.HEADER })
        assertTrue(tableNode.children.any { it.type == GFMElementTypes.ROW })

        val crTable = "| A | B |\r| --- | --- |\r| 1 | 2 |\r"
        val crState = parseState(crTable)
        assertTrue(crState.blocks.any { it.type == GFMElementTypes.TABLE })
    }

    // 4 & 5. Unclosed and empty code fences
    @Test
    fun `unclosed code fence preserves last line`() {
        val withLang = "```kotlin\nval a = 1\nval b = 2"
        val withLangState = parseState(withLang)
        val withLangNode = withLangState.blocks.first { it.type == MarkdownElementTypes.CODE_FENCE }
        assertEquals("val a = 1\nval b = 2", extractCodeFenceBody(withLangState.getContent(), withLangNode))

        val withoutLang = "```\nline 1\nline 2"
        val withoutLangState = parseState(withoutLang)
        val withoutLangNode = withoutLangState.blocks.first { it.type == MarkdownElementTypes.CODE_FENCE }
        assertEquals("line 1\nline 2", extractCodeFenceBody(withoutLangState.getContent(), withoutLangNode))

        val withTrailingNewline = "```python\nx = 1\ny = 2\n"
        val trailingState = parseState(withTrailingNewline)
        val trailingNode = trailingState.blocks.first { it.type == MarkdownElementTypes.CODE_FENCE }
        assertEquals("x = 1\ny = 2", extractCodeFenceBody(trailingState.getContent(), trailingNode))
    }

    @Test
    fun `empty code fence renders empty body without backticks`() {
        val emptyPlain = "```\n```"
        val plainState = parseState(emptyPlain)
        val plainNode = plainState.blocks.first { it.type == MarkdownElementTypes.CODE_FENCE }
        assertEquals("", extractCodeFenceBody(plainState.getContent(), plainNode))

        val emptyWithLang = "```kotlin\n```"
        val langState = parseState(emptyWithLang)
        val langNode = langState.blocks.first { it.type == MarkdownElementTypes.CODE_FENCE }
        assertEquals("", extractCodeFenceBody(langState.getContent(), langNode))

        val emptyWithBlankLine = "```\n\n```"
        val blankState = parseState(emptyWithBlankLine)
        val blankNode = blankState.blocks.first { it.type == MarkdownElementTypes.CODE_FENCE }
        assertEquals("", extractCodeFenceBody(blankState.getContent(), blankNode))

        val unclosedEmpty = "```kotlin\n"
        val unclosedState = parseState(unclosedEmpty)
        val unclosedNode = unclosedState.blocks.first { it.type == MarkdownElementTypes.CODE_FENCE }
        assertEquals("", extractCodeFenceBody(unclosedState.getContent(), unclosedNode))
    }

    // 6. Financial range tilde vs strikethrough
    @Test
    fun `single tilde financial ranges are preserved without strikethrough`() {
        val input = "10~20 元，3%~5%，约~15%，-2.1%~+3.8%"
        val rendered = renderParagraph(input)

        assertEquals(input, rendered.text)
        assertTrue(
            rendered.spanStyles.none { it.item.textDecoration == TextDecoration.LineThrough },
            "Single tilde ranges must not produce LineThrough spans",
        )
    }

    @Test
    fun `single tilde preserves inner inline formatting while double tilde still strikes through`() {
        val mixed = "3%~5%，**同比**~10%，以及 ~~已删除~~ 与 ~~deleted~~"
        val rendered = renderParagraph(mixed)

        assertEquals("3%~5%，同比~10%，以及 已删除 与 deleted", rendered.text)
        assertTrue(rendered.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        val struckTexts = rendered.spanStyles
            .filter { it.item.textDecoration == TextDecoration.LineThrough }
            .map { rendered.text.substring(it.start, it.end) }
        assertEquals(listOf("已删除", "deleted"), struckTexts)
    }

    // 7. Wide multi-column table horizontal scrolling widths
    @Test
    fun `wide multi-column table keeps minimum column widths so horizontal scroll activates`() {
        val columns = List(8) { ColumnSizing(min = 64, max = 30_000, shrinks = true) }
        val contentWidths = IntArray(8) { 120 }
        val resolved = resolveColumnWidths(columns, contentWidths, available = 360)

        assertContentEquals(IntArray(8) { 64 }, resolved)
        assertTrue(resolved.sum() > 360, "Wide table total width must exceed viewport to scroll horizontally")
    }
}
