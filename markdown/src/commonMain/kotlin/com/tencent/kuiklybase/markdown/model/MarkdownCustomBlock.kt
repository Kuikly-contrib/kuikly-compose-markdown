package com.tencent.kuiklybase.markdown.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable

/**
 * Payload for a custom embedded block/card inside Markdown (e.g. ```card:order or ```metrics).
 */
@Immutable
data class MarkdownCustomBlock(
    val type: String,
    val payload: String,
    val isComplete: Boolean,
)

/**
 * Renderer for a custom embedded block inside Markdown.
 */
fun interface MarkdownCustomBlockRenderer {
    @Composable
    fun Render(block: MarkdownCustomBlock)
}

internal fun resolveMarkdownCustomBlockRenderer(
    language: String?,
    renderers: Map<String, MarkdownCustomBlockRenderer>,
): MarkdownCustomBlockRenderer? {
    val key = language?.trim().orEmpty()
    if (key.isEmpty() || renderers.isEmpty()) return null
    return renderers[key]
        ?: key.removePrefix("card:").takeIf { it != key }?.let { renderers[it] }
        ?: key.removePrefix("widget:").takeIf { it != key }?.let { renderers[it] }
}
