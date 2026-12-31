### [0.4.6] 2026-12-31

1. 表格默认启用 `MarkdownTableColumnWidth.Fit()` 列宽策略与 `LazyRow` 容器，支持多列宽表格横向滚动。
2. 修复引用式图片解析失败：`resolveImageLink` 查询标签与 `lookupLinkDefinition` / `ReferenceLinkHandlerImpl` 存储的带方括号归一化 Key 对齐，并保留去括号回退查找。
3. 修复引用链接冲突：`lookupLinkDefinition` 默认仅采集 `LINK_DEFINITION`，并移除内联链接与自动链接渲染时写入 `referenceLinkHandler` 的副作用。
4. 统一规范化 CRLF / CR 换行符（`normalizeLineEndings`），修复非流式解析路径下 CRLF 表格解析失败问题。
5. 修复围栏代码块提取逻辑（`extractCodeFenceBody`）：未闭合代码块不再丢失最后一行，空代码块不再显示闭合反引号。
6. 修复金融/区间文本中单波浪线 `~` 被误判为 GFM 删除线的问题：仅双波浪线 `~~...~~` 应用删除线样式，单波浪线保留原文及内部行内样式。
7. 上游依赖同步：`kotlinx-coroutines-core` 升级至 `1.10.2`，`atomicfu` 升级至 `0.27.0`（`org.jetbrains:markdown` 已为最新 `0.7.18`）。

### [0.4.6-ohos] 2026-12-31

1. 对应标准版 `0.4.6` 的全部修复与宽表格横向滚动能力，底层继续使用 `com.tencent.kuiklybase:markdown-parser:0.7.18-ohos`。

### [0.4.5] 2026-12-15

1. 新增通用自定义嵌入卡片扩展能力 `MarkdownCustomBlockRenderer` / `LocalMarkdownCustomBlockRenderers`，支持在 Markdown 正文流中以自定义围栏块（如 ```` ```card:weather ````）内嵌原生 Kuikly Compose 组件，并支持流式未闭合态识别与交互状态保留。
2. 稳定区与活动尾部重组边界优化：`MarkdownRenderSegments.kt` 新增 `appendRenderBlocks` 在预算内尾部合段；`StreamingMarkdownState` 暴露按索引隔离的 `stableSegmentCount` / `stableSegmentFlow(index)`；`StableMarkdownHost` 与 `StableSegmentSlot` 分段订阅，前序已满分段不再因尾部新增块重组；`ActiveTailBlocks` 移除外层冗余 `key(tailLinkGeneration)`；`recordStableBlock()` 移入 `key(block.id, linkGeneration)` 内部。
3. 真机 `VSHEWW5LWWPVF6UG` release 复测（含自定义卡片全语法「重新流式播放 + 10 次慢拖」）：944 帧、Janky 9（0.95%）、P50 10ms、P95 14ms、P99 19ms、Missed Vsync 1、Slow UI thread 7、`append=28 screen=1 stable=19 tail=20 sBlk=304 tBlk=20`。
4. 包含原 Unreleased 中的全语法高度槽位、不切换 streaming 的重播逻辑与 GitHub 风格 Emoji 短代码扩展。

### [0.4.5-ohos] 2026-12-15

1. 对应标准版 `0.4.5` 的全部渲染能力、自定义嵌入卡片扩展与稳定区分段重组优化。
2. 鸿蒙底层切换为使用 Kotlin `2.0.21-KBA-010` 重新编译发布的 `org.jetbrains:markdown:0.7.18-ohos` klib，`ParserCompatInit.kt` 启用标准 0.7.18 增量解析能力，替代原 `0.7.4-ohos` 全量解析兼容层。

### [Unreleased]

（暂无）

### [0.4.4] 2026-11-16

1. 发布 `==highlight==` 柠檬黄 RichText span 背景、代码块语法着色、GitHub Alerts、数学文本保留、邮箱自动链接、引用图片与完整行分块等上游能力。
2. 完成消息级列表、一气泡一 item、非 Lazy 有界渲染分片、active tail、稳定分片身份和完成态结构复用。
3. 新增 `pauseUiUpdates()` / `resumeUiUpdates()` 滚动发布闸门、`rememberStreamingMarkdownHost` 可见内容锚定、`rememberStreamingMarkdownListState` 的 2.30 cache window 与 OHOS 2.12 兼容回退。
4. `PRODUCTION_GATES_OK version=0.4.4 ... tests=52 lint_errors=0`；JS 回归、OHOS KBA、2.30 Demo/AI Chat shell、远端 HTTP/哈希/metadata、远端-only Android consumer clean build 均通过。Android release 最终稳态窗口 845 帧、Janky 0.95%、P95 13ms、P99 16ms、Missed Vsync 0，且截图仍有 20,647 个高亮像素。
5. 详见 `PRODUCTION_LONG_MARKDOWN_PLAN.md`、`LONG_MARKDOWN_PERF_ANALYSIS.md` 和 `PRODUCTION_RELEASE_CHECKLIST.md`；iOS/JS/OHOS 真机运行级验证仍是剩余边界。

### [0.4.4-ohos] 2026-11-16

1. KBA Kotlin 2.0.21-KBA-010 / Kuikly 2.12.0-2.0.21-ohos 编译并发布 `ohos_arm64` klib。
2. OHOS 2.12 无 `LazyLayoutCacheWindow`，公共 `rememberStreamingMarkdownListState` 通过 `expect/actual` 回退普通 `rememberLazyListState()`。
3. 远端 AAR/klib 哈希与本地 release 产物一致；OHOS 真机 UI 运行验证仍待补。
4. 对应标准版 0.4.4 的上游渲染能力、流式分片、发布闸门和验收文档；OHOS parser 仍是 0.7.4-ohos 完整 parse 兼容层，不等价标准 0.7.18 增量解析。详见 `PRODUCTION_LONG_MARKDOWN_PLAN.md`、`LONG_MARKDOWN_PERF_ANALYSIS.md`。

### [0.4.3] 2026-11-15

1. 流式会话 reset/取消隔离、引用表清理及富文本缓存可观察失效。
2. 稳定块局部 source；finish 深层 AST 一致的稳定 slot 不再替换；历史快照渲染独立于 live state。
3. 默认公共 API 可直接渲染；components/回调合法更新生效；长代码完整行分块。
4. 流式合帧不丢字，上游异常可观察，文档与待解析尾部有显式资源预算。
5. 标准构建对齐 Kotlin 2.1.21 / Kuikly 2.30；增加 JVM、JS、模拟器、发布元数据验证。
6. 已发布到公共 Maven，远端 AAR 与本地 release 产物哈希一致；0.4.2 不覆盖。标准版本不含 OHOS target；OHOS 使用单独的 `0.4.3-ohos` 坐标。

### [0.4.3-ohos] 2026-11-16

1. 使用 KBA Kotlin 2.0.21-KBA-010 编译并发布 `ohos_arm64` klib。
2. 使用 OHOS 专用 Kuikly 2.12.0-2.0.21-ohos 与 `markdown-parser:0.7.4-ohos` 依赖链。
3. 为旧 KBA parser 增加流式 API 兼容层；active tail 在 finish 时统一完整解析，运行级 Harmony UI 回归仍待补。
4. 不含 macOS target；macOS 使用标准 0.4.3。

### [1.0.2]
1. 修复表格单元格内自定义Annotator不生效问题；
2. 鸿蒙版本号为1.0.2-ohos；

### [1.0.1]

1. 升级NTCompose版本到1.3.13版本，解决LazyRow方法签名问题
2. 支持显示图片
3. 支持自定义Text组件，通常可用于自定义字号缩放和修改默认字体
4. 鸿蒙版本号为1.0.1-ohos。

### [1.0.0]

1. 从Jetbrains Compose迁移到Kuikly Compose（v1.3.8)。
2. 优化流式输入性能，实现组件级别增量更新。暂不支持流式输入的字符串长度逐渐变短的Case。
3. 优化表格绘制逻辑。
4. 鸿蒙版本号为1.0.0-ohos。

You can find a detailed change log in
the [release section](https://github.com/mikepenz/multiplatform-markdown-renderer/releases)
