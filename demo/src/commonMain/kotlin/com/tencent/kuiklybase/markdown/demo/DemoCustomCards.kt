package com.tencent.kuiklybase.markdown.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tencent.kuikly.compose.foundation.background
import com.tencent.kuikly.compose.foundation.border
import com.tencent.kuikly.compose.foundation.clickable
import com.tencent.kuikly.compose.foundation.layout.Arrangement
import com.tencent.kuikly.compose.foundation.layout.Box
import com.tencent.kuikly.compose.foundation.layout.Column
import com.tencent.kuikly.compose.foundation.layout.Row
import com.tencent.kuikly.compose.foundation.layout.fillMaxWidth
import com.tencent.kuikly.compose.foundation.layout.padding
import com.tencent.kuikly.compose.foundation.shape.RoundedCornerShape
import com.tencent.kuikly.compose.material3.Text
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.draw.clip
import com.tencent.kuikly.compose.ui.graphics.Color
import com.tencent.kuikly.compose.ui.text.TextStyle
import com.tencent.kuikly.compose.ui.text.font.FontWeight
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.compose.ui.unit.sp
import com.tencent.kuiklybase.markdown.model.MarkdownCustomBlockRenderer

internal const val DEMO_CUSTOM_CARDS_MARKDOWN: String = """## 零、自定义嵌入卡片（原生 Compose 组件）

下面两张卡片直接内嵌在 Markdown 正文流中，支持流式未闭合加载态与点击交互：

```card:weather
深圳 · 晴转多云 · 26°C · 湿度 58%
```

```card:order
腾讯云服务器 4C8G · ¥199/月
```

---

"""

@Composable
internal fun rememberDemoCustomBlockRenderers(): Map<String, MarkdownCustomBlockRenderer> = remember {
    mapOf(
        "weather" to MarkdownCustomBlockRenderer { block ->
            var unitCelsius by remember { mutableStateOf(true) }
            val shape = RoundedCornerShape(12.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(shape)
                    .background(Color(0xFFEFF6FF), shape)
                    .border(1.dp, Color(0xFFBFDBFE), shape)
                    .clickable { if (block.isComplete) unitCelsius = !unitCelsius }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (block.isComplete) "☀ 实时天气卡片" else "☀ 天气卡片生成中…",
                        color = Color(0xFF1D4ED8),
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = if (unitCelsius) "点击切换 °F" else "点击切换 °C",
                        color = Color(0xFF3B82F6),
                        style = TextStyle(fontSize = 11.sp),
                    )
                }
                val bodyText = if (!block.isComplete) {
                    block.payload.trim().ifEmpty { "正在接收数据…" }
                } else if (unitCelsius) {
                    block.payload.trim()
                } else {
                    block.payload.trim().replace("26°C", "79°F")
                }
                Text(
                    text = bodyText,
                    color = Color(0xFF1E3A8A),
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                )
            }
        },
        "order" to MarkdownCustomBlockRenderer { block ->
            var paid by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(shape)
                    .background(Color(0xFFF8FAFC), shape)
                    .border(1.dp, Color(0xFFE2E8F0), shape)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (block.isComplete) "订单确认卡片" else "订单卡片加载中…",
                        color = Color(0xFF64748B),
                        style = TextStyle(fontSize = 11.sp),
                    )
                    Text(
                        text = block.payload.trim().ifEmpty { "…" },
                        color = Color(0xFF0F172A),
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    )
                }
                val btnColor = if (paid) Color(0xFF16A34A) else Color(0xFF2563EB)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(btnColor)
                        .clickable(enabled = block.isComplete) { paid = !paid }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (!block.isComplete) "…" else if (paid) "已支付 ✓" else "立即支付",
                        color = Color.White,
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    )
                }
            }
        },
    )
}
