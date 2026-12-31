package com.tencent.kuiklybase.markdown

import com.tencent.kuiklybase.markdown.preview.markdownPreviewCategories
import com.tencent.kuiklybase.markdown.preview.previewItemCount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MarkdownPreviewCatalogTest {
    @Test
    fun catalogKeepsUniqueItemsAndNonEmptyMarkdown() {
        val groups = markdownPreviewCategories.flatMap { it.groups }
        val items = groups.flatMap { it.items }

        assertTrue(markdownPreviewCategories.isNotEmpty())
        assertTrue(markdownPreviewCategories.all { it.groups.isNotEmpty() })
        assertTrue(groups.all { it.items.isNotEmpty() })
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertEquals(178, previewItemCount())
        assertTrue(items.filter { it.markdown.isNotEmpty() || it.kind.name.startsWith("Performance") || it.kind.name == "CustomCards" || it.id == "streaming_full" }.size == items.size)
        assertTrue(items.any { it.id == "h1" })
        assertTrue(items.any { it.id == "streaming_full" })
        assertTrue(items.any { it.id == "code_render_plugin" })
        assertTrue(items.any { it.id == "demo_custom_cards" })
        assertTrue(items.first { it.id == "superscript" }.note != null)
        assertTrue(items.first { it.id == "wiki_basic" }.note != null)
        assertTrue(items.first { it.id == "ruby_japanese" }.note != null)
    }
}
