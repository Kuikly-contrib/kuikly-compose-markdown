package com.tencent.kuiklybase.markdown.compose.elements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.text.AnnotatedString
import com.tencent.kuikly.compose.ui.text.LinkAnnotation
import com.tencent.kuikly.compose.ui.text.buildAnnotatedString
import com.tencent.kuiklybase.markdown.annotator.LocalUriHandler
import com.tencent.kuiklybase.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import kotlinx.coroutines.launch

internal const val IMAGE_ID_PREFIX = "${MARKDOWN_TAG_IMAGE_URL}_"

/** Separates the URL of an image from the number of its enclosing link in an inline content id. */
private const val LINK_SEPARATOR = '\u0000'

internal fun isImageInlineId(id: String): Boolean =
    id == MARKDOWN_TAG_IMAGE_URL || id.startsWith(IMAGE_ID_PREFIX)

/** Returns true when this [AnnotatedString] contains any inline image placeholder annotations. */
internal fun AnnotatedString.hasInlineImages(): Boolean =
    getStringAnnotations(0, length).any { isImageInlineId(it.item) }

/** The link covering the text range [start]..[end], if any. */
internal fun AnnotatedString.linkAt(start: Int, end: Int): LinkAnnotation? =
    getLinkAnnotations(start, end).firstOrNull()?.item

/**
 * Assigns each inline image occurrence a unique inline content id carrying its URL and, when
 * enclosed in a [LinkAnnotation], its link index. That way:
 * 1. The URL survives [withOneCharacterPlaceholders] shortening the placeholder text to 1 char.
 * 2. The same image inside two different links gets two distinct inline content entries so each
 *    opens its own link.
 */
internal fun AnnotatedString.keyImagesByLink(): AnnotatedString {
    val stringAnnotations = getStringAnnotations(0, length)
    if (stringAnnotations.none { isImageInlineId(it.item) }) return this
    val links = getLinkAnnotations(0, length)
    return buildAnnotatedString {
        append(text)
        spanStyles.forEach { addStyle(it.item, it.start, it.end) }
        paragraphStyles.forEach { addStyle(it.item, it.start, it.end) }
        stringAnnotations.forEach { range ->
            val mappedItem = if (isImageInlineId(range.item)) {
                val url = if (range.item.startsWith(IMAGE_ID_PREFIX)) {
                    imageUrlOfId(range.item)
                } else {
                    text.substring(range.start, range.end)
                }
                val linkIndex = links.indexOfFirst { it.start < range.end && range.start < it.end }
                if (linkIndex >= 0) "$IMAGE_ID_PREFIX$url$LINK_SEPARATOR$linkIndex" else "$IMAGE_ID_PREFIX$url"
            } else {
                range.item
            }
            addStringAnnotation(range.tag, mappedItem, range.start, range.end)
        }
        links.forEach { range ->
            when (val link = range.item) {
                is LinkAnnotation.Url -> addLink(link, range.start, range.end)
                is LinkAnnotation.Clickable -> addLink(link, range.start, range.end)
            }
        }
    }
}

/** Extracts the image URL from an inline content id produced by [keyImagesByLink]. */
internal fun imageUrlOfId(id: String): String =
    id.removePrefix(IMAGE_ID_PREFIX).substringBefore(LINK_SEPARATOR)

@Composable
internal fun rememberLinkOpener(link: LinkAnnotation): () -> Unit {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    return {
        val listener = link.linkInteractionListener
        if (listener != null) {
            listener.onClick(link)
        } else if (link is LinkAnnotation.Url) {
            scope.launch {
                try {
                    uriHandler.openUri(link.url)
                } catch (_: IllegalArgumentException) {
                    // Nothing can open this URL.
                }
            }
        }
    }
}

/**
 * Wraps an inline image when it is part of a Markdown link (`[![alt](img)](url)`), opening the
 * enclosing link on click instead of triggering the image preview.
 */
@Composable
internal fun LinkedInlineImage(
    link: LinkAnnotation?,
    image: @Composable () -> Unit,
) {
    if (link == null) {
        image()
        return
    }
    val open = rememberLinkOpener(link)
    Box(modifier = Modifier.clickable(onClick = open)) {
        image()
    }
}
