package com.tencent.kuiklybase.markdown.preview

internal const val ULTRA_LONG_MARKDOWN_SECTION_COUNT = 1_000

internal fun buildUltraLongMarkdown(
    sectionCount: Int = ULTRA_LONG_MARKDOWN_SECTION_COUNT,
): String = buildString(capacity = sectionCount * 1_000) {
    appendLine("# 超长 Markdown 性能验证文档")
    appendLine()
    appendLine(
        "本文档由预览页在进入用例时生成，包含 $sectionCount 个章节。" +
            "内容混合了常见块级与行内语法，用于观察首次解析耗时、首屏渲染、长距离滚动与内存占用。",
    )
    appendLine()
    appendLine("- 章节数：$sectionCount")
    appendLine("- 重点观察：加载持续时间、滚动流畅度和返回后的资源释放")
    appendLine()
    appendLine("---")
    appendLine()

    repeat(sectionCount) { zeroBasedIndex ->
        val section = zeroBasedIndex + 1
        appendLine("## 第 $section 章：长文档混合内容验证")
        appendLine()
        appendLine(
            "这是第 **$section** 个性能验证章节。长文档不仅需要快速完成语法解析，也需要在滚动过程中保持稳定的布局与组合效率。" +
                "本段包含 **粗体**、*斜体*、~~删除线~~、`inlineCode($section)` 和 " +
                "[测试链接](https://example.com/performance?section=$section)，用于覆盖常见行内节点。",
        )
        appendLine()
        appendLine(
            "当内容规模持续增长时，解析器应维持可预测的时间与空间复杂度。" +
                "这段中英文混排文本用于验证自动换行：Kuikly Compose Markdown renderer keeps scrolling smooth，" +
                "同时检查中文标点、English words、数字 $section 以及路径 `/performance/section/$section` 的边界处理。",
        )
        appendLine()
        appendLine("1. 记录章节 $section 首次进入视口时的帧耗时")
        appendLine("2. 快速滚动后检查标题、列表、表格与代码块是否完整")
        appendLine("3. 往返滚动并观察节点回收和内存曲线")
        appendLine()
        appendLine("> 性能采样点 $section：超长 Markdown 应保持内容顺序稳定，不出现重复、丢块、闪烁或滚动位置跳变。")
        appendLine()
        appendLine("| 指标 | 本章采样值 | 说明 |")
        appendLine("| :--- | ---: | :--- |")
        appendLine("| 章节编号 | $section | 用于确认长距离滚动后的内容位置 |")
        appendLine("| 累计进度 | $section / $sectionCount | 用于定位性能退化区间 |")
        appendLine("| 混合节点 | 7 | 标题、段落、样式、列表、引用、表格、代码 |")
        appendLine()
        appendLine("```kotlin")
        appendLine("val sample$section = PerformanceSample(")
        appendLine("    section = $section,")
        appendLine("    totalSections = $sectionCount,")
        appendLine("    message = \"Keep parsing and rendering predictable\",")
        appendLine(")")
        appendLine("```")
        appendLine()
        appendLine("---")
        appendLine()
    }
}

internal fun buildLongParagraphMarkdown(mixed: Boolean): String = buildString {
    appendLine(if (mixed) "# 长段落与行内内容混排" else "# 超长单段落")
    appendLine()
    repeat(8) { index ->
        append("连续中文😀与EnglishWords混排，检查窄屏换行和完整文本。".repeat(50))
        if (mixed) {
            append(" **第${index + 1}段加粗** ")
            append("\$\\frac{a_1+b^2}{\\sqrt{x}}\$")
            append(" `inlineCode()` ")
        }
    }
    if (mixed) append(" `" + "very_wide_inline_component_".repeat(24) + "`")
    append("结尾：应显示完整，可选择和复制，超宽行内代码可横向滚动。")
}

internal fun resolvePreviewMarkdown(item: PreviewItem): String = when (item.kind) {
    PreviewKind.PerformanceLong -> buildUltraLongMarkdown()
    PreviewKind.PerformanceParagraph -> buildLongParagraphMarkdown(mixed = false)
    PreviewKind.PerformanceMixedParagraph -> buildLongParagraphMarkdown(mixed = true)
    PreviewKind.CustomCards -> com.tencent.kuiklybase.markdown.demo.DEMO_CUSTOM_CARDS_MARKDOWN
    else -> item.markdown
}
