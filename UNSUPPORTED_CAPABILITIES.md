# 当前未支持能力

本文记录 `kuikly-compose-markdown` 相对 [huarangmeng/Markdown 的 PARSER_COVERAGE_ANALYSIS.md](https://github.com/huarangmeng/Markdown/blob/master/markdown-parser/PARSER_COVERAGE_ANALYSIS.md) 仍未具备或仅部分具备的能力。

对照入口是 Demo 页 `markdown_coverage`。目录按该分析文档的 24 章列出条目；官方章节计数合计 413，实际列出 439 条，因为部分章节把 Compose / runtime / 测试项一并写入。分类以当前渲染结果为准：

| 状态 | 数量 | 含义 |
| --- | ---: | --- |
| 已具备 | 171 | 当前渲染结果达到该条目的可见语义 |
| 部分具备 | 43 | 能解析或降级显示，但语义、安全策略或交互不完整 |
| 缺失 | 150 | 原文残留、空白、错误结构，或完全没有对应能力 |
| 非渲染项 | 75 | 解析器内部结构、HtmlRenderer、lint 模型或另一套 runtime，当前 Compose 渲染器不承担 |
| 缺口合计 | 193 | 缺失 + 部分具备 |

当前解析器是 JetBrains Markdown 0.7.18，默认 GFM。渲染层处理 CommonMark 块级/行内结构、GFM 表格/任务列表/删除线/自动链接、GitHub Alerts、`==高亮==`、部分 Emoji 短代码，以及 `StreamingMarkdownState.append` / `finish` / `reset` 流式追加。

## 已具备的基础能力

- 标题 H1–H6、Setext 标题
- 段落、空行、lazy continuation
- 反引号/波浪线围栏代码块、缩进代码块、基础语法着色
- 块引用、有序/无序/任务列表、分隔线
- GFM 表格的行列结构与单元格行内解析
- 链接引用定义、内联/引用链接、GFM 自动链接、邮箱自动链接
- 图片、引用式图片、链接内图片
- 强调、GFM `~~删除线~~`、行内代码、硬/软换行、反斜杠转义
- GitHub Alerts：`NOTE` / `TIP` / `IMPORTANT` / `WARNING` / `CAUTION`
- `==高亮==` 及高亮内嵌套行内元素
- Unicode Emoji，以及常用 `:shortcode:` 映射和自定义映射
- 全量解析与流式 `append` / `finish` / `reset`

## 渲染缺口

下面按用户可见能力归类。条目编号与 Demo 目录一致，例如 `c01_15`。

### 标题 ID 与目录

- 缺失：`### heading {#custom-id}` 不会剥离标题 ID，`{#custom-id}` 留在标题文本中（`c01_15`）
- 缺失：不会按标题文本生成 slug，也不会处理重复标题去重（`c01_16`）
- 部分具备：`[link](#custom-id)` 可点击，但没有标题锚点定位或 TOC（`c01_17`）
- 缺失：`[TOC]` / `[[toc]]` 及 `:depth` / `:exclude` / `:order`（`c10_01`–`c10_05`）

### 代码块属性与高亮范围

- 部分具备：已有基础语法着色，覆盖语言少于分析文档中的 20+ 专用高亮引擎（`c03_01`）
- 部分具备：围栏 `FENCE_LANG` 使用整段 info string，没有只取第一个词作为语言（`c03_05`）
- 缺失：`hl_lines`、`linenums`、`startline`（`c03_11`–`c03_13`）

### 表格

- 缺失：`:---` / `---:` / `:---:` 列对齐没有作用到单元格排版（`c07_04`–`c07_06`）
- 部分具备：默认左对齐只是当前实现碰巧接近，不是按分隔行语义渲染（`c07_07`）
- 部分具备：`\|` 通常可保留竖线；`&#124;` 因实体未解码仍显示原文（`c07_10`）
- 部分具备：列数规则依赖解析器；多列表格仍可能裁切后续列（`c07_11`）

### HTML 块与行内 HTML

- HTML 块可以被解析，但没有按 CommonMark 类型 1–7 做语义渲染或安全映射。类型 1 块当前会渲染为空白（`c08_01`）
- 缺失：注释、处理指令、声明、CDATA、类型 6/7 块级 HTML（`c08_02`–`c08_07`）
- 缺失：GFM 禁止原始 HTML 标签过滤（`c08_10`）
- 缺失：按 `HtmlBlock.htmlType` 分流，以及把常用 HTML 容器映射为 Compose 组件（`c08_13`、`c08_14`）
- 部分具备：行内开/闭标签、`<br />`、`<img />`、注释、处理指令、CDATA、声明通常被丢掉或露出，没有统一 HTML 语义（`c16_01`–`c16_08`）
- 缺失：常用行内标签映射，以及 `span` 的 class/style 合并（`c16_10`、`c16_11`）
- 缺失：`<details>` / `<summary>` 原生展开收起（`c10_06`）

### 脚注、数学、定义列表、Front Matter

- 缺失：脚注定义 `[^label]:`、多行脚注、脚注内块级元素、自动编号（`c10_07`–`c10_10`）
- 缺失：脚注引用 `[^label]`、上标编号、点击跳转（`c19_04`–`c19_06`）。当前 `[^note]` 会变成名为 note 的链接
- 缺失：块级 `$$...$$` 与行内 `$...$` / 非独占一行的 `$$...$$` 公式排版（`c10_11`、`c10_12`、`c19_07`、`c19_08`）。公式源码会保留
- 缺失：`\tag`、`equation` 环境编号、`\ref` / `\eqref`（`c10_14`–`c10_16`）
- 缺失：定义列表术语行、`: definition`、多定义、共享定义、定义内块级元素（`c10_17`–`c10_21`）
- 缺失：YAML `---` 与 TOML `+++` front matter（`c10_27`、`c10_28`）

### 容器、图表、多列、分页、块属性

- 缺失：`:::` / `:::type` 自定义容器、标题、class/ID、嵌套与未闭合关闭（`c10_29`–`c10_35`）
- 部分具备：`mermaid` / `plantuml` / `dot` / `graphviz` 及 ditaa、flowchart 等只降级为代码块（`c10_36`–`c10_40`）。图表源码本身会原样保留（`c10_41`）
- 缺失：`:::columns` / `:::column` 多列布局（`c10_42`–`c10_47`）
- 缺失：`***pagebreak***`（`c10_48`、`c10_49`）
- 缺失：块级 `{.class}` / `{#id}` / `{key=value}` 及独立属性段落（`c10_50`–`c10_58`）

### 参考文献、标签页、Figure

- 缺失：`[@key]` 引用与 `[^bibliography]:` 定义列表（`c10_59`–`c10_61`）
- 缺失：MkDocs Material 风格 `=== "Tab Title"` 标签页（`c10_66`–`c10_70`）
- 部分具备：独立段落中的单张图片会显示，但不会转成 Figure，title 也不会作为图注（`c10_73`、`c10_77`、`c10_78`）
- 缺失：图片 title 作为 figcaption，以及 Figure 宽高/属性（`c10_74`、`c10_75`）

### 链接、图片扩展

- 缺失：链接后属性块 `{rel=...}` / `{download=...}` 及 class/ID/键值（`c14_10`–`c14_13`）
- 部分具备：非 ASCII URL 百分号编码取决于解析器，渲染层没有额外编码（`c14_26`）
- 部分具备：图片会显示，但 alt 中的粗体/斜体/代码通常不会单独呈现；嵌套图片 alt 提取纯文本取决于解析器（`c15_07`、`c15_08`）
- 缺失：`![alt](url =200x300)` 宽高语法（`c15_10`–`c15_13`）
- 缺失：图片属性块 `{.class #id key=value}`（`c15_14`–`c15_17`）

### 实体、上标/下标/插入、其他行内扩展

- 缺失：命名实体、十进制实体、十六进制实体解码（`c17_06`–`c17_08`）。`getUnescapedTextInNode` 使用 `processEntities = false`
- 缺失：单波浪线 `~text~` 删除线（`c12_02`）
- 缺失：`^text^` 上标、`~text~` 下标、`++text++` 插入（`c19_13`、`c19_15`、`c19_17`）
- 部分具备：`<sup>` / `<sub>` / `<kbd>` 标签被丢掉，只留下内部文本（`c19_03`、`c19_14`、`c19_16`）
- 缺失：缩写定义与 tooltip（`c19_01`、`c19_02`）
- 缺失：行内属性 `[文本]{.red}` / `{style=...}` / `{#id}`（`c19_18`–`c19_21`、`c19_23`）
- 部分具备：默认 Emoji 短代码表是常用子集，不是 200+ 完整映射（`c19_26`）
- 缺失：ASCII 表情 `:)` 等自动转换（`c19_29`）
- 缺失：`>!spoiler!<` 剧透遮挡（`c19_32`–`c19_34`）
- 缺失：Wiki 链接 `[[page]]` / `[[page|文本]]`（`c19_37`–`c19_39`、`c19_41`）
- 缺失：Ruby 注音 `{漢字|かんじ}` / `{中文|zhōngwén}`（`c19_43`、`c19_44`、`c19_46`）

### 流式解析与自动闭合

当前流式 API 是 `StreamingMarkdownState.append` / `finish` / `reset` / `pauseUiUpdates`，不是分析文档中的 `beginStream` / `endStream` / `abort`。

- 部分具备：`finish()` 对应结束流式输入，但 API 名称和尾部修复策略不同（`c20_03`）
- 缺失：`abort()`；`reset()` 会清空会话（`c20_04`）
- 缺失：`insert` / `delete` / `replace`；当前会话是 append-only（`c20_26`）
- 部分具备：跨 chunk CRLF、后到链接定义刷新、未闭合围栏延伸到末尾（`c20_10`、`c20_22`、`c20_34`、`c20_37`、`c20_38`）
- 缺失：未关闭数学块、Front Matter 自动关闭（`c20_35`、`c20_36`）
- 缺失：InlineAutoCloser，包括未关闭粗体、斜体、行内代码、删除线、高亮、行内数学、链接/图片 URL，以及嵌套与转义跳过（`c20_39`–`c20_48`）

### 字符与编码

- 部分具备：NUL 是否替换为 U+FFFD、Tab 是否按 4 列展开、`\r\n` / `\r` 是否标准化为 `\n`，需要对照最终文本，当前没有独立规范化层可确认（`c21_02`–`c21_04`）

### 语法验证与指令

- 缺失：标题层级跳跃、重复标题 ID、无效/未使用脚注、空链接、缺失 alt、非描述性链接文本、代码块缺语言、表格缺表头、过长 alt 等 lint 检测（`c23_06`–`c23_16`）
- 缺失：块级/行内 `{% tag %}` 指令、参数解析，以及 Compose 侧 directive 原生渲染（`c24_01`–`c24_07`、`c24_13`）

## 非渲染项

这些条目描述的是分析文档所属项目的解析器内部结构、HtmlRenderer、lint 数据模型或 directive runtime。本组件输出 Kuikly Compose UI，不提供 HTML 生成器，也不复用那套 AST 节点命名。

- HTML 分词与标签集合：`c08_11`、`c08_12`、`c16_09`
- 参考文献 / 标签页 / Figure / 链接属性 / StyledText / Spoiler / WikiLink / RubyText / Emoji AST：`c10_62`–`c10_65`、`c10_71`、`c10_72`、`c10_76`、`c14_14`、`c19_22`、`c19_30`、`c19_31`、`c19_35`、`c19_40`、`c19_45`
- 另一套增量解析算法、检查点、AVL 行树、lazy inline、压力测试与对照语料：`c20_01`、`c20_06`–`c20_09`、`c20_11`–`c20_21`、`c20_23`–`c20_25`、`c20_27`–`c20_33`
- HtmlRenderer 全部 12 项：`c22_01`–`c22_12`
- lint 数据模型与开关：`c23_01`–`c23_05`、`c23_17`–`c23_19`
- Directive AST、插件管线、HTML 导出与 SourceMap：`c24_08`–`c24_12`、`c24_14`–`c24_20`

## 逐项清单

### 缺失

- `c01_15` `### heading {#custom-id}` 自定义标题 ID：标题 ID 语法未剥离，`{#custom-id}` 会留在标题文本中。
- `c01_16` 自动生成标题 ID（基于标题文本的 slug，支持去重）：没有基于标题文本自动生成 slug，也无法处理重复标题去重。
- `c03_11` `hl_lines` 属性：`` ```python {hl_lines="1 3-5"} `` 解析 info string 中 `{...}` 内的行高亮参数：没有解析 hl_lines，也不会高亮指定行。
- `c03_12` `linenums` 属性：`` ```python {linenums=true} `` 解析是否显示行号：没有解析 linenums，代码块不显示行号。
- `c03_13` `startline` 属性：`` ```python {startline=10} `` 解析起始行号：没有解析 startline，行号不会从 10 开始。
- `c07_04` 左对齐 `:---`：解析器可能识别左对齐，但表格单元格没有按列应用对齐。
- `c07_05` 右对齐 `---:`：右对齐标记没有作用到单元格排版。
- `c07_06` 居中对齐 `:---:`：居中对齐标记没有作用到单元格排版。
- `c08_02` 类型 2：`<!--` HTML 注释（到 `-->`）：HTML 注释块没有专门渲染策略，内容可能空白或露出源码。
- `c08_03` 类型 3：`<?` 处理指令（到 `?>`）：处理指令块没有专门渲染策略。
- `c08_04` 类型 4：`<!` 声明（如 `<!DOCTYPE>`，到 `>`）：声明块没有专门渲染策略。
- `c08_05` 类型 5：`<![CDATA[`（到 `]]>`）：CDATA 块没有专门渲染策略。
- `c08_06` 类型 6：已知块级 HTML 标签（`<div>`, `<table>`, `<p>`, `<h1>`-`<h6>`, `<section>`, `<article>`, `<nav>`, `<header>`, `<footer>`, `<main>`, `<details>`, `<summary>` 等，到空行）：类型 6 块级 HTML 没有映射为容器、标题等语义组件。
- `c08_07` 类型 7：其他独立 HTML 标签（到空行）：类型 7 独立 HTML 标签没有安全渲染策略。
- `c08_10` GFM 禁止的原始 HTML 标签过滤（`<title>`, `<textarea>`, `<style>`, `<xmp>`, `<iframe>`, `<noembed>`, `<noframes>`, `<script>`, `<plaintext>`）：没有 GFM 禁止原始 HTML 标签过滤。
- `c08_13` Compose 渲染器按 `HtmlBlock.htmlType` 分流：类型 2、6、7 进入安全策略，类型 1 仅允许安全 `pre`/`code` 代码块映射，其他类型 1 与类型 3/4/5 保持原始 HTML：Compose 渲染器没有按 HtmlBlock.htmlType 分流。
- `c08_14` Compose 渲染器安全映射常用容器、标题、引用、分隔线、代码块、列表、含 `colspan` 的基础表格、单图图注、术语列表、行内子树与物理/逻辑文字对齐；未知标签、属性、CSS 或格式错误会整体回退源码：没有把常用 HTML 容器、表格、对齐映射为 Compose 组件。
- `c10_01` `[TOC]` 自动生成目录：`[TOC]` 不会生成目录。
- `c10_02` `[[toc]]` 自动生成目录（备选语法）：`[[toc]]` 不会生成目录。
- `c10_03` `[TOC]\n:depth=2-4` 深度范围过滤（minDepth-maxDepth）：没有 TOC 深度过滤。
- `c10_04` `[TOC]\n:exclude=#ignore` 按标题 ID 排除：没有按标题 ID 排除目录项。
- `c10_05` `[TOC]\n:order=asc|desc` 排序方式（正序/逆序）：没有 TOC 排序配置。
- `c10_06` `<details><summary>标题</summary>内容</details>` 按 CommonMark 作为 HTML 块类型 6 识别。Compose 在独立、安全的折叠块中支持原生展开和收起，也支持由空行隔开的 Markdown 正文。：details/summary 没有原生展开收起。
- `c10_07` `[^label]: content` 单行脚注：脚注定义会被当成普通引用定义或原文，不会生成脚注区。
- `c10_08` 多行脚注（续行缩进 4 空格）：多行脚注没有专门解析。
- `c10_09` 脚注内包含块级元素：脚注内块级元素不会按脚注容器渲染。
- `c10_10` 脚注自动编号：没有脚注自动编号。
- `c10_11` `$$...$$` 多行数学公式：块级公式会保留源码，不会渲染为数学公式。
- `c10_12` 单行 `$$ content $$`：单行块级公式不会渲染。
- `c10_14` `\tag{N}` 公式编号（LaTeX 渲染库原生支持，literal 保留完整 LaTeX 文本）：没有公式编号渲染。
- `c10_15` `\begin{equation}...\end{equation}` 等环境自动编号（LaTeX 渲染库原生支持）：没有 equation 环境自动编号。
- `c10_16` `\ref{}`/`\eqref{}` 公式引用（LaTeX 渲染库原生支持）：没有公式引用渲染。
- `c10_17` 术语行（紧接定义前的非空行）：定义列表会显示为普通段落。
- `c10_18` `: definition` 定义行（冒号 + 空格 + 定义内容）：`: definition` 不会生成定义列表。
- `c10_19` 一个术语多个定义：一个术语多个定义不会形成定义列表。
- `c10_20` 多个术语共享定义：多个术语共享定义不会形成定义列表。
- `c10_21` 定义内包含块级元素（多段落、代码块等）：定义内块级元素不会按定义列表渲染。
- `c10_27` `---\n...\n---` YAML front matter：YAML front matter 会被当成主题分隔线或 Setext，而不是元数据。
- `c10_28` `+++\n...\n+++` TOML front matter：TOML front matter 不会被识别。
- `c10_29` `:::\n内容\n:::` 基础容器语法（至少 3 个冒号）：自定义容器会显示为普通段落。
- `c10_30` `:::type` 指定容器类型：`:::type` 不会生成类型化容器。
- `c10_31` `:::type "标题"` 带标题的容器：带标题的容器不会渲染。
- `c10_32` `:::type{.class #id}` 带 CSS class/ID 属性的容器：容器 class/ID 属性不会解析。
- `c10_33` 容器内支持完整的块级元素解析（标题、段落、列表、代码块等）：容器内块级元素不会按容器解析。
- `c10_34` 容器嵌套（外层使用更多冒号如 `::::` 与内层 `:::` 区分）：容器嵌套不会识别。
- `c10_35` 未闭合容器自动关闭到文档末尾：未闭合容器不会自动关闭为容器节点。
- `c10_42` `:::columns` 多列布局容器：没有多列布局容器。
- `c10_43` `:::column` 列项（等宽分配）：没有等宽列项。
- `c10_44` `:::column "width=50%"` 列项（指定百分比宽度）：没有百分比列宽。
- `c10_45` `:::column{width=300px}` 列项（指定像素宽度）：没有像素列宽。
- `c10_46` 列内支持完整的块级元素解析：列内块级元素不会按多列布局解析。
- `c10_47` 支持两列、三列及更多列的布局：没有三列布局。
- `c10_48` `***pagebreak***` 分页标记（大小写不敏感）：分页标记会按强调文本渲染，而不是分页符。
- `c10_49` 分页标记前后允许空格：分页标记大小写和前后空格都不会被识别。
- `c10_50` `{.class}` 块级 CSS 类名属性：块级 class 属性会留在正文中。
- `c10_51` `{#id}` 块级 ID 属性：块级 ID 属性会留在正文中。
- `c10_52` `{key=value}` 块级键值对属性：块级键值属性会留在正文中。
- `c10_53` `{key="quoted value"}` 块级带引号值属性：带引号的块级属性会留在正文中。
- `c10_54` `{.class1 .class2 #id key=value}` 混合属性：混合块级属性会留在正文中。
- `c10_55` 独立属性段落（仅含 `{...}`，附加到前一个块）：独立属性段落不会附加到前一块。
- `c10_56` 段落尾部属性行（段落最后一行为 `{...}`，附加到该段落）：段落尾部属性行不会被剥离。
- `c10_57` 支持 Heading、Paragraph、BlockQuote、ListBlock、Table、FencedCodeBlock、CustomContainer：标题、引用、列表、表格、代码块都不支持块级属性。
- `c10_58` 跳过空行匹配前置块：空行后的属性块不会匹配前置块。
- `c10_59` `[@key]` 行内参考文献引用（渲染为上标链接）：`[@key]` 会显示为普通引用链接文本。
- `c10_60` `[^bibliography]: key: content` 参考文献定义块：参考文献定义块不会生成。
- `c10_61` 多条目参考文献列表（每行一条 `key: content` 格式）：多条目参考文献列表不会生成。
- `c10_66` `=== "Tab Title"` 标签页语法（MkDocs Material 风格）：标签页语法会显示为普通段落。
- `c10_67` 双引号和单引号标题：单双引号标签标题都不会识别。
- `c10_68` 多标签切换（多个 `===` 块连续排列）：没有多标签切换。
- `c10_69` 标签内容缩进 4 空格：标签内容缩进不会形成 TabItem。
- `c10_70` 标签页内支持完整块级元素（代码块、列表、引用等）：标签页内块级元素不会按标签容器解析。
- `c10_74` 图片 title 优先作为 figcaption，fallback 到 alt 文本：图片 title 不会优先作为 figcaption。
- `c10_75` 保留图片宽高和属性信息：Figure 不会保留图片宽高和属性。
- `c12_02` `~text~` 单波浪线删除线（部分处理器支持）：单波浪线不会生成删除线，会保留原文。
- `c14_10` `[text](url){rel="nofollow" target="_blank"}` 链接后属性块：链接后属性块会留在正文中。
- `c14_11` `[text](url){download="file.pdf"}` 下载属性：下载属性不会解析。
- `c14_12` 属性块支持 CSS class（`.classname`）、ID（`#idname`）、键值对（`key=value`）：链接属性块的 class/ID/键值不会解析。
- `c14_13` 属性块支持带引号的值（`key="value"` / `key='value'`）：链接属性块带引号值不会解析。
- `c15_10` `![alt](url =200x300)` 指定宽高（像素）：`=200x300` 不会作为宽高，图片解析甚至可能失败。
- `c15_11` `![alt](url =200x)` 仅指定宽度：仅指定宽度不会生效。
- `c15_12` `![alt](url =x300)` 仅指定高度：仅指定高度不会生效。
- `c15_13` `![alt](url =200x300 "title")` 尺寸 + 标题：尺寸加标题组合不会生效。
- `c15_14` `![alt](url){.class #id key=value}` 属性块语法：图片属性块会留在正文中。
- `c15_15` 属性块支持 CSS class（`.classname`）、ID（`#idname`）、键值对（`key=value`）：图片属性块 class/ID 不会解析。
- `c15_16` 属性块支持带引号的值（`key="value"` / `key='value'`）：图片属性块带引号值不会解析。
- `c15_17` 尺寸 + 标题 + 属性块组合使用：尺寸、标题、属性块组合不会生效。
- `c16_10` Compose 渲染器通过统一标签/属性策略映射常用行内标签；属性必须完整支持，否则保留源码：常用行内标签没有映射为对应样式。
- `c16_11` `span` 的 `class` 与 `style` 合并，行内 `style` 优先；CSS `#RRGGBBAA` 按标准通道顺序解析：span 的 class/style 不会合并应用。
- `c17_06` 命名实体（`&amp;` `&lt;` `&gt;` `&nbsp;` `&copy;` `&mdash;` `&hellip;` 等）：命名实体不会解码，会显示原文。
- `c17_07` 十进制数字实体（`&#123;` `&#9829;`）：十进制数字实体不会解码。
- `c17_08` 十六进制数字实体（`&#x1F4A9;` `&#xA9;`）：十六进制数字实体不会解码。
- `c19_01` `*[abbr]: Full Text` 缩写定义（块级解析，存储到 Document 节点）：缩写定义不会存储，正文也不会变成缩写。
- `c19_02` 正文中出现 `abbr` 时自动添加提示（tooltip）（词边界匹配替换）：正文缩写不会出现 tooltip。
- `c19_04` `[^label]` 脚注引用标记：`[^label]` 不会生成脚注引用。
- `c19_05` 脚注引用渲染为上标编号：脚注引用不会渲染为上标编号。
- `c19_06` 点击脚注跳转到脚注定义：没有点击脚注跳转到定义。
- `c19_07` `$...$` 单美元符行内数学：行内公式会保留美元符源码。
- `c19_08` `$$...$$` 双美元符行内数学（不独占一行时为行内）：非独占一行的双美元公式不会按行内数学渲染。
- `c19_13` `^text^` 上标标记：上标标记会保留原文。
- `c19_15` `~text~` 下标标记（与删除线 `~~` 区分）：下标标记会保留原文，单波浪线也不会变成删除线。
- `c19_17` `++text++` 插入标记（渲染为下划线/插入样式）：插入标记会保留原文。
- `c19_18` `[文本]{.red .bold}` CSS class 行内样式：CSS class 行内样式不会生效。
- `c19_19` `[文本]{style="background:yellow"}` 内联 CSS 样式：内联 CSS 样式不会生效。
- `c19_20` `[文本]{#myid}` 自定义 ID：自定义 ID 不会生效。
- `c19_21` `[文本]{.class #id style="color:red"}` 混合属性：混合属性不会生效。
- `c19_23` 样式文本内支持嵌套行内元素（粗体、斜体、代码等）：样式文本即使内部有行内元素，属性块也不会生效。
- `c19_29` `:)` → 😊 ASCII 表情符号自动转换（40+ 种 ASCII 表情）：ASCII 表情不会自动转换成 Emoji。
- `c19_32` `>!spoiler text!<` 剧透文本标记（Discord / Reddit 风格）：剧透语法会被当成块引用。
- `c19_33` 文字颜色与背景色相同实现遮挡效果：没有剧透遮挡效果。
- `c19_34` 不跨行（遇到换行终止）：剧透不跨行规则无从谈起，因为语法未实现。
- `c19_37` `[[page]]` 基础 Wiki 链接：Wiki 链接会显示为原文。
- `c19_38` `[[page|显示文本]]` 带自定义显示文本的 Wiki 链接：带显示文本的 Wiki 链接会显示为原文。
- `c19_39` 链接目标支持空格和 CJK 字符：含空格和 CJK 的 Wiki 目标不会解析。
- `c19_41` 不跨行（遇到换行终止）：Wiki 链接语法未实现。
- `c19_43` `{漢字|かんじ}` 基础 Ruby 注音标注：Ruby 注音会显示为原文。
- `c19_44` 中文拼音标注 `{中文|zhōngwén}`：中文拼音标注会显示为原文。
- `c19_46` 不跨行（遇到换行终止）：Ruby 语法未实现。
- `c20_04` `abort()` 中止流式输入，并提交 coalesce 缓冲中的当前可显示快照：没有 abort()；reset() 会清空会话。
- `c20_26` `insert` / `delete` / `replace` 后的原文、语义树、诊断与节点坐标均与全量解析对照；替换同步更新内部原文：当前流式状态是 append-only，没有 insert/delete/replace。
- `c20_35` 未关闭数学块（`$$`）自动关闭：未关闭数学块不会自动关闭并渲染公式。
- `c20_36` 未关闭 Front Matter 自动关闭：未关闭 Front Matter 不会自动关闭。
- `c20_39` 栈式 O(n) 单遍扫描未关闭行内结构：没有 InlineAutoCloser。
- `c20_40` 未关闭粗体（`**`）自动补闭合：未关闭粗体不会自动补闭合。
- `c20_41` 未关闭斜体（`*`/`_`）自动补闭合：未关闭斜体不会自动补闭合。
- `c20_42` 未关闭行内代码（`` ` ``）自动补闭合：未关闭行内代码不会自动补闭合。
- `c20_43` 未关闭删除线（`~~`）自动补闭合：未关闭删除线不会自动补闭合。
- `c20_44` 未关闭高亮（`==`）自动补闭合：未关闭高亮不会自动补闭合。
- `c20_45` 未关闭行内数学（`$`/`$$`）自动补闭合：未关闭行内数学不会自动补闭合。
- `c20_46` 未关闭链接/图片 URL（`[text](`）自动补闭合：未关闭链接不会自动补闭合。
- `c20_47` 嵌套结构正确处理：嵌套未关闭结构不会自动修复。
- `c20_48` 转义字符跳过：没有自动修复，也就没有转义跳过逻辑。
- `c23_06` 标题层级跳跃检测（如 h1 直接跳到 h3）：没有标题层级跳跃检测。
- `c23_07` 重复标题 ID 检测（独立计算 slug，不依赖 HeadingIdProcessor 的去重结果）：没有重复标题 ID 检测。
- `c23_08` 无效脚注引用检测（引用了不存在的脚注定义）：没有无效脚注引用检测。
- `c23_09` 未使用脚注定义检测（定义了但从未引用）：没有未使用脚注定义检测。
- `c23_10` 空链接目标检测（`[text]()`）：没有空链接目标检测。
- `c23_11` 图片缺失 alt 文本检测：没有图片缺失 alt 检测。
- `c23_12` `EMPTY_LINK_TEXT` 检测：链接文本为空时生成诊断（确保所有链接可被屏幕阅读器描述）：没有 EMPTY_LINK_TEXT 检测。
- `c23_13` `LINK_TEXT_NOT_DESCRIPTIVE` 检测：链接文本为 "click here"、"here"、"read more" 等非描述性文本时警告：没有 LINK_TEXT_NOT_DESCRIPTIVE 检测。
- `c23_14` `MISSING_LANG_IN_CODE_BLOCK` 检测：围栏代码块缺少 info string 语言标识时提示（辅助技术依赖语言标注）：没有 MISSING_LANG_IN_CODE_BLOCK 检测。
- `c23_15` `TABLE_MISSING_HEADER` 检测：表格缺少表头行时警告（屏幕阅读器依赖 `<th>` 建立数据关联）：没有 TABLE_MISSING_HEADER 检测。
- `c23_16` `LONG_ALT_TEXT` 检测：图片 alt 文本超过 125 字符时建议精简（WCAG 最佳实践）：没有 LONG_ALT_TEXT 检测。
- `c24_01` `{% tag args %}...{% endtag %}` 块级指令（独占行，内容可跨多行）：块级指令会显示为原文。
- `c24_02` `{% endtag %}` 闭合标记（标签名须与开启标记匹配）：`{% endtag %}` 不会作为指令闭合标记。
- `c24_03` 块级指令内支持嵌套 Markdown 块级元素解析：指令内 Markdown 不会按指令容器解析。
- `c24_04` `{% tag args %}` 行内指令（不独占行时作为行内元素解析）：行内指令会显示为原文。
- `c24_05` 位置参数（positional）：`{% youtube dQw4w9WgXcQ %}`：位置参数不会解析。
- `c24_06` 带引号参数（quoted）：`{% include "header.html" %}`：带引号参数不会解析。
- `c24_07` 键值对参数（key=value）：`{% img src="/photo.jpg" width=300 %}`：键值对参数不会解析。
- `c24_13` Compose 侧支持 block / inline directive 原生渲染：Compose 侧没有 block/inline directive 原生渲染。

### 部分具备

- `c01_17` 标题锚点链接 `[link](#custom-id)`（渲染器支持 TOC 生成）：锚点链接可点击，但渲染器没有标题 ID / TOC 定位能力。
- `c03_01` 根据 info string 语言标识进行语法高亮（渲染器职责，SyntaxHighlighter 支持 20+ 语言）：已有基础语法着色，但不是覆盖文档中的 20+ 语言专用高亮引擎。
- `c03_05` info string 仅取第一个词作为语言：语言头可能带上 info string 的后续词，而不是只取第一个词。
- `c07_07` 默认对齐（无冒号，左对齐）：默认左对齐碰巧接近当前实现，但不是按分隔行对齐语义渲染。
- `c07_10` 单元格内 `|` 转义（`\|` 或 `&#124;`）：`\|` 通常可保留竖线；`&#124;` 因实体未解码可能仍显示原文。
- `c07_11` 列数以分隔行为准，不足补空，多余截断：列数规则依赖解析器；当前表格布局还可能裁切后续列。
- `c08_01` 类型 1：`<script>`, `<pre>`, `<style>`, `<textarea>`（到对应闭合标签或文档末尾）：HTML 块可被解析，但没有按类型 1 做安全代码块映射或脚本隔离。
- `c08_08` HTML 块前最多 3 个空格缩进：缩进 HTML 块可能被解析，但仍缺少语义渲染。
- `c08_09` HTML 块可以打断段落（类型 1-6）：HTML 块或许可打断段落，但渲染结果仍不是 HTML 语义。
- `c10_13` 数学块内不解析 Markdown 语法：公式源码通常按原文保留，但这不是数学块语义。
- `c10_36` `` ```mermaid `` Mermaid 图表块：Mermaid 会降级为代码块，不会绘制图表。
- `c10_37` `` ```plantuml `` PlantUML 图表块：PlantUML 会降级为代码块。
- `c10_38` `` ```dot `` / `` ```graphviz `` Graphviz 图表块：Graphviz 会降级为代码块。
- `c10_39` 支持 `ditaa`、`flowchart`、`sequence`、`gantt`、`pie`、`mindmap` 等图表类型：这些图表类型目前都只会显示为代码块。
- `c10_40` 图表类型大小写不敏感：大小写不同的图表语言仍只会显示为代码块。
- `c10_73` 独立段落中的单个图片自动转换为 `Figure` 节点：独立图片会显示，但不会转换成 Figure，title 也不会作为图注。
- `c10_77` 仅转换独立段落中的单个图片（多图片或含文本的段落不转换）：含文本或多图片的段落本来就不应转 Figure；当前也没有 Figure 转换。
- `c10_78` 递归处理容器节点（BlockQuote、ListItem 等内部的独立图片也转换）：容器内图片可以显示，但不会递归转换为 Figure。
- `c14_26` URL 中特殊字符百分号编码（非尖括号 URL 自动编码，保留已有 `%XX` 序列）：非 ASCII URL 的百分号编码取决于解析器，渲染层没有额外编码。
- `c15_07` alt 文本内行内元素解析（粗体、斜体、代码等）：图片会显示，但 alt 中的行内样式通常不会单独呈现。
- `c15_08` alt 文本中嵌套图片时提取纯文本：嵌套图片 alt 提取纯文本的行为取决于解析器。
- `c16_01` 行内开标签 `<tag>` / `<tag attr="value">`（含属性）：行内标签通常被丢掉，只留下内部文本，不会应用 HTML 语义。
- `c16_02` 行内闭标签 `</tag>`：闭标签同样会被丢掉。
- `c16_03` 自闭合标签 `<br />` / `<img />`：`<br />` / `<img />` 不会映射为换行或图片。
- `c16_04` 行内 HTML 注释 `<!-- comment -->`：行内注释可能被丢掉或露出，没有统一策略。
- `c16_05` 行内处理指令 `<? ... ?>`：行内处理指令没有专门处理。
- `c16_06` 行内 CDATA `<![CDATA[ ... ]]>`：行内 CDATA 没有专门处理。
- `c16_07` 行内声明 `<!DECLARATION>`：行内声明没有专门处理。
- `c16_08` 单个原始 HTML token 内不解析 Markdown；成对标签之间的普通内容仍按 CommonMark 解析：HTML token 内不解析 Markdown 的规则取决于解析器；渲染层不会按 HTML 语义处理。
- `c19_03` `<kbd>Ctrl</kbd>` 键盘按键标记（行内解析，优先于通用 HTML 标签）：kbd 标签会被丢掉，只留下 Ctrl / C 文本。
- `c19_09` 数学公式内不解析 Markdown 语法：公式内部通常保持原文，但这不是数学模式。
- `c19_14` `<sup>text</sup>` HTML 上标：HTML 上标标签会被丢掉，只留下 2。
- `c19_16` `<sub>text</sub>` HTML 下标（作为行内 HTML 处理）：HTML 下标标签会被丢掉，只留下 2。
- `c19_26` Emoji 短代码 → Unicode 自动映射（200+ 标准 Emoji）：当前默认表只有常用短代码，不是 200+ 完整映射。
- `c20_03` `endStream()` 结束流式输入（对受影响尾部进行最终解析，无展示修复）：对应能力是 finish()，不是 endStream()。
- `c20_10` 跨 chunk CRLF 状态化归一化；sourceText 始终包含完整输入，String 按需展平：流式输入可观察 CRLF，但是否做状态化归一化需对照最终文本。
- `c20_22` 较晚到达的链接、脚注、缩写定义会刷新已经物化的前缀引用；稳定前缀中的定义不会让普通尾部追加退化为全文解析：后到的链接定义可以刷新已渲染引用；脚注和缩写定义本身尚未支持。
- `c20_34` 未关闭围栏代码块自动补结束符：未闭合围栏会按解析器延伸到末尾显示，但没有 LLM 容错补结束符这一独立阶段。
- `c20_37` 未关闭 HTML 块自动关闭：未关闭 HTML 块取决于 CommonMark HTML 块规则，没有额外自动关闭层。
- `c20_38` 递归处理 BlockQuote、ListBlock、ListItem、Table 内的未关闭结构：嵌套未关闭结构按普通解析处理，没有专门容错递归。
- `c21_02` U+0000（NULL）替换为 U+FFFD（REPLACEMENT CHARACTER）：需要观察 NUL 是否被替换为 U+FFFD。
- `c21_03` 制表符（Tab）展开为空格（对齐到 4 的倍数列）：Tab 是否按 4 列展开需对照渲染结果。
- `c21_04` 行尾序列标准化（`\r\n`、`\r`、`\n` 统一为 `\n`）：需要观察 \r\n / \r 是否标准化为换行。

### 非渲染项

- `c08_11` `HtmlFragmentTokenizer` 统一拆分多行 fragment 的文本、标签、注释、CDATA 与处理指令：当前组件没有 HtmlFragmentTokenizer。
- `c08_12` CommonMark 类型 6 标签集合与 HTML 语义块标签集合独立维护，避免语法分类和渲染语义混用：当前组件没有独立维护 CommonMark 类型 6 与 HTML 语义块标签集合。
- `c10_62` `BibliographyDefinition` AST 节点（块级，携带 `entries: Map<String, BibEntry>`）：当前组件没有 BibliographyDefinition AST。
- `c10_63` `CitationReference` AST 节点（行内，携带 `key` 字段）：当前组件没有 CitationReference AST。
- `c10_64` `BibliographyProcessor` 后处理器（优先级 180，将脚注定义转换为参考文献定义）：当前组件没有 BibliographyProcessor。
- `c10_65` HtmlRenderer 输出 `<div class="bibliography">` + `<sup><a class="citation-ref">` 格式：当前组件没有 HtmlRenderer，因此也不会输出 bibliography HTML。
- `c10_71` `TabBlock` AST 节点（块级容器，包含多个 `TabItem` 子节点）：当前组件没有 TabBlock AST。
- `c10_72` `TabItem` AST 节点（块级容器，携带 `title` 属性）：当前组件没有 TabItem AST。
- `c10_76` `Figure` AST 节点（LeafNode，携带 `imageUrl`、`caption`、`imageWidth`、`imageHeight`、`attributes`）：当前组件没有 Figure AST。
- `c14_14` Link AST 节点携带 `attributes`、`cssClasses`、`cssId` 字段：当前 Link AST 不携带 attributes/cssClasses/cssId。
- `c16_09` `HtmlTagParser` 提供统一的标签类型、名称及属性结构化解析：当前组件没有 HtmlTagParser。
- `c19_22` StyledText AST 节点携带 `attributes`、`cssClasses`、`cssId`、`style` 字段：当前组件没有 StyledText AST。
- `c19_30` ASCII 表情转换可通过 `enableAsciiEmoticons` 开关控制：当前组件没有 enableAsciiEmoticons 开关。
- `c19_31` Emoji AST 节点携带 `unicode` 字段供渲染器直接使用：当前组件没有 Emoji AST 节点，短代码在渲染阶段替换。
- `c19_35` `Spoiler` AST 节点（行内容器）：当前组件没有 Spoiler AST。
- `c19_40` `WikiLink` AST 节点（LeafNode，携带 `target` 和可选 `label`）：当前组件没有 WikiLink AST。
- `c19_45` `RubyText` AST 节点（LeafNode，携带 `base` 和 `annotation`）：当前组件没有 RubyText AST。
- `c20_01` `beginStream()` 开始流式输入：当前流式 API 是 StreamingMarkdownState.append/finish/reset，没有 beginStream()。
- `c20_06` 编辑/追加共用根状态检查点算法，完整连续后缀整体复用：当前实现有稳定块复用，但不是覆盖文档中的根状态检查点算法。
- `c20_07` 不可变 AVL 行树与持久化块索引：避免稳定前缀的全文复制、索引重建及块列表复制：当前组件没有不可变 AVL 行树与持久化块索引。
- `c20_08` 顺序遍历影响区源行与旧检查点；本次解析区间的哈希前缀提供 O(1) 块哈希查询：当前组件没有覆盖文档描述的 O(1) 块哈希查询。
- `c20_09` 依赖当前行才关闭的检查点，在该行变化时回退至前一区间：当前组件没有该检查点回退实现。
- `c20_11` endStream 重新解析受影响尾部以移除 display repair，abort 提交待解析缓冲：没有 endStream/abort 这对 API。
- `c20_12` [完整算法、失效规则与复杂度说明](INCREMENTAL_PARSING.md)：当前仓库没有该增量解析算法文档对应实现。
- `c20_13` `ContainerNode` 扩展懒加载机制，块级解析完成后内联元素延迟到首次访问 `children` 时才解析：当前组件没有 ContainerNode 懒加载行内解析。
- `c20_14` `setLazyInlineContent()` 设置延迟解析内容和解析器引用：当前组件没有该 API。
- `c20_15` `ensureInlineParsed()` 在首次访问子节点时触发内联解析：当前组件没有该 API。
- `c20_16` 每次解析持有独立定义上下文；引擎的 lazy 闭包只保留定义上下文，不保留过时根文档的完整子列表：当前组件没有该解析上下文模型。
- `c20_17` 完整语义树对比：节点嵌套、正文、链接/图片目标与属性、任务状态和引用定义；不比较坐标、哈希和解析器内部状态：这是解析器测试能力，不是渲染项。
- `c20_18` CommonMark / GFM 语料逐字符前缀与全新流式会话对比，最终结果与全量解析对比；随机切片同时覆盖合并缓冲：这是解析器测试能力，不是渲染项。
- `c20_19` 扩展语法、CRLF、Unicode、提前物化行内节点及带缓冲尾部的取消路径：这是解析器测试能力，不是渲染项。
- `c20_20` 从开放块栈直接记录根状态检查点；覆盖关闭围栏/数学块后的无空行连接与 HTML 延续：这是解析器内部能力，不是渲染项。
- `c20_21` 带合并缓冲的每个已提交前缀均对比语义快照，不依赖 `endStream()` 掩盖中间态问题：这是解析器测试能力，不是渲染项。
- `c20_23` `LlmStreaming` 的 16 字符阈值、换行提前提交及结束/取消尾部刷新保持一致；真实 Compose 代码块测试覆盖阈值前后可见内容：当前流式提交策略不是覆盖文档中的 LlmStreaming 16 字符阈值实现。
- `c20_24` 3,072 步固定种子状态迁移交错覆盖会话重启、全文替换、编辑、流式追加、取消和无效操作；逐步核对原文、已提交 AST、坐标、父节点与诊断：这是解析器测试能力，不是渲染项。
- `c20_25` `beginStream()` 清空可见诊断，未提交缓冲不显示上个会话的错误，也不修改旧文档诊断：当前流式诊断是渲染复用计数，不是解析诊断。
- `c20_27` 重解析从真实根检查点开始；原始语法区间包含导出的定义元数据，属性和参考文献消费关系合并缓存；后处理替换的 Figure / Admonition / Bibliography 不会因哈希缺失丢失：当前组件没有该编辑重解析模型。
- `c20_28` 链接与缩写定义记录行范围及内容哈希；真实定义变更、编号脚注引用变更会刷新全文，处理重复定义与脚注重新编号：当前组件没有该定义哈希模型。
- `c20_29` 20,736 步固定随机种子覆盖 CommonMark / GFM / Extended / MarkdownExtra 的连续混合编辑及编辑后追加，包含 CRLF、NUL 与 Unicode；追加回传当前诊断并刷新稳定边界：这是解析器测试能力，不是渲染项。
- `c20_30` 8,576 个独立完整管线边界对照、4,581 次流式前缀对照；100 / 1,000 / 10,000 段的解析行数与完整更新分配量验证：这是解析器测试能力，不是渲染项。
- `c20_31` 全量路径避免围栏逐行重拼、定义后缀复制和表格探测反复复制段落；JVM 分配量测试检查长围栏、连续定义和多行正文的增长比例：这是解析器测试能力，不是渲染项。
- `c20_32` [独立进程压力测试](AGENTS.md#极端输入压力测试)：512 层块引用、256 层强调、百万字符单行、密集分隔符及大块未闭合语法；每类输入限制 256 MiB 堆、1 MiB 栈和 45 秒，检查实际物化 AST、编辑及流式结束结果：这是解析器测试能力，不是渲染项。
- `c20_33` 行内前缀探测只匹配当前位置；未闭合 Wiki 链接复用当前行的失败扫描范围，相邻文本一次拼接，括号引用先拒绝不匹配前缀；未闭合方括号另有物化分配增长回归：这是解析器内部能力，不是渲染项。
- `c22_01` AST → HTML 完整转换（支持全部 41+ AST 节点类型）：当前组件没有 HtmlRenderer。
- `c22_02` `HtmlRenderer.render(document)` 渲染已解析文档：当前组件没有该 API。
- `c22_03` `HtmlRenderer.renderMarkdown(markdown, flavour)` 便捷 API（解析 + 渲染一步完成，可选 flavour 参数）：当前组件没有该 API。
- `c22_04` `softBreak` 配置（软换行输出字符，默认 `\n`）：当前组件没有 HtmlRenderer.softBreak。
- `c22_05` `hardBreak` 配置（硬换行标签，默认 `<br />\n`）：当前组件没有 HtmlRenderer.hardBreak。
- `c22_06` `escapeHtml` 配置（是否转义 HTML 特殊字符）：当前组件没有 HtmlRenderer.escapeHtml。
- `c22_07` `xhtml` 配置（是否输出 XHTML 自闭合标签）：当前组件没有 HtmlRenderer.xhtml。
- `c22_08` 块级属性 `blockAttributes` 输出为 HTML 属性（class、id、key=value）：当前组件没有 blockAttributes HTML 输出。
- `c22_09` 标题自动 ID / 自定义 ID 输出：当前组件没有标题 ID 的 HTML 输出。
- `c22_10` 表格对齐属性（`style="text-align:..."`)：当前组件没有表格对齐的 HTML 输出。
- `c22_11` 围栏代码块语言类名（`class="language-xxx"`）：当前组件没有 language-xxx HTML class 输出。
- `c22_12` HTML 特殊字符转义（`<`、`>`、`&`、`"`）：当前组件没有 HtmlRenderer 转义配置。
- `c23_01` `DiagnosticSeverity` 三级严重度（ERROR / WARNING / INFO）：当前组件没有 Markdown 语法诊断模型。
- `c23_02` `DiagnosticCode` 枚举（13 种诊断码）：当前组件没有诊断码枚举。
- `c23_03` `Diagnostic` 数据类（携带行号、严重度、诊断码、消息）：当前组件没有 Diagnostic 数据类。
- `c23_04` `DiagnosticResult` 集合类（支持按严重度过滤、排序、toString 输出）：当前组件没有 DiagnosticResult。
- `c23_05` 解析结果通过 `Document.diagnostics` 附带诊断信息：当前组件没有 Document.diagnostics。
- `c23_17` `MarkdownParser(enableLinting = true)` 开关控制：当前组件没有 MarkdownParser(enableLinting = true)。
- `c23_18` `LintingPostProcessor`（优先级 900）作为后处理器运行：当前组件没有 LintingPostProcessor。
- `c23_19` 全量解析、增量编辑均附带诊断结果：当前组件没有随解析附带的 lint 诊断。
- `c24_08` `DirectiveBlock` AST 节点（块级指令，携带 tag、arguments、body）：当前组件没有 DirectiveBlock AST。
- `c24_09` `DirectiveInline` AST 节点（行内指令，携带 tag、arguments）：当前组件没有 DirectiveInline AST。
- `c24_10` `HtmlRenderer` 输出 `data-directive` 属性（`<div data-directive="tag">` / `<span data-directive="tag">`）：当前组件没有 HtmlRenderer data-directive 输出。
- `c24_11` `markdown-runtime` 提供 `MarkdownDirectivePlugin`、`MarkdownDirectiveRegistry`、`MarkdownDirectivePipeline`：当前组件没有 markdown-runtime 指令插件体系。
- `c24_12` 输入转换器可将业务语法规范化为官方 directive，再进入 parser：当前组件没有指令输入转换器。
- `c24_14` HTML 导出支持 block / inline directive fallback：当前组件没有 HTML 导出 fallback。
- `c24_15` `MarkdownHtml.render(document, directivePlugins)` 与字符串入口共用同一条 directive 运行时链路：当前组件没有该 API。
- `c24_16` transformer 显式声明 AppendSafe 能力后可保留 streaming fast path；其他 transformer 自动回退到隔离的全量解析并输出警告：当前组件没有 directive transformer 流式回退。
- `c24_17` 多阶段 MarkdownSourceMap 可组合，并通过 renderer 的 LocalMarkdownSourceMap 交付给渲染上下文：当前组件没有 LocalMarkdownSourceMap。
- `c24_18` directive 扩展架构已完成落地：当前组件没有 directive 扩展架构。
- `c24_19` parser 保持纯 AST，不引入 Compose 节点：当前解析器保持 AST，这一点成立，但没有 directive 节点。
- `c24_20` runtime / renderer / preview / README 已全部切换到 Directive 命名：当前组件没有 Directive 命名的 runtime/renderer/preview。

## 如何复核

1. 启动 Demo 页 `markdown_coverage`。
2. 首页默认筛选「缺口」，可切换「缺失」「部分具备」「已具备」「非渲染项」。
3. 打开条目后同时查看 Markdown 源文和当前渲染结果。

目录源文件：`demo/src/commonMain/kotlin/com/tencent/kuiklybase/markdown/coverage/MarkdownCoverageCatalog.kt`。
