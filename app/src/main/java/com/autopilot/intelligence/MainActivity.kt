package com.autopilot.intelligence

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Xml
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.json.JSONObject
import java.time.Instant
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Story(
    val title: String,
    val link: String,
    val source: String,
    val published: String,
    val category: String,
    val kind: String,
    val imageUrl: String = "",
    val publishedAt: Long = 0L
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { IntelligenceApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntelligenceApp() {
    val context = LocalContext.current
    val stories = remember { mutableStateListOf<Story>() }
    val bookmarks = remember { mutableStateListOf<String>() }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("版本更新") }
    val prefs = remember { context.getSharedPreferences("zhijia_preferences", android.content.Context.MODE_PRIVATE) }
    var themeMode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
    var youtubeEnabled by remember { mutableStateOf(prefs.getBoolean("youtube", true)) }
    var bilibiliEnabled by remember { mutableStateOf(prefs.getBoolean("bilibili", true)) }
    var daysWindow by remember { mutableStateOf(prefs.getInt("days", 14)) }
    var focusTesla by remember { mutableStateOf(prefs.getBoolean("focus_tesla", true)) }
    var focusChina by remember { mutableStateOf(prefs.getBoolean("focus_china", true)) }
    var focusAI by remember { mutableStateOf(prefs.getBoolean("focus_ai", true)) }
    var updateStatus by remember { mutableStateOf("尚未检查") }
    var latestVersion by remember { mutableStateOf("") }
    var releaseNotes by remember { mutableStateOf("") }
    var downloadUrl by remember { mutableStateOf("") }
    val currentVersion = BuildConfig.VERSION_NAME
    val scope = rememberCoroutineScope()
    val dark = when (themeMode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val bg = if (dark) Color(0xFF101114) else Color(0xFFF5F5F7)
    val panel = if (dark) Color(0xFF1C1C1E) else Color.White
    val accent = if (dark) Color(0xFF8DE9DD) else Color(0xFF087F78)
    val foreground = if (dark) Color(0xFFF5F5F7) else Color(0xFF171719)
    val muted = if (dark) Color(0xFFAEAEB2) else Color(0xFF6E6E73)

    suspend fun refresh() {
        loading = true
        error = null
        try {
            val fresh = withContext(Dispatchers.IO) { loadStories(youtubeEnabled, bilibiliEnabled, daysWindow) }
            stories.clear()
            stories.addAll(fresh.distinctBy { it.link }.sortedByDescending { it.publishedAt }.take(120))
            if (fresh.isEmpty()) error = "暂时没有获取到内容，请稍后刷新。"
        } catch (e: Exception) {
            error = "暂时无法连接公开情报源，请检查网络后重试。"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val visible = stories.filter { story ->
        val matchesFocus = when {
            story.title.contains("Tesla", true) || story.title.contains("特斯拉", true) || story.source.contains("Tesla", true) -> focusTesla
            story.category == "AI" -> focusAI
            else -> focusChina || section == "收藏"
        }
        val matchesSection = when (section) {
            "版本更新" -> story.kind == "版本更新"
            "实测视频" -> story.kind == "实测视频"
            "行业动态" -> story.kind == "行业动态" && story.category != "AI"
            "AI 前沿" -> story.category == "AI"
            "收藏" -> bookmarks.contains(story.link)
            else -> true
        }
        matchesSection && matchesFocus && (query.isBlank() ||
            story.title.contains(query, ignoreCase = true) ||
            story.source.contains(query, ignoreCase = true))
    }.sortedByDescending { it.publishedAt }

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
                        Text("智驾情报", fontWeight = FontWeight.SemiBold, color = foreground)
                    },
                    actions = {
                        Text(if (section == "设置") "完成" else "设置",
                            modifier = Modifier.clickable { section = if (section == "设置") "版本更新" else "设置" }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            color = accent, fontWeight = FontWeight.Medium)
                        if (section != "设置") Text(if (loading) "更新中" else "刷新",
                            modifier = Modifier.clickable(enabled = !loading) { scope.launch { refresh() } }
                                .padding(end = 16.dp, start = 8.dp), color = accent)
                    }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = panel, contentColor = muted) {
                    listOf("版本更新", "实测视频", "行业动态", "AI 前沿", "收藏").forEach { item ->
                        NavigationBarItem(
                            selected = section == item,
                            onClick = { section = item },
                            icon = { Text(when (item) {
                                "版本更新" -> "↻"
                                "实测视频" -> "▶"
                                "行业动态" -> "◈"
                                "AI 前沿" -> "✦"
                                else -> "★"
                            }) },
                            label = { Text(item) }
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().background(bg).padding(padding).padding(horizontal = 16.dp)
            ) {
                if (section == "设置") {
                    SettingsPage(
                        themeMode, { themeMode = it; prefs.edit().putString("theme", it).apply() },
                        youtubeEnabled, { youtubeEnabled = it; prefs.edit().putBoolean("youtube", it).apply(); scope.launch { refresh() } },
                        bilibiliEnabled, { bilibiliEnabled = it; prefs.edit().putBoolean("bilibili", it).apply(); scope.launch { refresh() } },
                        daysWindow, { daysWindow = it; prefs.edit().putInt("days", it).apply(); scope.launch { refresh() } },
                        focusTesla, { focusTesla = it; prefs.edit().putBoolean("focus_tesla", it).apply() },
                        focusChina, { focusChina = it; prefs.edit().putBoolean("focus_china", it).apply() },
                        focusAI, { focusAI = it; prefs.edit().putBoolean("focus_ai", it).apply() },
                        currentVersion, updateStatus, latestVersion, releaseNotes, downloadUrl,
                        { scope.launch {
                            updateStatus = "正在检查更新…"
                            val info = withContext(Dispatchers.IO) { fetchLatestRelease(currentVersion) }
                            latestVersion = info.version
                            releaseNotes = info.notes
                            downloadUrl = info.apkUrl
                            updateStatus = info.status
                        } },
                        { if (downloadUrl.isNotBlank()) runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)))
                        } },
                        accent, panel, foreground, muted
                    )
                } else {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = null,
                    placeholder = { Text("搜索资讯、车型、版本或创作者") },
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(8.dp))


                when {
                    loading && stories.isEmpty() -> Box(
                        Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                    error != null && stories.isEmpty() -> Box(
                        Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(error ?: "")
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { scope.launch { refresh() } }) { Text("重新加载") }
                        }
                    }
                    visible.isEmpty() -> Box(
                        Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center
                    ) {
                        Text(if (section == "收藏") "还没有收藏内容" else "暂时没有匹配结果，试试刷新或更换关键词")
                    }
                    else -> LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visible, key = { it.link }) { story ->
                            StoryCard(
                                story = story,
                                saved = bookmarks.contains(story.link),
                                onBookmark = {
                                    if (bookmarks.contains(story.link)) bookmarks.remove(story.link)
                                    else bookmarks.add(story.link)
                                },
                                onOpen = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(story.link)))
                                    }
                                },
                                onShare = {
                                    val shareText = buildString {
                                        append(story.title)
                                        append("\n来源：").append(story.source)
                                        if (story.published.isNotBlank()) append("\n时间：").append(story.published)
                                        append("\n").append(story.link)
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, story.title)
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "分享智驾情报"))
                                }
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
fun SettingsPage(
    theme: String, onTheme: (String) -> Unit,
    youtube: Boolean, onYoutube: (Boolean) -> Unit,
    bilibili: Boolean, onBilibili: (Boolean) -> Unit,
    days: Int, onDays: (Int) -> Unit,
    tesla: Boolean, onTesla: (Boolean) -> Unit,
    china: Boolean, onChina: (Boolean) -> Unit,
    ai: Boolean, onAi: (Boolean) -> Unit,
    currentVersion: String, updateStatus: String, latestVersion: String, releaseNotes: String, downloadUrl: String,
    onCheckUpdates: () -> Unit, onDownloadUpdate: () -> Unit,
    accent: Color, panel: Color, foreground: Color, muted: Color
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Spacer(Modifier.height(8.dp))
            Text("设置", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = foreground)
        }
        item { PreferenceGroup("外观", panel, muted) {
            PreferenceChoices("主题", listOf("跟随系统" to "system", "浅色" to "light", "深色" to "dark"), theme, onTheme, accent, muted)
        } }
        item { PreferenceGroup("关注方向", panel, muted) {
            PreferenceToggle("特斯拉 / FSD", "海外智驾动态", tesla, onTesla, accent, muted)
            PreferenceToggle("中国智驾", "华为、小鹏、理想、蔚来等", china, onChina, accent, muted)
            PreferenceToggle("AI 前沿", "模型、算力与具身智能", ai, onAi, accent, muted)
        } }
        item { PreferenceGroup("视频平台", panel, muted) {
            PreferenceToggle("YouTube", "海外官方与道路实测", youtube, onYoutube, accent, muted)
            PreferenceToggle("哔哩哔哩", "国内媒体与评测创作者", bilibili, onBilibili, accent, muted)
        } }
        item { PreferenceGroup("内容范围", panel, muted) {
            PreferenceChoices("时间范围", listOf("24 小时" to "1", "3 天" to "3", "7 天" to "7", "14 天" to "14"), days.toString(), { onDays(it.toInt()) }, accent, muted)
        } }
        item { PreferenceGroup("关于", panel, muted) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("智驾情报", color = foreground, fontWeight = FontWeight.SemiBold)
                    Text("版本 $currentVersion", color = muted, style = MaterialTheme.typography.bodySmall)
                }
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable(onClick = onCheckUpdates)
                ) {
                    Text("检查更新", color = accent, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(updateStatus, color = muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (latestVersion.isNotBlank() && latestVersion != currentVersion) {
                    Text("最新 $latestVersion", color = accent, style = MaterialTheme.typography.labelMedium)
                }
            }
            if (downloadUrl.isNotBlank()) {
                Surface(
                    color = accent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onDownloadUpdate)
                ) {
                    Text("下载并更新", color = if (accent == Color(0xFF8DE9DD)) Color(0xFF10201E) else Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 11.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            if (releaseNotes.isNotBlank() && latestVersion.isNotBlank() && latestVersion != currentVersion) {
                Text(releaseNotes.take(140), color = muted, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            }
        } }
        item { Spacer(Modifier.height(22.dp)) }
    }
}

@Composable
private fun PreferenceGroup(title: String, panel: Color, muted: Color, content: @Composable () -> Unit) {
    Column {
        Text(title, color = muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 4.dp, bottom = 7.dp))
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 5.dp)) { content() }
        }
    }
}

@Composable
private fun PreferenceToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit, accent: Color, muted: Color) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
            Text(subtitle, color = muted, style = MaterialTheme.typography.bodySmall)
        }
        Text(if (checked) "开" else "关", color = if (checked) accent else muted, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PreferenceChoices(title: String, choices: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, accent: Color, muted: Color) {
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
                    Text(label, color = if (active) accent else muted, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(vertical = 10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun StoryCard(story: Story, saved: Boolean, onBookmark: () -> Unit, onOpen: () -> Unit, onShare: () -> Unit) {
    var imageFailed by remember(story.link) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            if (story.kind == "实测视频") {
                if (story.imageUrl.startsWith("http") && !imageFailed) {
                    AsyncImage(
                        model = story.imageUrl,
                        contentDescription = "智驾实测视频封面",
                        modifier = Modifier.fillMaxWidth().height(205.dp).background(Color(0xFF183441), RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                        onError = { imageFailed = true }
                    )
                } else {
                    Box(
                        Modifier.fillMaxWidth().height(170.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("▶", color = Color(0xFF36D6C5), style = MaterialTheme.typography.headlineLarge)
                            Text("智驾实测视频", color = Color.White, fontWeight = FontWeight.Bold)
                            Text(if (imageFailed) "封面加载失败 · 点击卡片查看原视频" else "视频来源封面获取中",
                                color = Color(0xFF9AB0BC), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(story.source, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Text(formatStoryTime(story), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Text(story.title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (saved) "★ 已收藏" else "☆ 收藏",
                    color = if (saved) Color(0xFFB07820) else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clickable(onClick = onBookmark).padding(horizontal = 8.dp, vertical = 6.dp)
                )
                Text(
                    text = "↗ 分享",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clickable(onClick = onShare).padding(start = 8.dp, end = 2.dp, top = 6.dp, bottom = 6.dp)
                )
            }
        }
    }
}

private data class ReleaseInfo(val version: String, val notes: String, val apkUrl: String, val status: String)

private fun fetchLatestRelease(currentVersion: String): ReleaseInfo {
    return runCatching {
        val connection = (URL("https://api.github.com/repos/hunterlew/AutoPilot-Intelligence/releases/latest")
            .openConnection() as HttpURLConnection).apply {
            connectTimeout = 9000
            readTimeout = 10000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ZhiJiaIntelligence-Android")
        }
        try {
            if (connection.responseCode == 404) {
                return ReleaseInfo("", "", "", "暂未发布正式更新")
            }
            if (connection.responseCode !in 200..299) {
                return ReleaseInfo("", "", "", "更新服务暂不可用，请稍后重试")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").removePrefix("v")
            val notes = json.optString("body")
            val assets = json.optJSONArray("assets")
            var apk = ""
            if (assets != null) for (i in 0 until assets.length()) {
                val item = assets.optJSONObject(i) ?: continue
                val name = item.optString("name")
                if (name.endsWith(".apk", true)) {
                    apk = item.optString("browser_download_url")
                    break
                }
            }
            val newer = compareVersions(tag, currentVersion) > 0
            val status = when {
                tag.isBlank() -> "暂未找到正式发布版本"
                !newer -> "当前已是最新版本"
                apk.isBlank() -> "发现新版本，但发布页暂未提供 APK 安装包"
                else -> "发现新版本，可下载更新"
            }
            ReleaseInfo(tag, notes, if (newer) apk else "", status)
        } finally { connection.disconnect() }
    }.getOrElse { ReleaseInfo("", "", "", "检查失败，请稍后重试或检查网络") }
}

private fun compareVersions(a: String, b: String): Int {
    val left = a.split(".").map { it.toIntOrNull() ?: 0 }
    val right = b.split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(left.size, right.size)) {
        val x = left.getOrElse(i) { 0 }
        val y = right.getOrElse(i) { 0 }
        if (x != y) return x.compareTo(y)
    }
    return 0
}

private fun formatStoryTime(story: Story): String {
    val timestamp = if (story.publishedAt > 0L) story.publishedAt else parsePublishedAt(story.published)
    return if (timestamp > 0L) "发布于 " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(java.util.Date(timestamp))
    else "时间待确认"
}

private fun loadStories(includeYouTube: Boolean = true, includeBilibili: Boolean = true, daysWindow: Int = 14): List<Story> {
    val searches = listOf(
        SearchFeed("FSD Tesla software update OTA version when:7d", "智能驾驶", "版本更新"),
        SearchFeed("华为 ADS 乾崑智驾 OTA 小鹏 XNGP 理想 AD Max 蔚来 NOP 版本更新 when:14d", "智能驾驶", "版本更新"),
        SearchFeed("智能驾驶 辅助驾驶 OTA 推送 新版本 版本号 when:14d", "智能驾驶", "版本更新"),
        SearchFeed("Alex智能车研究所 智驾纽北 辅助驾驶系统实测 when:14d", "智能驾驶", "行业动态"),
        SearchFeed("智驾先生 城市NOA 高速NOA 辅助驾驶实测 when:14d", "智能驾驶", "行业动态"),
        SearchFeed("电动知士大雨 特斯拉 FSD 版本实测 when:14d", "智能驾驶", "行业动态"),
        SearchFeed("Dirty Tesla Chuck Cook AI DRIVR Whole Mars Catalog FSD test when:14d", "智能驾驶", "行业动态"),
        SearchFeed("自动驾驶 量产 技术进展 安全 产业政策 when:14d", "智能驾驶", "行业动态"),
        SearchFeed("OpenAI GPT model release ChatGPT new model when:14d", "AI", "行业动态"),
        SearchFeed("Google DeepMind Gemini model release research when:14d", "AI", "行业动态"),
        SearchFeed("Anthropic Claude model release AI research when:14d", "AI", "行业动态"),
        SearchFeed("Meta Llama open source model release when:14d", "AI", "行业动态"),
        SearchFeed("AI agent autonomous agent product launch benchmark when:14d", "AI", "行业动态"),
        SearchFeed("embodied AI humanoid robot foundation model robotics when:14d", "AI", "行业动态"),
        SearchFeed("AI chips GPU accelerator computing infrastructure when:14d", "AI", "行业动态"),
        SearchFeed("multimodal model reasoning coding model benchmark release when:14d", "AI", "行业动态")
    )
    val videoStories = buildList {
        if (includeYouTube) {
            addAll(fetchYouTubeVideos("Dirty Tesla FSD software update test"))
            addAll(fetchYouTubeVideos("Chuck Cook Tesla FSD version test drive"))
            addAll(fetchYouTubeVideos("AI DRIVR Tesla FSD real world test"))
            addAll(fetchYouTubeVideos("Whole Mars Catalog FSD testing"))
            addAll(fetchYouTubeVideos("Tesla FSD latest software update real world test"))
            addAll(fetchYouTubeVideos("Waymo robotaxi autonomous driving test"))
            addAll(fetchYouTubeVideos("Huawei ADS intelligent driving road test"))
            addAll(fetchYouTubeVideos("China NOA autonomous driving road test"))
        }
        if (includeBilibili) {
            addAll(fetchBilibiliVideos("智驾 实测"))
            addAll(fetchBilibiliVideos("华为 ADS 城区 NCA 实测"))
            addAll(fetchBilibiliVideos("特斯拉 FSD 实测"))
            addAll(fetchBilibiliVideos("Alex智能车研究所 智驾实测"))
            addAll(fetchBilibiliVideos("智驾先生 城区NOA 实测"))
            addAll(fetchBilibiliVideos("电动知士大雨 特斯拉 FSD 实测"))
        }
    }
    val cutoff = System.currentTimeMillis() - daysWindow.toLong() * 24 * 60 * 60 * 1000
    return (searches.flatMap { feed -> runCatching { fetchRss(feed) }.getOrDefault(emptyList()) } + videoStories)
        .distinctBy { it.link }
        .filter { it.publishedAt >= cutoff }
        .sortedByDescending { it.publishedAt }
}

private fun fetchYouTubeVideos(query: String): List<Story> {
    // YouTube's legacy feeds/videos.xml endpoint does not support search_query.
    // Use RSSHub's YouTube search route and parse both RSS and Atom responses.
    val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
    val address = "https://rsshub.app/youtube/search/$encoded"
    return runCatching {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            setRequestProperty("Accept", "application/atom+xml, application/rss+xml, application/xml, text/xml")
        }
        try {
            if (connection.responseCode !in 200..299) return@runCatching emptyList()
            connection.inputStream.use { stream ->
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
                parser.setInput(stream, "UTF-8")
                val result = mutableListOf<Story>()
                var inItem = false
                var title = ""
                var link = ""
                var published = ""
                var author = "YouTube"
                var thumbnail = ""
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            val tag = parser.name.lowercase(Locale.ROOT)
                            when (tag) {
                                "item", "entry" -> {
                                    inItem = true
                                    title = ""; link = ""; published = ""; author = "YouTube"; thumbnail = ""
                                }
                                "title" -> if (inItem && title.isBlank()) title = parser.nextText().trim()
                                "link" -> if (inItem) {
                                    val href = parser.getAttributeValue(null, "href")
                                    val rel = parser.getAttributeValue(null, "rel")
                                    if (!href.isNullOrBlank() && (rel == null || rel == "alternate" || link.isBlank())) link = href
                                    else if (href.isNullOrBlank() && link.isBlank()) link = parser.nextText().trim()
                                }
                                "published", "pubdate", "updated" -> if (inItem && published.isBlank()) published = parser.nextText().trim()
                                "name", "author" -> if (inItem && author == "YouTube") {
                                    if (tag == "author") author = "YouTube 搜索"
                                    else author = parser.nextText().trim()
                                }
                                "thumbnail", "content" -> if (inItem && thumbnail.isBlank()) {
                                    thumbnail = parser.getAttributeValue(null, "url")
                                        ?: parser.getAttributeValue("http://search.yahoo.com/mrss/", "url").orEmpty()
                                }
                                "enclosure" -> if (inItem && thumbnail.isBlank()) thumbnail = parser.getAttributeValue(null, "url").orEmpty()
                            }
                        }
                        XmlPullParser.END_TAG -> if ((parser.name.equals("item", true) || parser.name.equals("entry", true)) && inItem) {
                            val videoId = Regex("""(?:youtube\.com/watch\?v=|youtu\.be/|youtube\.com/shorts/)([A-Za-z0-9_-]{11})""")
                                .find(link)?.groupValues?.getOrNull(1)
                            val image = thumbnail.ifBlank { videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }.orEmpty() }
                            val timestamp = parsePublishedAt(published).takeIf { it > 0L }
                                ?: runCatching { Instant.parse(published).toEpochMilli() }.getOrDefault(0L)
                            if (title.isNotBlank() && link.startsWith("http") && (link.contains("youtube.com") || link.contains("youtu.be"))) {
                                result.add(Story(title, link, "YouTube · $author", published, "智能驾驶", "实测视频", image, timestamp))
                            }
                            inItem = false
                        }
                    }
                    event = parser.next()
                }
                result
            }
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(emptyList())
}

private fun fetchBilibiliVideos(query: String): List<Story> {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val address = "https://api.bilibili.com/x/web-interface/search/type?search_type=video&order=pubdate&keyword=$encoded&page=1"
    return runCatching {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9000
            readTimeout = 10000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            setRequestProperty("Referer", "https://www.bilibili.com/")
        }
        try {
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val items = JSONObject(body).optJSONObject("data")?.optJSONArray("result") ?: return@runCatching emptyList()
            val result = mutableListOf<Story>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val bvid = item.optString("bvid")
                if (bvid.isBlank()) continue
                val rawTitle = item.optString("title").replace(Regex("<[^>]+>"), "")
                val title = android.text.Html.fromHtml(rawTitle, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
                val rawPic = item.optString("pic")
                val image = when {
                    rawPic.startsWith("//") -> "https:$rawPic"
                    rawPic.startsWith("http") -> rawPic
                    else -> ""
                }
                val timestamp = item.optLong("pubdate") * 1000L
                val author = item.optString("author", "创作者")
                val link = item.optString("arcurl").ifBlank { "https://www.bilibili.com/video/$bvid" }
                if (title.isNotBlank()) {
                    result.add(Story(title, link, "哔哩哔哩 · $author", timestamp.toString(), "智能驾驶", "实测视频", image, timestamp))
                }
            }
            result
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(emptyList())
}

private data class SearchFeed(val term: String, val category: String, val kind: String)

private fun fetchRss(feed: SearchFeed): List<Story> {
    val encoded = URLEncoder.encode(feed.term, "UTF-8")
    val address = "https://news.google.com/rss/search?q=$encoded&hl=zh-CN&gl=CN&ceid=CN:zh-Hans"
    val connection = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10000
        readTimeout = 12000
        setRequestProperty("User-Agent", "ZhiJiaIntelligence/1.1 (Android RSS reader)")
    }
    try {
        connection.inputStream.use { stream ->
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setInput(stream, "UTF-8")
            val result = mutableListOf<Story>()
            var event = parser.eventType
            var inItem = false
            var title = ""
            var link = ""
            var pubDate = ""
            var description = ""
            var source = "公开 RSS"
            var imageUrl = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "item" -> {
                            inItem = true
                            title = ""
                            link = ""
                            pubDate = ""
                            description = ""
                            source = "公开 RSS"
                            imageUrl = ""
                        }
                        "title" -> if (inItem) title = parser.nextText().trim()
                        "link" -> if (inItem) link = parser.nextText().trim()
                        "pubDate" -> if (inItem) pubDate = parser.nextText().trim()
                        "description" -> if (inItem) description = parser.nextText()
                        "source" -> if (inItem) source = parser.nextText().trim()
                        "thumbnail" -> if (inItem) imageUrl = parser.getAttributeValue("http://search.yahoo.com/mrss/", "url") ?: imageUrl
                        "content" -> if (inItem && imageUrl.isBlank()) imageUrl = parser.getAttributeValue("http://search.yahoo.com/mrss/", "url") ?: imageUrl
                        "enclosure" -> if (inItem && imageUrl.isBlank()) imageUrl = parser.getAttributeValue(null, "url") ?: imageUrl
                    }
                    XmlPullParser.END_TAG -> if (parser.name == "item" && inItem) {
                        if (title.isNotBlank() && link.startsWith("http")) {
                            val publishedAt = parsePublishedAt(pubDate)
                            result.add(Story(title, link, source, pubDate, feed.category, feed.kind, imageUrl.ifBlank { extractThumbnail(description, link) }, publishedAt))
                        }
                        inItem = false
                    }
                }
                event = parser.next()
            }
            return result
        }
    } finally {
        connection.disconnect()
    }
}

private fun parsePublishedAt(value: String): Long {
    if (value.isBlank()) return 0L
    val patterns = listOf("EEE, dd MMM yyyy HH:mm:ss Z", "EEE, d MMM yyyy HH:mm:ss z", "EEE, d MMM yyyy HH:mm:ss Z")
    for (pattern in patterns) {
        try { return SimpleDateFormat(pattern, Locale.US).parse(value)?.time ?: continue }
        catch (_: Exception) { }
    }
    return 0L
}

private fun extractThumbnail(description: String, link: String): String {
    val htmlImage = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        .find(description)?.groupValues?.getOrNull(1).orEmpty()
    if (htmlImage.startsWith("https://") || htmlImage.startsWith("http://")) return htmlImage
    val videoId = Regex("""(?:youtube\.com/watch\?v=|youtu\.be/)([A-Za-z0-9_-]{11})""")
        .find(link)?.groupValues?.getOrNull(1)
    return if (videoId != null) "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" else ""
}
