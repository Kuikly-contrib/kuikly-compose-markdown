package com.tencent.kuiklybase.markdown.compose.elements

import com.tencent.kuikly.compose.ui.text.AnnotatedString
import com.tencent.kuikly.compose.ui.text.LinkAnnotation
import com.tencent.kuikly.compose.ui.text.SpanStyle
import com.tencent.kuikly.compose.ui.text.buildAnnotatedString
import com.tencent.kuikly.compose.ui.unit.sp

private val NoWidth = SpanStyle(fontSize = 0.sp, letterSpacing = 0.sp)

/**
 * Lets the placeholder of an inline image replace only the first character of its alternate text,
 * and gives the remaining characters zero width. The underlying text stays intact so copying and
 * accessibility still see the URL.
 *
 * On non-Android text layouts, an inline placeholder counts as one character regardless of how
 * many characters its annotation spans; shortening the placeholder annotation to 1 character keeps
 * text and link hit-testing behind the image aligned at the right offset.
 *
 * The zero-width styles are added last so link styles cannot override their zero font size.
 */
internal fun AnnotatedString.withOneCharacterPlaceholders(): AnnotatedString {
    val stringAnnotations = getStringAnnotations(0, length)
    val hidden = mutableListOf<IntRange>()
    val hasLongImage = stringAnnotations.any { range ->
        range.end - range.start > 1 && isImageInlineId(range.item)
    }
    if (!hasLongImage) return this

    return buildAnnotatedString {
        append(text)
        spanStyles.forEach { addStyle(it.item, it.start, it.end) }
        paragraphStyles.forEach { addStyle(it.item, it.start, it.end) }
        stringAnnotations.forEach { range ->
            if (range.end - range.start > 1 && isImageInlineId(range.item)) {
                hidden += (range.start + 1) until range.end
                addStringAnnotation(range.tag, range.item, range.start, range.start + 1)
            } else {
                addStringAnnotation(range.tag, range.item, range.start, range.end)
            }
        }
        getLinkAnnotations(0, length).forEach { range ->
            when (val link = range.item) {
                is LinkAnnotation.Url -> addLink(link, range.start, range.end)
                is LinkAnnotation.Clickable -> addLink(link, range.start, range.end)
            }
        }
        hidden.forEach { addStyle(NoWidth, it.first, it.last + 1) }
    }
}
