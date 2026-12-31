package com.tencent.kuiklybase.markdown

import com.tencent.kuiklybase.markdown.coverage.CoverageStatus
import com.tencent.kuiklybase.markdown.coverage.coverageChapters
import com.tencent.kuiklybase.markdown.coverage.coverageItemCount
import com.tencent.kuiklybase.markdown.coverage.coverageItems
import com.tencent.kuiklybase.markdown.coverage.coverageStatusCount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MarkdownCoverageCatalogTest {
    @Test
    fun catalogCoversAnalysisChaptersWithUniqueItems() {
        val items = coverageItems()

        assertEquals(24, coverageChapters.size)
        assertEquals(439, coverageItemCount())
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertTrue(coverageChapters.all { it.items.isNotEmpty() })
        assertTrue(items.all { it.title.isNotEmpty() && it.note.isNotEmpty() })
        assertTrue(coverageStatusCount(CoverageStatus.Missing) > 0)
        assertTrue(coverageStatusCount(CoverageStatus.Partial) > 0)
        assertTrue(coverageStatusCount(CoverageStatus.Supported) > 0)
        assertTrue(items.any { it.id == "c01_15" && it.status == CoverageStatus.Missing })
        assertTrue(items.any { it.id == "c10_22" && it.status == CoverageStatus.Supported })
        assertTrue(items.any { it.id == "c19_11" && it.status == CoverageStatus.Supported })
        assertTrue(items.any { it.id == "c19_13" && it.status == CoverageStatus.Missing })
    }
}
