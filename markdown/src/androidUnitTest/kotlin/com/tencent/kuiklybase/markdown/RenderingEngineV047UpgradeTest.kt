package com.tencent.kuiklybase.markdown

import com.tencent.kuikly.compose.foundation.text.appendInlineContent
import com.tencent.kuikly.compose.ui.text.AnnotatedString
import com.tencent.kuikly.compose.ui.text.LinkAnnotation
import com.tencent.kuikly.compose.ui.text.SpanStyle
import com.tencent.kuikly.compose.ui.text.TextLinkStyles
import com.tencent.kuikly.compose.ui.text.buildAnnotatedString
import com.tencent.kuikly.compose.ui.unit.Constraints
import com.tencent.kuikly.compose.ui.unit.sp
import com.tencent.kuiklybase.markdown.annotator.AnnotatorSettings
import com.tencent.kuiklybase.markdown.annotator.buildMarkdownAnnotatedString
import com.tencent.kuiklybase.markdown.compose.elements.ColumnSizing
import com.tencent.kuiklybase.markdown.compose.elements.imageUrlOfId
import com.tencent.kuiklybase.markdown.compose.elements.isImageInlineId
import com.tencent.kuiklybase.markdown.compose.elements.keyImagesByLink
import com.tencent.kuiklybase.markdown.compose.elements.linkAt
import com.tencent.kuiklybase.markdown.compose.elements.resolveColumnWidths
import com.tencent.kuiklybase.markdown.compose.elements.withOneCharacterPlaceholders
import com.tencent.kuiklybase.markdown.model.DefaultMarkdownAnnotator
import com.tencent.kuiklybase.markdown.model.DefaultMarkdownAnnotatorConfig
import com.tencent.kuiklybase.markdown.model.MarkdownCodeHighlight
import com.tencent.kuiklybase.markdown.model.MarkdownCodeHighlightCache
import com.tencent.kuiklybase.markdown.model.MarkdownCodeHighlighter
import com.tencent.kuiklybase.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RenderingEngineV047UpgradeTest {
    private val settings = object : AnnotatorSettings {
        override val linkTextSpanStyle: TextLinkStyles = TextLinkStyles()
        override val codeSpanStyle: SpanStyle = SpanStyle()
        override val annotator = DefaultMarkdownAnnotator(null, null, DefaultMarkdownAnnotatorConfig())
        override val referenceLinkHandler = null
        override val linkInteractionListener = null
    }

    private fun renderInline(markdown: String): AnnotatedString {
        val tree = MarkdownParser(GFMFlavourDescriptor(), cancellationToken = CancellationToken.NonCancellable)
            .buildMarkdownTreeFromString(markdown as CharSequence)
        val paragraph = tree.children.first()
        return buildAnnotatedString {
            buildMarkdownAnnotatedString(markdown, paragraph, settings)
        }
    }

    @Test
    fun `inline link preserves literal nested brackets`() {
        val url = "https://example.com"
        val single = renderInline("[$url]($url)")
        val double = renderInline("[[$url]]($url)")
        val triple = renderInline("[[[$url]]]($url)")

        assertEquals(url, single.text)
        assertEquals("[$url]", double.text)
        assertEquals("[[$url]]", triple.text)
        assertEquals(url, (double.getLinkAnnotations(0, double.length).single().item as LinkAnnotation.Url).url)
        assertEquals(url, (triple.getLinkAnnotations(0, triple.length).single().item as LinkAnnotation.Url).url)
    }

    @Test
    fun `code span uses no-break spaces for padding`() {
        val rendered = renderInline("Run `git status` now.")
        assertEquals("Run \u00A0git status\u00A0 now.", rendered.text)
    }

    @Test
    fun `same image inside two different links gets distinct inline ids and links`() {
        val imageUrl = "https://example.com/badge.png"
        val markdown = "[![b]($imageUrl)](https://example.com/one) [![b]($imageUrl)](https://example.com/two)"
        val raw = renderInline(markdown)
        val keyed = raw.keyImagesByLink()

        val imageAnnotations = keyed.getStringAnnotations(0, keyed.length).filter { isImageInlineId(it.item) }
        assertEquals(2, imageAnnotations.size)
        assertNotEquals(imageAnnotations[0].item, imageAnnotations[1].item)
        assertEquals(imageUrl, imageUrlOfId(imageAnnotations[0].item))
        assertEquals(imageUrl, imageUrlOfId(imageAnnotations[1].item))

        val firstLink = assertIs<LinkAnnotation.Url>(keyed.linkAt(imageAnnotations[0].start, imageAnnotations[0].end))
        val secondLink = assertIs<LinkAnnotation.Url>(keyed.linkAt(imageAnnotations[1].start, imageAnnotations[1].end))
        assertEquals("https://example.com/one", firstLink.url)
        assertEquals("https://example.com/two", secondLink.url)
    }

    @Test
    fun `inline image placeholder covers one character and hides trailing characters`() {
        val url = "https://example.com/image.png"
        val raw = buildAnnotatedString {
            append("a ")
            appendInlineContent(MARKDOWN_TAG_IMAGE_URL, url)
            append(" b")
        }
        val keyed = raw.keyImagesByLink()
        val shown = keyed.withOneCharacterPlaceholders()

        assertEquals(raw.text, shown.text)
        val annotations = shown.getStringAnnotations(0, shown.length).filter { isImageInlineId(it.item) }
        assertEquals(listOf(2 to 3), annotations.map { it.start to it.end })
        assertEquals(url, imageUrlOfId(annotations.single().item))
        val zeroWidthSpan = shown.spanStyles.last()
        assertEquals(3, zeroWidthSpan.start)
        assertEquals(2 + url.length, zeroWidthSpan.end)
        assertEquals(0.sp, zeroWidthSpan.item.fontSize)
        assertEquals(0.sp, zeroWidthSpan.item.letterSpacing)
    }

    @Test
    fun `resolveColumnWidths supports Fixed Content and Fit modes`() {
        // Content (100), Fit (content 500, min 64), Content (80) in 400px available width
        // Fit gets remaining 400 - 100 - 80 = 220px
        val specs = listOf(
            ColumnSizing(min = 0, max = 30_000, shrinks = false),
            ColumnSizing(min = 64, max = 30_000, shrinks = true),
            ColumnSizing(min = 0, max = 30_000, shrinks = false),
        )
        val resolved = resolveColumnWidths(specs, intArrayOf(100, 500, 80), available = 400)
        assertContentEquals(intArrayOf(100, 220, 80), resolved)

        // Two Fit columns with widths 90 and 300 in 250px: widest shrinks first, narrow stays 90
        val twoFit = listOf(
            ColumnSizing(min = 64, max = 30_000, shrinks = true),
            ColumnSizing(min = 64, max = 30_000, shrinks = true),
        )
        val resolvedTwoFit = resolveColumnWidths(twoFit, intArrayOf(90, 300), available = 250)
        assertContentEquals(intArrayOf(90, 160), resolvedTwoFit)

        // Unbounded container keeps full content widths
        val unbounded = resolveColumnWidths(twoFit, intArrayOf(90, 300), available = Constraints.Infinity)
        assertContentEquals(intArrayOf(90, 300), unbounded)
    }

    @Test
    fun `code highlight cache reuses tokenized results for identical code blocks`() {
        MarkdownCodeHighlightCache.clear()
        var invocations = 0
        val countingHighlighter = MarkdownCodeHighlighter { code, _ ->
            invocations++
            listOf(MarkdownCodeHighlight(0, code.length))
        }

        val first = MarkdownCodeHighlightCache.getOrHighlight("val x = 1", "kotlin", countingHighlighter)
        val second = MarkdownCodeHighlightCache.getOrHighlight("val x = 1", "kotlin", countingHighlighter)

        assertEquals(1, invocations)
        assertEquals(first, second)
        assertTrue(first.isNotEmpty())
    }
}
