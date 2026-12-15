package com.tencent.kuiklybase.markdown

import com.tencent.kuiklybase.markdown.model.MarkdownCustomBlockRenderer
import com.tencent.kuiklybase.markdown.model.resolveMarkdownCustomBlockRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MarkdownCustomBlockTest {
    @Test
    fun resolvesDirectAndPrefixedCustomBlockRenderers() {
        val metrics = MarkdownCustomBlockRenderer { }
        val order = MarkdownCustomBlockRenderer { }
        val renderers = mapOf(
            "metrics" to metrics,
            "order" to order,
        )

        assertEquals(metrics, resolveMarkdownCustomBlockRenderer("metrics", renderers))
        assertEquals(metrics, resolveMarkdownCustomBlockRenderer("card:metrics", renderers))
        assertEquals(order, resolveMarkdownCustomBlockRenderer("widget:order", renderers))
        assertNull(resolveMarkdownCustomBlockRenderer("kotlin", renderers))
        assertNull(resolveMarkdownCustomBlockRenderer(null, renderers))
    }
}
