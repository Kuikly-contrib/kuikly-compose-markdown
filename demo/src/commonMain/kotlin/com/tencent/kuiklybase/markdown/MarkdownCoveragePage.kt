package com.tencent.kuiklybase.markdown

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.BackHandler
import com.tencent.kuikly.compose.ComposeContainer
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.Arrangement
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.Column
import com.tencent.kuikly.compose.foundation.layout.ExperimentalLayoutApi
import com.tencent.kuikly.compose.foundation.layout.FlowRow
import com.tencent.kuikly.compose.foundation.layout.PaddingValues
import com.tencent.kuikly.compose.foundation.layout.Row
import com.tencent.kuikly.compose.foundation.layout.Spacer
import com.tencent.kuikly.compose.foundation.layout.fillMaxSize
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.foundation.layout.height
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.layout.wrapContentHeight
import com.tencent.kuikly.compose.foundation.lazy.LazyColumn
import com.tencent.kuikly.compose.foundation.lazy.LazyListState
import com.tencent.kuikly.compose.foundation.lazy.items
import com.tencent.kuikly.compose.foundation.lazy.rememberLazyListState
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.material3.Text
import com.tencent.kuikly.compose.setContent
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.platform.LocalConfiguration
import com.tencent.kuikly.compose.ui.text.TextStyle
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp
import com.tencent.kuikly.core.annotations.Page
import com.tencent.kuiklybase.markdown.annotator.LocalUriHandler
import com.tencent.kuiklybase.markdown.annotator.UriHandler
import com.tencent.kuiklybase.markdown.compose.Markdown
import com.tencent.kuiklybase.markdown.compose.StreamingMarkdownContent
import com.tencent.kuiklybase.markdown.coverage.CoverageChapter
import com.tencent.kuiklybase.markdown.coverage.CoverageItem
import com.tencent.kuiklybase.markdown.coverage.CoverageKind
import com.tencent.kuiklybase.markdown.coverage.CoverageStatus
import com.tencent.kuiklybase.markdown.coverage.coverageChapters
import com.tencent.kuiklybase.markdown.coverage.coverageItemCount
import com.tencent.kuiklybase.markdown.coverage.coverageItems
import com.tencent.kuiklybase.markdown.coverage.coverageStatusCount
import com.tencent.kuiklybase.markdown.coverage.label
import com.tencent.kuiklybase.markdown.demo.DemoImageLinkHandler
import com.tencent.kuiklybase.markdown.demo.DemoTheme
import com.tencent.kuiklybase.markdown.demo.markdownColor
import com.tencent.kuiklybase.markdown.demo.markdownTypography
import com.tencent.kuiklybase.markdown.model.markdownPadding
import com.tencent.kuiklybase.markdown.model.rememberStreamingMarkdownState
import com.tencent.kuiklybase.markdown.preview.PreviewPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Page("markdown_coverage")
class MarkdownCoveragePage : ComposeContainer() {
    override fun created() {
        super.created()
        setContent {
            MarkdownCoverageScreen()
        }
    }
}

private enum class CoverageFilter {
    All,
    Gap,
    Missing,
    Partial,
    Supported,
    NotVisual,
}

@Composable
private fun MarkdownCoverageScreen() {
    var chapter by remember { mutableStateOf<CoverageChapter?>(null) }
    var item by remember { mutableStateOf<CoverageItem?>(null) }
    var filter by remember { mutableStateOf(CoverageFilter.Gap) }
    var openedFromHome by remember { mutableStateOf(false) }
    val homeListState = rememberLazyListState()
    val chapterListState = remember(chapter?.id) { LazyListState() }

    fun goBack() {
        when {
            item != null -> {
                item = null
                if (openedFromHome) {
                    chapter = null
                    openedFromHome = false
                }
            }
            else -> chapter = null
        }
    }

    if (chapter != null || item != null) {
        BackHandler(onBack = { goBack() })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PreviewPalette.pageBackground),
    ) {
        CoverageTitleBar(
            title = item?.title ?: chapter?.title ?: "解析覆盖对照",
            subtitle = when {
                item != null -> "${item!!.status.label()} · ${item!!.id}"
                chapter != null -> chapterSubtitle(chapter!!)
                else -> coverageHomeSubtitle()
            },
            canGoBack = chapter != null || item != null,
            onBack = { goBack() },
        )
        when {
            item != null -> CoverageItemDetail(item!!)
            chapter != null -> CoverageItemList(chapter!!, chapterListState) {
                openedFromHome = false
                item = it
            }
            else -> CoverageHome(
                listState = homeListState,
                filter = filter,
                onFilterChange = { filter = it },
                onChapterClick = {
                    openedFromHome = false
                    chapter = it
                },
                onItemClick = { selected ->
                    openedFromHome = true
                    chapter = coverageChapters.first { chapterItem ->
                        chapterItem.items.any { it.id == selected.id }
                    }
                    item = selected
                },
            )
        }
    }
}

@Composable
private fun CoverageTitleBar(
    title: String,
    subtitle: String,
    canGoBack: Boolean,
    onBack: () -> Unit,
) {
    val statusBarHeight = LocalConfiguration.current.statusBarHeight
    val colors = DemoTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .background(PreviewPalette.titleBarBackground),
    ) {
        Spacer(modifier = Modifier.height(statusBarHeight.dp).fillMaxWidth())
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (canGoBack) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(onClick = onBack)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("返回", color = colors.aigcPrompt, style = TextStyle(fontSize = 16.sp))
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    title,
                    color = colors.t1,
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                )
                Text(subtitle, color = colors.t3, style = TextStyle(fontSize = 12.sp))
            }
        }
    }
}

@Composable
private fun CoverageHome(
    listState: LazyListState,
    filter: CoverageFilter,
    onFilterChange: (CoverageFilter) -> Unit,
    onChapterClick: (CoverageChapter) -> Unit,
    onItemClick: (CoverageItem) -> Unit,
) {
    val filteredItems = remember(filter) { coverageItems().filter { it.matches(filter) } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item(key = "summary") {
            CoverageSummary()
        }
        item(key = "filters") {
            CoverageFilterRow(filter = filter, onFilterChange = onFilterChange)
        }
        if (filter == CoverageFilter.All) {
            items(coverageChapters, key = { it.id }) { chapter ->
                CoverageNavRow(
                    title = chapter.title,
                    description = chapterGapDescription(chapter),
                    meta = "${chapter.items.size} 项 · 文档计数 ${chapter.officialCount}",
                    onClick = { onChapterClick(chapter) },
                )
            }
        } else if (filteredItems.isEmpty()) {
            item(key = "empty") {
                Text(
                    "当前筛选没有条目",
                    color = DemoTheme.colorScheme.t2,
                    style = TextStyle(fontSize = 14.sp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                )
            }
        } else {
            items(filteredItems, key = { it.id }) { coverageItem ->
                val chapterTitle = coverageChapters.first { chapter ->
                    chapter.items.any { it.id == coverageItem.id }
                }.title
                CoverageNavRow(
                    title = coverageItem.title,
                    description = coverageItem.note,
                    meta = "${coverageItem.status.label()} · $chapterTitle",
                    onClick = { onItemClick(coverageItem) },
                )
            }
        }
    }
}

@Composable
private fun CoverageSummary() {
    val colors = DemoTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            "对照 PARSER_COVERAGE_ANALYSIS 的覆盖项，查看当前组件实际渲染结果。",
            color = colors.t2,
            style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
        )
        Text(
            "缺失 ${coverageStatusCount(CoverageStatus.Missing)} · 部分具备 ${coverageStatusCount(CoverageStatus.Partial)} · 已具备 ${coverageStatusCount(CoverageStatus.Supported)} · 非渲染项 ${coverageStatusCount(CoverageStatus.NotVisual)}",
            color = colors.t1,
            style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoverageFilterRow(
    filter: CoverageFilter,
    onFilterChange: (CoverageFilter) -> Unit,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CoverageFilter.entries.forEach { option ->
            val selected = option == filter
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .background(
                        if (selected) DemoTheme.colorScheme.aigcPrompt else PreviewPalette.noteBackground,
                        RoundedCornerShape(8.dp),
                    )
                    .clickable { onFilterChange(option) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option.label(),
                    color = if (selected) Color.White else DemoTheme.colorScheme.t1,
                    style = TextStyle(fontSize = 14.sp),
                )
            }
        }
    }
}

@Composable
private fun CoverageItemList(
    chapter: CoverageChapter,
    listState: LazyListState,
    onItemClick: (CoverageItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(chapter.items, key = { it.id }) { coverageItem ->
            CoverageNavRow(
                title = coverageItem.title,
                description = coverageItem.note,
                meta = coverageItem.status.label(),
                onClick = { onItemClick(coverageItem) },
            )
        }
    }
}

@Composable
private fun CoverageNavRow(
    title: String,
    description: String,
    meta: String,
    onClick: () -> Unit,
) {
    val colors = DemoTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(title, color = colors.t1, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium))
        Text(
            description,
            color = colors.t2,
            style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            meta,
            color = colors.t3,
            style = TextStyle(fontSize = 12.sp),
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.lineFine),
        )
    }
}

@Composable
private fun CoverageItemDetail(item: CoverageItem) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PreviewPalette.noteBackground)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = "${item.status.label()} · ${item.note}",
                color = DemoTheme.colorScheme.t2,
                style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
            )
        }
        when (item.kind) {
            CoverageKind.Streaming -> CoverageStreamingContent(item)
            CoverageKind.Markdown -> CoverageStaticContent(item)
        }
    }
}

@Composable
private fun CoverageStaticContent(item: CoverageItem) {
    CoverageMarkdownEnvironment {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            item(key = "${item.id}-source") {
                CoverageSourceBlock(item.markdown)
            }
            item(key = "${item.id}-render") {
                Text(
                    "渲染结果",
                    color = DemoTheme.colorScheme.t3,
                    style = TextStyle(fontSize = 12.sp),
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                )
                Markdown(
                    content = item.markdown,
                    modifier = Modifier.fillMaxWidth(),
                    colors = markdownColor(),
                    typography = markdownTypography(),
                    padding = markdownPadding(),
                    imageLinkHandler = DemoImageLinkHandler(),
                )
            }
        }
    }
}

@Composable
private fun CoverageStreamingContent(item: CoverageItem) {
    val state = rememberStreamingMarkdownState()
    var status by remember { mutableStateOf("准备流式播放") }
    var replay by remember { mutableStateOf(0) }

    LaunchedEffect(item.id, replay) {
        status = "流式播放中"
        state.reset()
        var index = 0
        while (index < item.markdown.length) {
            val end = minOf(index + 16, item.markdown.length)
            state.append(item.markdown.substring(index, end))
            index = end
            delay(24L)
        }
        state.finish()
        status = "流式播放完成"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .background(DemoTheme.colorScheme.aigcPrompt, RoundedCornerShape(8.dp))
                    .clickable { replay++ }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("重新播放", color = Color.White, style = TextStyle(fontSize = 14.sp))
            }
            Text(status, color = DemoTheme.colorScheme.t2, style = TextStyle(fontSize = 13.sp))
        }
        CoverageMarkdownEnvironment {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                item(key = "${item.id}-source") {
                    CoverageSourceBlock(item.markdown)
                }
                item(key = "${item.id}-stream") {
                    Text(
                        "渲染结果",
                        color = DemoTheme.colorScheme.t3,
                        style = TextStyle(fontSize = 12.sp),
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                    )
                    StreamingMarkdownContent(state)
                }
            }
        }
    }
}

@Composable
private fun CoverageSourceBlock(markdown: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            "Markdown 源码",
            color = DemoTheme.colorScheme.t3,
            style = TextStyle(fontSize = 12.sp),
        )
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .background(PreviewPalette.noteBackground)
                .padding(12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                markdown.ifEmpty { "（空）" },
                color = DemoTheme.colorScheme.t1,
                style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
            )
        }
    }
}

@Composable
private fun CoverageMarkdownEnvironment(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalUriHandler provides object : UriHandler {
            override suspend fun openUri(uri: String) = withContext(Dispatchers.Main) {
                println("openUri: $uri")
            }

            override suspend fun openRef(ref: List<String>, x: Float, y: Float) = withContext(Dispatchers.Main) {
                println("openRef: $ref")
            }
        },
        content = content,
    )
}

private fun CoverageItem.matches(filter: CoverageFilter): Boolean = when (filter) {
    CoverageFilter.All -> true
    CoverageFilter.Gap -> status == CoverageStatus.Missing || status == CoverageStatus.Partial
    CoverageFilter.Missing -> status == CoverageStatus.Missing
    CoverageFilter.Partial -> status == CoverageStatus.Partial
    CoverageFilter.Supported -> status == CoverageStatus.Supported
    CoverageFilter.NotVisual -> status == CoverageStatus.NotVisual
}

private fun CoverageFilter.label(): String = when (this) {
    CoverageFilter.All -> "全部章节"
    CoverageFilter.Gap -> "缺口"
    CoverageFilter.Missing -> "缺失"
    CoverageFilter.Partial -> "部分具备"
    CoverageFilter.Supported -> "已具备"
    CoverageFilter.NotVisual -> "非渲染项"
}

private fun coverageHomeSubtitle(): String =
    "${coverageChapters.size} 章 · ${coverageItemCount()} 项 · 缺口 ${coverageStatusCount(CoverageStatus.Missing) + coverageStatusCount(CoverageStatus.Partial)}"

private fun chapterSubtitle(chapter: CoverageChapter): String {
    val missing = chapter.items.count { it.status == CoverageStatus.Missing }
    val partial = chapter.items.count { it.status == CoverageStatus.Partial }
    return "${chapter.items.size} 项 · 缺失 $missing · 部分具备 $partial"
}

private fun chapterGapDescription(chapter: CoverageChapter): String {
    val missing = chapter.items.count { it.status == CoverageStatus.Missing }
    val partial = chapter.items.count { it.status == CoverageStatus.Partial }
    val supported = chapter.items.count { it.status == CoverageStatus.Supported }
    return "缺失 $missing · 部分具备 $partial · 已具备 $supported"
}
