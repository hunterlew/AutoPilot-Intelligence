package com.autopilot.intelligence

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview

/**
 * 预览文件：在Android Studio中可以直接查看改造后的UI效果
 * 
 * 使用方法：
 * 1. 在Android Studio中打开此文件
 * 2. 点击右上角的"Preview"面板
 * 3. 可以看到不同主题和状态下的UI效果
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntelligenceAppPreview(
    darkMode: Boolean = false,
    currentSection: String = "行业动态"
) {
    val dark = darkMode
    val bg = if (dark) Color(0xFF0D1118) else Color(0xFFF4F7FC)
    val panel = if (dark) Color(0xFF171F2B) else Color.White
    val accent = if (dark) Color(0xFF69B7FF) else Color(0xFF1769E0)
    val foreground = if (dark) Color(0xFFF4F7FC) else Color(0xFF142033)
    val muted = if (dark) Color(0xFF9AA9BC) else Color(0xFF748198)

    MaterialTheme(
        colorScheme = if (dark) androidx.compose.material3.darkColorScheme(
            primary = accent, secondary = accent, background = bg, surface = panel,
            onBackground = foreground, onSurface = foreground, onSurfaceVariant = muted
        ) else androidx.compose.material3.lightColorScheme(
            primary = accent, secondary = accent, background = bg, surface = panel,
            onBackground = foreground, onSurface = foreground, onSurfaceVariant = muted
        )
    ) {
        Scaffold(
            containerColor = bg,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when (currentSection) {
                                "行业动态" -> "行业动态"
                                "实测视频" -> "实测视频"
                                "AI 前沿" -> "AI 前沿"
                                "收藏" -> "我的收藏"
                                else -> "智驾情报"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = foreground
                        )
                    },
                    actions = {
                        IconButton(onClick = {}) {
                            Icon(Icons.Filled.Search, contentDescription = "搜索", tint = muted)
                        }
                        IconButton(onClick = {}) {
                            Icon(Icons.Filled.Settings, contentDescription = "设置", tint = muted)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = bg,
                        titleContentColor = foreground
                    )
                )
            },
            bottomBar = {
                if (currentSection != "设置") {
                    NavigationBar(containerColor = panel, contentColor = muted) {
                        val tabs = listOf(
                            "行业动态" to Icons.Filled.Article,
                            "实测视频" to Icons.Filled.PlayArrow,
                            "AI 前沿" to Icons.Filled.Bolt,
                            "收藏" to Icons.Filled.Favorite
                        )
                        tabs.forEach { (name, icon) ->
                            val selected = currentSection == name
                            NavigationBarItem(
                                selected = selected,
                                onClick = {},
                                icon = { 
                                    Icon(
                                        icon, 
                                        contentDescription = name, 
                                        tint = if (selected) accent else muted
                                    ) 
                                },
                                label = {
                                    Text(
                                        when(name) {
                                            "实测视频" -> "视频"
                                            "行业动态" -> "资讯"
                                            "AI 前沿" -> "模型"
                                            else -> "我的"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().background(bg).padding(padding)
            ) {
                // 模拟内容区域
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 模拟几条数据
                    items(mockStories) { story ->
                        StoryCardPreview(story, false, {}, {}, {}, accent, panel, muted)
                    }
                }
            }
        }
    }
}

@Composable
fun StoryCardPreview(
    story: Story,
    saved: Boolean,
    onBookmark: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    accent: Color,
    panel: Color,
    muted: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f))
    ) {
        Column {
            if (story.imageUrl.isNotBlank()) {
                Box {
                    // 模拟图片占位符
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(210.dp),
                        color = if (story.kind == "实测视频") Color(0xFF102A46) else Color(0xFFE8E8E8)
                    ) {
                        if (story.kind == "实测视频") {
                            Text(
                                "▶ 智驾实测视频",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                    // 视频标签
                    if (story.kind == "实测视频") {
                        Surface(
                            color = Color(0xCC101820),
                            shape = RoundedCornerShape(30.dp),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text(
                                "▶",
                                color = Color.White,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.padding(horizontal = 17.dp, vertical = 9.dp)
                            )
                        }
                    }
                    // 底部标签
                    Surface(
                        color = Color(0xB8000000),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                    ) {
                        Text(
                            when(story.kind) {
                                "实测视频" -> "实测视频"
                                "版本更新" -> "版本动态"
                                else -> if (story.category == "AI") "AI 前沿" else "行业进展"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Column(Modifier.padding(14.dp)) {
                // 来源和时间
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (story.relatedCount > 1) "${story.source} · 聚合 ${story.relatedCount} 条报道" 
                        else story.source,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        story.published,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(Modifier.height(8.dp))
                // 标题
                Text(
                    story.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
                // 操作栏
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text(
                        if (story.kind == "实测视频") "查看原视频  ↗" else "阅读全文  ↗",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (saved) "♥" else "♡",
                        color = if (saved) Color(0xFFE45B76) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onBookmark).padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "分享",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onShare).padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPagePreview(
    darkMode: Boolean = false
) {
    val dark = darkMode
    val bg = if (dark) Color(0xFF0D1118) else Color(0xFFF4F7FC)
    val panel = if (dark) Color(0xFF171F2B) else Color.White
    val accent = if (dark) Color(0xFF69B7FF) else Color(0xFF1769E0)
    val foreground = if (dark) Color(0xFFF4F7FC) else Color(0xFF142033)
    val muted = if (dark) Color(0xFF9AA9BC) else Color(0xFF748198)
    
    var bilibiliEnabled by remember { mutableStateOf(true) }
    var youtubeEnabled by remember { mutableStateOf(false) }
    var daysWindow by remember { mutableStateOf(14) }
    
    MaterialTheme(
        colorScheme = if (dark) androidx.compose.material3.darkColorScheme(
            primary = accent, secondary = accent, background = bg, surface = panel,
            onBackground = foreground, onSurface = foreground, onSurfaceVariant = muted
        ) else androidx.compose.material3.lightColorScheme(
            primary = accent, secondary = accent, background = bg, surface = panel,
            onBackground = foreground, onSurface = foreground, onSurfaceVariant = muted
        )
    ) {
        Scaffold(
            containerColor = bg,
            topBar = {
                TopAppBar(
                    title = { Text("智驾情报", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = foreground) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = bg, titleContentColor = foreground)
                )
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().background(bg).padding(padding)
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)
                ) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 2.dp)
                        ) {
                            Text("设置", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = foreground)
                            Text("按你的阅读习惯调整体验", style = MaterialTheme.typography.bodySmall, color = muted)
                        }
                    }
                    item {
                        PreferenceGroupPreview("阅读体验", panel, muted) {
                            PreferenceChoicesPreview(
                                "外观主题", 
                                listOf("跟随系统" to "system", "浅色" to "light", "深色" to "dark"), 
                                "system", 
                                {},
                                accent, 
                                muted
                            )
                            HorizontalDivider(color = muted.copy(alpha = 0.14f))
                            PreferenceChoicesPreview(
                                "默认内容范围", 
                                listOf("24 小时" to "1", "3 天" to "3", "7 天" to "7", "14 天" to "14"), 
                                "14", 
                                {},
                                accent, 
                                muted
                            )
                        }
                    }
                    item {
                        PreferenceGroupPreview("视频来源", panel, muted) {
                            PreferenceTogglePreview(
                                "哔哩哔哩", 
                                "国内直连来源，独立刷新任务", 
                                bilibiliEnabled, 
                                { bilibiliEnabled = it },
                                accent, 
                                muted
                            )
                            HorizontalDivider(color = muted.copy(alpha = 0.14f))
                            PreferenceTogglePreview(
                                "YouTube", 
                                "可选来源；网络不可达时自动跳过，不影响哔哩哔哩", 
                                youtubeEnabled, 
                                { youtubeEnabled = it },
                                accent, 
                                muted
                            )
                        }
                    }
                    item {
                        PreferenceGroupPreview("应用更新", panel, muted) {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 12.dp), 
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("智驾情报", color = foreground, fontWeight = FontWeight.SemiBold)
                                    Text("当前版本  2.0.1.154", color = muted, style = MaterialTheme.typography.bodySmall)
                                }
                                Surface(
                                    color = accent.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.clickable {}
                                ) {
                                    Text(
                                        "检查更新",
                                        color = accent,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceGroupPreview(title: String, panel: Color, muted: Color, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            color = muted,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = 4.dp, bottom = 7.dp)
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun CirclePreview(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier.fillMaxSize()) {
        drawCircle(color)
    }
}

@Composable
private fun PreferenceTogglePreview(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    accent: Color,
    muted: Color
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
            Text(subtitle, color = muted, style = MaterialTheme.typography.bodySmall)
        }
        Surface(
            modifier = Modifier.clickable { onChange(!checked) }.width(52.dp).height(30.dp),
            shape = RoundedCornerShape(15.dp),
            color = if (checked) accent else muted.copy(alpha = 0.2f)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                CirclePreview(
                    modifier = Modifier.size(22.dp).padding(4.dp),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun PreferenceChoicesPreview(
    title: String,
    choices: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    accent: Color,
    muted: Color
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            choices.forEach { (label, value) ->
                val active = selected == value
                Surface(
                    modifier = Modifier.weight(1f).clickable { onSelect(value) },
                    color = if (active) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(10.dp),
                    border = if (active) BorderStroke(1.dp, accent) else null
                ) {
                    Text(
                        label,
                        color = if (active) accent else muted,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

// 模拟数据
val mockStories = listOf(
    Story(
        title = "华为ADS 3.0发布：端到端架构实现城区NOA全场景覆盖",
        link = "https://news.example.com/huawei-ads-3",
        source = "华为",
        published = "2小时前",
        category = "智能驾驶",
        kind = "版本更新",
        imageUrl = "",
        publishedAt = System.currentTimeMillis() - 7200000,
        relatedCount = 3
    ),
    Story(
        title = "小鹏XNGP城市NOA实测：复杂路口无保护左转表现超预期",
        link = "https://news.example.com/xpeng-xngp-test",
        source = "汽车之家",
        published = "5小时前",
        category = "智能驾驶",
        kind = "实测视频",
        imageUrl = "",
        publishedAt = System.currentTimeMillis() - 18000000,
        relatedCount = 1
    ),
    Story(
        title = "ChatGPT发布新模型GPT-5：推理能力大幅提升",
        link = "https://news.example.com/chatgpt-5",
        source = "OpenAI",
        published = "1天前",
        category = "AI",
        kind = "模型发布",
        imageUrl = "",
        publishedAt = System.currentTimeMillis() - 86400000,
        relatedCount = 5
    ),
    Story(
        title = "比亚迪天神之眼C级智驾系统搭载多款新车上市",
        link = "https://news.example.com/byd-sky-eye",
        source = "易车网",
        published = "2天前",
        category = "智能驾驶",
        kind = "版本更新",
        imageUrl = "",
        publishedAt = System.currentTimeMillis() - 172800000,
        relatedCount = 2
    )
)

// Preview注解，用于在Android Studio中直接查看UI效果
@Preview(
    name = "Light Mode - News Feed",
    showBackground = true
)
@Composable
fun IntelligenceAppLightPreview() {
    IntelligenceAppPreview(darkMode = false, currentSection = "行业动态")
}

@Preview(
    name = "Dark Mode - News Feed",
    showBackground = true
)
@Composable
fun IntelligenceAppDarkPreview() {
    IntelligenceAppPreview(darkMode = true, currentSection = "行业动态")
}

@Preview(
    name = "Light Mode - Video Feed",
    showBackground = true
)
@Composable
fun IntelligenceAppVideoLightPreview() {
    IntelligenceAppPreview(darkMode = false, currentSection = "实测视频")
}

@Preview(
    name = "Dark Mode - Video Feed",
    showBackground = true
)
@Composable
fun IntelligenceAppVideoDarkPreview() {
    IntelligenceAppPreview(darkMode = true, currentSection = "实测视频")
}

@Preview(
    name = "Light Mode - Settings",
    showBackground = true
)
@Composable
fun SettingsPageLightPreview() {
    SettingsPagePreview(darkMode = false)
}

@Preview(
    name = "Dark Mode - Settings",
    showBackground = true
)
@Composable
fun SettingsPageDarkPreview() {
    SettingsPagePreview(darkMode = true)
}

@Preview(
    name = "Story Card - Video",
    showBackground = true
)
@Composable
fun StoryCardVideoPreview() {
    val dark = false
    val bg = if (dark) Color(0xFF0D1118) else Color(0xFFF4F7FC)
    val panel = if (dark) Color(0xFF171F2B) else Color.White
    val accent = if (dark) Color(0xFF69B7FF) else Color(0xFF1769E0)
    val foreground = if (dark) Color(0xFFF4F7FC) else Color(0xFF142033)
    val muted = if (dark) Color(0xFF9AA9BC) else Color(0xFF748198)
    
    MaterialTheme(
        colorScheme = if (dark) androidx.compose.material3.darkColorScheme(
            primary = accent, secondary = accent, background = bg, surface = panel,
            onBackground = foreground, onSurface = foreground, onSurfaceVariant = muted
        ) else androidx.compose.material3.lightColorScheme(
            primary = accent, secondary = accent, background = bg, surface = panel,
            onBackground = foreground, onSurface = foreground, onSurfaceVariant = muted
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f))
        ) {
            StoryCardPreview(
                story = mockStories[1],
                saved = true,
                onBookmark = {},
                onOpen = {},
                onShare = {},
                accent = accent,
                panel = panel,
                muted = muted
            )
        }
    }
}
