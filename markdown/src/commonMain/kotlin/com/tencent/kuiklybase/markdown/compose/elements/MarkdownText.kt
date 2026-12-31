package com.tencent.kuiklybase.markdown.compose.elements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.foundation.Image
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.text.InlineTextContent
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.layout.onSizeChanged
import com.tencent.kuikly.compose.ui.platform.LocalDensity
import com.tencent.kuikly.compose.ui.text.AnnotatedString
import com.tencent.kuikly.compose.ui.text.LinkAnnotation
import com.tencent.kuikly.compose.ui.text.Placeholder
import com.tencent.kuikly.compose.ui.text.TextLayoutResult
import com.tencent.kuikly.compose.ui.text.TextStyle
import com.tencent.kuikly.compose.ui.text.buildAnnotatedString
import com.tencent.kuikly.compose.ui.text.style.TextOverflow
import com.tencent.kuikly.compose.ui.unit.sp
import com.tencent.kuikly.core.base.Size
import com.tencent.kuiklybase.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import com.tencent.kuiklybase.markdown.annotator.AnnotatorSettings
import com.tencent.kuiklybase.markdown.annotator.annotatorSettings
import com.tencent.kuiklybase.markdown.annotator.cachedMarkdownAnnotatedString
import com.tencent.kuiklybase.markdown.compose.LocalImageLinkHandler
import com.tencent.kuiklybase.markdown.compose.LocalImageTransformer
import com.tencent.kuiklybase.markdown.compose.LocalMarkdownAnimations
import com.tencent.kuiklybase.markdown.compose.LocalMarkdownColors
import com.tencent.kuiklybase.markdown.compose.LocalMarkdownExtendedSpans
import com.tencent.kuiklybase.markdown.compose.LocalMarkdownTypography
import com.tencent.kuiklybase.markdown.compose.elements.material.MarkdownBasicText
import com.tencent.kuiklybase.markdown.compose.extendedspans.ExtendedSpans
import com.tencent.kuiklybase.markdown.compose.extendedspans.drawBehind
import com.tencent.kuiklybase.markdown.model.ImageTransformer
import com.tencent.kuiklybase.markdown.model.PlaceholderConfig
import com.tencent.kuiklybase.markdown.model.rememberMarkdownImageState
import org.intellij.markdown.IElementType
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.findChildOfType


@Composable
fun MarkdownText(
    content: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalMarkdownTypography.current.text,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
) {
    MarkdownText(AnnotatedString(content), modifier, style, annotatorSettings = annotatorSettings)
}

@Composable
fun MarkdownText(
    content: String,
    node: ASTNode,
    style: TextStyle,
    modifier: Modifier = Modifier,
    contentChildType: IElementType? = null,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
) {
    val childNode = contentChildType?.run(node::findChildOfType) ?: node
    val styledText = cachedMarkdownAnnotatedString(
        content = content,
        textNode = childNode,
        style = style,
        annotatorSettings = annotatorSettings,
    )

    MarkdownText(styledText, modifier = modifier, style = style, annotatorSettings = annotatorSettings)
}

@Composable
fun MarkdownText(
    content: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalMarkdownTypography.current.text,
    extendedSpans: ExtendedSpans? = LocalMarkdownExtendedSpans.current.extendedSpans?.invoke(),
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
) {
    // extend the annotated string with `extended-spans` styles if provided
    val extendedStyledText = if (extendedSpans != null) {
        remember(content, extendedSpans) {
            extendedSpans.extend(content)
        }
    } else {
        content
    }

    // forward the `onTextLayout` to `extended-spans` if provided
    val onTextLayout: ((TextLayoutResult, Color?) -> Unit)? = if (extendedSpans != null) {
        { layoutResult, color ->
            extendedSpans.onTextLayout(layoutResult, color)
        }
    } else {
        null
    }

    // call drawBehind with the `extended-spans` if provided
    val extendedModifier = if (extendedSpans != null) {
        modifier.drawBehind(extendedSpans)
    } else modifier

    MarkdownText(
        content = extendedStyledText,
        modifier = extendedModifier,
        style = style,
        onTextLayout = onTextLayout,
        annotatorSettings = annotatorSettings,
    )
}

@Composable
fun MarkdownText(
    content: AnnotatedString,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    style: TextStyle = LocalMarkdownTypography.current.text,
    onTextLayout: ((TextLayoutResult, Color?) -> Unit)?,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
) {
    MarkdownTextInternal(
        content = content,
        modifier = modifier,
        maxLines = maxLines,
        overflow = overflow,
        style = style,
        onTextLayout = onTextLayout,
        annotatorSettings = annotatorSettings,
        limitImageHeight = true,
    )
}

@Composable
internal fun MarkdownTextInternal(
    content: AnnotatedString,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    style: TextStyle = LocalMarkdownTypography.current.text,
    onTextLayout: ((TextLayoutResult, Color?) -> Unit)?,
    annotatorSettings: AnnotatorSettings = annotatorSettings(),
    limitImageHeight: Boolean = true,
) {
    val baseColor = LocalMarkdownColors.current.text
    val animations = LocalMarkdownAnimations.current
    val transformer = LocalImageTransformer.current
    val extendedInlineContent = annotatorSettings.annotator.inlineContent?.invoke()

    val hasInlineImages = remember(content) { content.hasInlineImages() }
    val hasRefMarkers = remember(content) {
        content.getStringAnnotations(0, content.text.length).any { annotation ->
            annotation.item == com.tencent.kuiklybase.markdown.utils.MARKDOWN_TAG_REF_URL
        }
    }
    if (!hasInlineImages && !hasRefMarkers && onTextLayout == null && extendedInlineContent.isNullOrEmpty()) {
        MarkdownBasicText(
            text = content,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier,
            style = style,
            inlineContent = emptyMap(),
            onTextLayout = {},
        )
        return
    }

    val keyed = remember(content, hasInlineImages) {
        if (hasInlineImages) content.keyImagesByLink() else content
    }
    val shown = remember(keyed, hasInlineImages) {
        if (hasInlineImages) keyed.withOneCharacterPlaceholders() else keyed
    }

    val layoutResult: MutableState<TextLayoutResult?> = remember { mutableStateOf(null) }
    val imageState = rememberMarkdownImageState()

    val placeholderState by remember(imageState) {
        derivedStateOf {
            transformer.placeholderConfig(
                imageState.containerSize,
                imageState.intrinsicImageSize
            )
        }
    }

    val inlineContent = mutableMapOf<String, InlineTextContent>()
    if (hasInlineImages) {
        val imageAnnotations = keyed.getStringAnnotations(0, keyed.length)
            .filter { isImageInlineId(it.item) }
            .groupBy { it.item }
        imageAnnotations.forEach { (id, occurrences) ->
            val url = imageUrlOfId(id)
            val link = keyed.linkAt(occurrences.first().start, occurrences.first().end)
            inlineContent[id] = createImageInlineTextContent(
                placeholderState = placeholderState,
                transformer = transformer,
                imageUrl = url,
                enclosingLink = link,
            )
        }
    }
    if (extendedInlineContent != null) {
        inlineContent.putAll(extendedInlineContent)
    }

    val measuredModifier = if (hasInlineImages) {
        modifier.imageContainerSize(limitHeight = limitImageHeight) { size ->
            imageState.updateContainerSize(size)
        }
    } else {
        modifier
    }

    MarkdownBasicText(
        text = shown,
        maxLines = maxLines,
        overflow = overflow,
        modifier = measuredModifier.let {
            @Suppress("DEPRECATION")
            if (hasInlineImages && placeholderState.animate) animations.animateTextSize(it) else it
        },
        style = style,
        inlineContent = inlineContent,
        onTextLayout = {
            layoutResult.value = it
            onTextLayout?.invoke(it, baseColor)
        }
    )
}

@Composable
internal fun createImageInlineTextContent(
    placeholderState: PlaceholderConfig,
    transformer: ImageTransformer,
    imageUrl: String? = null,
    enclosingLink: LinkAnnotation? = null,
): InlineTextContent {
    val density = LocalDensity.current
    val (width, height) = with(density) {
        placeholderState.size.width.toDp() to placeholderState.size.height.toDp()
    }
    var mutableHeight by remember { mutableStateOf(height) }

    val imageHandler = LocalImageLinkHandler.current
    return InlineTextContent(
        Placeholder(width = width.value.sp, height = mutableHeight.value.sp)
    ) { fallbackLink ->
        val resolvedUrl = imageUrl ?: fallbackLink
        transformer.transform(resolvedUrl, placeholderState.size)?.let { imageData ->
            imageHandler.store(imageData)

            LinkedInlineImage(link = enclosingLink) {
                val clickModifier = if (enclosingLink == null) {
                    Modifier.clickable { imageHandler.preview(imageData) }
                } else {
                    Modifier
                }
                Image(
                    modifier = clickModifier
                        .then(imageData.modifier)
                        .onSizeChanged {
                            mutableHeight = with(density) { it.height.toDp() }
                        },
                    painter = imageData.painter,
                    contentDescription = imageData.contentDescription,
                    alignment = imageData.alignment,
                    contentScale = imageData.contentScale,
                    alpha = imageData.alpha,
                    colorFilter = imageData.colorFilter
                )
            }
        }
    }
}
