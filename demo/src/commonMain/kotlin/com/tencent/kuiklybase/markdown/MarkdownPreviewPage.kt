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
import com.tencent.kuikly.compose.foundation.border
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.Arrangement
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.Column
import com.tencent.kuikly.compose.foundation.layout.PaddingValues
import com.tencent.kuikly.compose.foundation.layout.Row
import com.tencent.kuikly.compose.foundation.layout.Spacer
import com.tencent.kuikly.compose.foundation.layout.fillMaxSize
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.foundation.layout.height
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.layout.width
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
import com.tencent.kuiklybase.markdown.demo.DemoImageLinkHandler
import com.tencent.kuiklybase.markdown.demo.DemoTheme
import com.tencent.kuiklybase.markdown.demo.markdownColor
import com.tencent.kuiklybase.markdown.demo.markdownTypography
import com.tencent.kuiklybase.markdown.demo.rememberDemoCustomBlockRenderers
import com.tencent.kuiklybase.markdown.model.DefaultMarkdownEmojiShortcodes
import com.tencent.kuiklybase.markdown.model.MarkdownEmojiShortcodes
import com.tencent.kuiklybase.markdown.model.markdownPadding
import com.tencent.kuiklybase.markdown.model.rememberStreamingMarkdownState
import com.tencent.kuiklybase.markdown.preview.PreviewCategory
import com.tencent.kuiklybase.markdown.preview.PreviewGroup
import com.tencent.kuiklybase.markdown.preview.PreviewItem
import com.tencent.kuiklybase.markdown.preview.PreviewKind
import com.tencent.kuiklybase.markdown.preview.markdownPreviewCategories
import com.tencent.kuiklybase.markdown.preview.previewItemCount
import com.tencent.kuiklybase.markdown.preview.resolvePreviewMarkdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.tencent.kuiklybase.markdown.preview.PreviewPalette
import org.intellij.markdown.flavours.commonmark.CommonMarkFlavourDescriptor
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor

@Page("markdown_preview")
class MarkdownPreviewPage : ComposeContainer() {
    override fun created() {
        super.created()
        setContent {
            MarkdownPreviewScreen()
        }
    }
}

@Composable
private fun MarkdownPreviewScreen() {
    var category by remember { mutableStateOf<PreviewCategory?>(null) }
    var group by remember { mutableStateOf<PreviewGroup?>(null) }
    var item by remember { mutableStateOf<PreviewItem?>(null) }
    val categoryListState = rememberLazyListState()
    val groupListState = remember(category?.id) { LazyListState() }
    val itemListState = remember(group?.id) { LazyListState() }

    fun goBack() {
        when {
            item != null -> item = null
            group != null -> group = null
            else -> category = null
        }
    }

    if (category != null) {
        BackHandler(onBack = { goBack() })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PreviewPalette.pageBackground),
    ) {
        PreviewTitleBar(
            title = item?.title ?: group?.title ?: category?.title ?: "Markdown 预览",
            subtitle = when {
                item != null -> group?.title ?: "用例"
                group != null -> "${group!!.items.size} 个用例"
                category != null -> "${category!!.groups.size} 个分组"
                else -> "${markdownPreviewCategories.size} 个分类 · ${previewItemCount()} 个用例"
            },
            canGoBack = category != null,
            onBack = { goBack() },
        )
        when {
            item != null -> PreviewItemDetail(item!!)
            group != null -> PreviewItemList(group!!, itemListState) { item = it }
            category != null -> PreviewGroupList(category!!, groupListState) { selected ->
                group = selected
                if (selected.items.size == 1) {
                    item = selected.items.first()
                }
            }
            else -> PreviewCategoryList(categoryListState) { selected ->
                category = selected
                if (selected.groups.size == 1) {
                    val onlyGroup = selected.groups.first()
                    group = onlyGroup
                    if (onlyGroup.items.size == 1) {
                        item = onlyGroup.items.first()
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTitleBar(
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
            Column(modifier = Modifier.weight(1f).padding(start = if (canGoBack) 4.dp else 4.dp)) {
                Text(title, color = colors.t1, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
                Text(subtitle, color = colors.t3, style = TextStyle(fontSize = 12.sp))
            }
        }
    }
}

@Composable
private fun PreviewCategoryList(
    listState: LazyListState,
    onCategoryClick: (PreviewCategory) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(markdownPreviewCategories, key = { it.id }) { category ->
            PreviewNavRow(
                title = category.title,
                description = category.description,
                meta = "${category.groups.size} 个分组 · ${category.groups.sumOf { it.items.size }} 个用例",
                onClick = { onCategoryClick(category) },
            )
        }
    }
}

@Composable
private fun PreviewGroupList(
    category: PreviewCategory,
    listState: LazyListState,
    onGroupClick: (PreviewGroup) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(category.groups, key = { it.id }) { group ->
            PreviewNavRow(
                title = group.title,
                description = group.description,
                meta = "${group.items.size} 个用例",
                onClick = { onGroupClick(group) },
            )
        }
    }
}

@Composable
private fun PreviewItemList(
    group: PreviewGroup,
    listState: LazyListState,
    onItemClick: (PreviewItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        items(group.items, key = { it.id }) { item ->
            PreviewNavRow(
                title = item.title,
                description = item.note ?: "打开后查看渲染结果",
                meta = item.id,
                onClick = { onItemClick(item) },
            )
        }
    }
}

@Composable
private fun PreviewNavRow(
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
private fun PreviewItemDetail(item: PreviewItem) {
    val markdown = remember(item.id, item.kind) { resolvePreviewMarkdown(item) }
    Column(modifier = Modifier.fillMaxSize()) {
        if (item.note != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PreviewPalette.noteBackground)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = item.note,
                    color = DemoTheme.colorScheme.t2,
                    style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
                )
            }
        }
        when (item.kind) {
            PreviewKind.Streaming -> StreamingPreviewContent(markdown)
            else -> StaticPreviewContent(item, markdown)
        }
    }
}

@Composable
private fun StaticPreviewContent(item: PreviewItem, markdown: String) {
    val dark = item.kind == PreviewKind.DarkTheme
    val background = if (dark) PreviewPalette.darkBackground else PreviewPalette.pageBackground
    val textColor = if (dark) PreviewPalette.darkText else DemoTheme.colorScheme.t1
    val colors = if (dark) {
        markdownColor(
            text = textColor,
            codeBackground = PreviewPalette.darkCodeBackground,
            dividerColor = PreviewPalette.darkDivider,
            tableBackground = PreviewPalette.darkCodeBackground,
            tableStroke = PreviewPalette.darkDivider,
            tableHeaderBackground = PreviewPalette.darkTableHeader,
        )
    } else {
        markdownColor()
    }
    val typography = if (dark) {
        markdownTypography(
            h1 = TextStyle(color = textColor, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp),
            h2 = TextStyle(color = textColor, fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
            h3 = TextStyle(color = textColor, fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
            h4 = TextStyle(color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 27.sp),
            text = TextStyle(color = textColor, fontSize = 16.sp, lineHeight = 28.sp),
            quote = TextStyle(color = PreviewPalette.darkQuote, fontSize = 16.sp, lineHeight = 28.sp),
            paragraph = TextStyle(color = textColor, fontSize = 16.sp, lineHeight = 28.sp),
            ordered = TextStyle(color = textColor, fontSize = 16.sp, lineHeight = 28.sp),
            bullet = TextStyle(color = textColor, fontSize = 16.sp, lineHeight = 28.sp),
            list = TextStyle(color = textColor, fontSize = 16.sp, lineHeight = 28.sp),
            code = TextStyle(color = textColor, fontSize = 14.sp, lineHeight = 22.sp),
            inlineCode = TextStyle(color = textColor, fontSize = 14.sp, lineHeight = 28.sp),
        )
    } else {
        markdownTypography()
    }
    val flavour = when (item.kind) {
        PreviewKind.CommonMarkFlavour -> remember { CommonMarkFlavourDescriptor() }
        else -> remember { GFMFlavourDescriptor() }
    }
    val emojiShortcodes = when (item.kind) {
        PreviewKind.CustomEmoji -> remember {
            MarkdownEmojiShortcodes { alias ->
                if (alias == "custom") "🎉" else DefaultMarkdownEmojiShortcodes.resolve(alias)
            }
        }
        else -> DefaultMarkdownEmojiShortcodes
    }
    val customBlocks = if (item.kind == PreviewKind.CustomCards) {
        rememberDemoCustomBlockRenderers()
    } else {
        emptyMap()
    }

    PreviewMarkdownEnvironment {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(background),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            item(key = item.id) {
                val contentModifier = if (item.kind == PreviewKind.NarrowBubble) {
                    Modifier
                        .width(180.dp)
                        .border(1.dp, PreviewPalette.narrowBorder, RoundedCornerShape(8.dp))
                        .background(PreviewPalette.narrowBackground, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                } else {
                    Modifier.fillMaxWidth()
                }
                Markdown(
                    content = markdown,
                    modifier = contentModifier,
                    colors = colors,
                    typography = typography,
                    padding = markdownPadding(),
                    flavour = flavour,
                    imageLinkHandler = DemoImageLinkHandler(),
                    emojiShortcodes = emojiShortcodes,
                    customBlockRenderers = customBlocks,
                )
            }
        }
    }
}

@Composable
private fun StreamingPreviewContent(markdown: String) {
    val state = rememberStreamingMarkdownState()
    var status by remember { mutableStateOf("准备流式播放") }
    var replay by remember { mutableStateOf(0) }

    LaunchedEffect(markdown, replay) {
        status = "流式播放中"
        state.reset()
        var index = 0
        while (index < markdown.length) {
            val end = minOf(index + 24, markdown.length)
            state.append(markdown.substring(index, end))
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
        PreviewMarkdownEnvironment {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                item(key = "streaming-preview") {
                    StreamingMarkdownContent(state)
                }
            }
        }
    }
}

@Composable
private fun PreviewMarkdownEnvironment(content: @Composable () -> Unit) {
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
