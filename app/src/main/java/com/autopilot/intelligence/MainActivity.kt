package com.autopilot.intelligence

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import android.os.Bundle
import android.util.Xml
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowInsetsControllerCompat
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
    val publishedAt: Long = 0L,
    val relatedCount: Int = 1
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
    val prefs = remember { context.getSharedPreferences("zhijia_preferences", android.content.Context.MODE_PRIVATE) }
    val stories = remember { mutableStateListOf<Story>().apply { addAll(readStories(prefs, "stories_cache")) } }
    val bookmarks = remember { mutableStateListOf<String>().apply { addAll(prefs.getStringSet("bookmarks", emptySet())?.toSet().orEmpty()) } }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf("行业动态") }
    var previousSection by remember { mutableStateOf("行业动态") }
    var homeFilter by remember { mutableStateOf("全部") }
    val hotwords = remember { mutableStateListOf<String>().apply { addAll(prefsHotwords(context)) } }
    var manageHotwords by remember { mutableStateOf(false) }
    var hotwordInput by remember { mutableStateOf("") }
    var editingHotword by remember { mutableStateOf<String?>(null) }
    var themeMode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
    var youtubeEnabled by remember { mutableStateOf(prefs.getBoolean("youtube", false)) }
    var bilibiliEnabled by remember { mutableStateOf(prefs.getBoolean("bilibili", true)) }
    var daysWindow by remember { mutableStateOf(prefs.getInt("days", 14)) }
    var focusTesla by remember { mutableStateOf(prefs.getBoolean("focus_tesla", true)) }
    var focusChina by remember { mutableStateOf(prefs.getBoolean("focus_china", true)) }
    var focusAI by remember { mutableStateOf(prefs.getBoolean("focus_ai", true)) }
    var updateStatus by remember { mutableStateOf("尚未检查") }
    var updateChannel by remember { mutableStateOf(prefs.getString("update_channel", "beta") ?: "beta") }
    var latestVersion by remember { mutableStateOf("") }
    var releaseNotes by remember { mutableStateOf("") }
    var downloadUrl by remember { mutableStateOf("") }
    var downloadSha256 by remember { mutableStateOf("") }
    var downloadedApkPath by remember { mutableStateOf("") }
    val currentVersion = BuildConfig.VERSION_NAME
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val dark = when (themeMode) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val bg = if (dark) Color(0xFF0D1118) else Color(0xFFF4F7FC)
    val panel = if (dark) Color(0xFF171F2B) else Color.White
    val accent = if (dark) Color(0xFF69B7FF) else Color(0xFF1769E0)
    val foreground = if (dark) Color(0xFFF4F7FC) else Color(0xFF142033)
    val muted = if (dark) Color(0xFF9AA9BC) else Color(0xFF748198)

    val activityWindow = (context as? ComponentActivity)?.window
    SideEffect {
        activityWindow?.statusBarColor = bg.toArgb()
        activityWindow?.let { window ->
            WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !dark
        }
    }

    suspend fun refresh() {
        if (loading) return
        loading = true
        error = null
        try {
            val fresh = withContext(Dispatchers.IO) { loadStories(youtubeEnabled, bilibiliEnabled, daysWindow) }
            val cutoff = System.currentTimeMillis() - daysWindow.toLong() * 24 * 60 * 60 * 1000
            val latest = mergeStoryCache(stories.toList(), fresh, cutoff, 160)
            if (latest.isNotEmpty()) {
                stories.clear()
                stories.addAll(latest)
                prefs.edit().putString("stories_cache", serializeStories(latest)).apply()
                val saved = readStories(prefs, "bookmark_story_cache").associateBy { it.link }.toMutableMap()
                latest.filter { bookmarks.contains(it.link) }.forEach { saved[it.link] = it }
                prefs.edit().putString("bookmark_story_cache", serializeStories(saved.values.toList())).apply()
                if (fresh.isEmpty()) error = "本次没有获取到新内容，已保留上次缓存。"
            } else {
                error = "暂时没有获取到符合时间范围的内容，请稍后刷新。"
            }
        } catch (e: Exception) {
            error = if (stories.isNotEmpty()) "刷新失败，当前显示的是上次缓存；请检查网络后重试。"
                else "暂时无法连接公开情报源，请检查网络后重试。"
        } finally {
            loading = false
            listState.animateScrollToItem(0)
        }
    }
    BackHandler(enabled = section == "设置" || manageHotwords) {
        if (manageHotwords) { manageHotwords = false; hotwordInput = ""; editingHotword = null }
        else section = previousSection
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(section) {
        listState.scrollToItem(0)
        // Auto-refresh when switching to empty sections (especially video)
        val hasSectionData = stories.any { story ->
            when (section) {
                "实测视频" -> story.kind == "实测视频"
                "AI 前沿" -> story.category == "AI"
                "行业动态" -> story.kind != "实测视频" && story.category != "AI"
                else -> true
            }
        }
        if (!hasSectionData && !loading) {
            scope.launch { refresh() }
        }
    }

    // --- New Year Easter Egg ---
    val isNewYear = remember { isNewYearPeriod() }
    var showNewYearDialog by remember { mutableStateOf(false) }
    LaunchedEffect(isNewYear) {
        if (isNewYear) {
            val showedKey = "new_year_dialog_shown_${LocalDate.now(ZoneId.of("Asia/Shanghai")).year}"
            if (!prefs.getBoolean(showedKey, false)) {
                showNewYearDialog = true
                prefs.edit().putBoolean(showedKey, true).apply()
            }
        }
    }
    if (showNewYearDialog && isNewYear) {
        val greeting = getNewYearGreeting()
        AlertDialog(
            onDismissRequest = { showNewYearDialog = false },
            title = { Text("🎆 $greeting") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("感谢您一整年的陪伴！智驾情报将在新的一年继续为您追踪行业动态、实测视频和 AI 前沿进展。")
                    Text("祝您 2027 年出行平安、万事胜意！", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewYearDialog = false }) { Text("好的") }
            }
        )
    }

    val sourceStories = if (section == "收藏") (stories.toList() + readStories(prefs, "bookmark_story_cache")).distinctBy { it.link } else stories
    val visible = sourceStories.filter { story ->
        val matchesFocus = when {
            story.title.contains("Tesla", true) || story.title.contains("特斯拉", true) || story.source.contains("Tesla", true) -> focusTesla
            story.category == "AI" -> focusAI
            else -> focusChina || section == "收藏"
        }
        val matchesSection = when (section) {
            "实测视频" -> story.kind == "实测视频"
            "行业动态" -> story.kind != "实测视频" && story.category != "AI"
            "AI 前沿" -> story.category == "AI"
            "收藏" -> bookmarks.contains(story.link)
            else -> true
        }
        matchesFocus && matchesSection && (query.isBlank() ||
            story.title.contains(query, true) || story.source.contains(query, true))
    }.sortedByDescending { it.publishedAt }
    val editorialVisible = when (section) { "行业动态" -> clusterRelatedEvents(visible); "AI 前沿" -> clusterAiStories(visible); else -> visible }

    MaterialTheme(
        colorScheme = if (dark) androidx.compose.material3.darkColorScheme(
            primary = accent, secondary = accent, background = bg, surface = panel,
            onBackground = foreground, onSurface = foreground, onSurfaceVariant = muted
        ) else androidx.compose.material3.lightColorScheme(
            primary = accent, secondary = accent, background = bg, surface = panel,
            onBackground = foreground, onSurface = foreground, onSurfaceVariant = muted
        )
    ) {
        if (manageHotwords) {
            AlertDialog(
                onDismissRequest = { manageHotwords = false; hotwordInput = ""; editingHotword = null },
                title = { Text("管理搜索热词") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("点击已有热词可编辑，使用删除按钮移除。", color = muted, style = MaterialTheme.typography.bodySmall)
                        hotwords.forEach { word ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(word, modifier = Modifier.weight(1f), color = foreground)
                                TextButton(onClick = { editingHotword = word; hotwordInput = word }) { Text("编辑") }
                                TextButton(onClick = {
                                    hotwords.remove(word)
                                    prefs.edit().putStringSet("search_hotwords", hotwords.toSet()).apply()
                                    if (editingHotword == word) { editingHotword = null; hotwordInput = "" }
                                }) { Text("删除") }
                            }
                        }
                        TextField(value = hotwordInput, onValueChange = { hotwordInput = it }, singleLine = true,
                            label = { Text(if (editingHotword == null) "添加热词" else "修改热词") })
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val value = hotwordInput.trim()
                        if (value.isNotEmpty()) {
                            editingHotword?.let { hotwords.remove(it) }
                            if (!hotwords.contains(value)) hotwords.add(value)
                            prefs.edit().putStringSet("search_hotwords", hotwords.toSet()).apply()
                        }
                        hotwordInput = ""; editingHotword = null
                    }) { Text(if (editingHotword == null) "添加" else "保存") }
                },
                dismissButton = { TextButton(onClick = { manageHotwords = false; hotwordInput = ""; editingHotword = null }) { Text("完成") } }
            )
        }
        Scaffold(
            containerColor = bg,
            topBar = {
                // Modern header with LargeTopAppBar
                TopAppBar(
                    title = {
                        Text(
                            when (section) {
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
                        IconButton(onClick = { showSearch = !showSearch }) {
                            Icon(Icons.Filled.Search, contentDescription = "搜索", tint = muted)
                        }
                        IconButton(onClick = { previousSection = section; section = "设置" }) {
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
                if (section != "设置") {
                    NavigationBar(containerColor = panel, contentColor = muted) {
                        val tabs = listOf(
                            "行业动态" to Icons.Filled.Article,
                            "实测视频" to Icons.Filled.PlayArrow,
                            "AI 前沿" to Icons.Filled.Bolt,
                            "收藏" to Icons.Filled.Favorite
                        )
                        tabs.forEach { (name, icon) ->
                            val selected = section == name
                            NavigationBarItem(
                                selected = selected,
                                onClick = { section = name; query = "" },
                                icon = { Icon(icon, contentDescription = name, tint = if (selected) accent else muted) },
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
                if (section == "设置") {
                    SettingsPage(
                        themeMode, { themeMode = it; prefs.edit().putString("theme", it).apply() },
                        youtubeEnabled, { youtubeEnabled = it; prefs.edit().putBoolean("youtube", it).apply(); scope.launch { refresh() } },
                        bilibiliEnabled, { bilibiliEnabled = it; prefs.edit().putBoolean("bilibili", it).apply(); scope.launch { refresh() } },
                        daysWindow, { daysWindow = it; prefs.edit().putInt("days", it).apply(); scope.launch { refresh() } },
                        focusTesla, { focusTesla = it; prefs.edit().putBoolean("focus_tesla", it).apply() },
                        focusChina, { focusChina = it; prefs.edit().putBoolean("focus_china", it).apply() },
                        focusAI, { focusAI = it; prefs.edit().putBoolean("focus_ai", it).apply() },
                        updateChannel, { updateChannel = it; prefs.edit().putString("update_channel", it).apply() },
                        currentVersion, updateStatus, latestVersion, releaseNotes, downloadUrl, downloadedApkPath,
                        { scope.launch {
                            updateStatus = "正在检查更新…"
                            downloadedApkPath = ""
                            val info = withContext(Dispatchers.IO) { fetchLatestRelease(currentVersion, updateChannel) }
                            latestVersion = info.version; releaseNotes = info.notes
                            downloadUrl = info.apkUrl; downloadSha256 = info.sha256; updateStatus = info.status
                        } },
                        { if (downloadUrl.isNotBlank()) scope.launch {
                            updateStatus = "正在下载更新…"
                            runCatching {
                                val file = withContext(Dispatchers.IO) {
                                    downloadAndVerifyApk(downloadUrl, latestVersion, downloadSha256, context.cacheDir, context.packageName, context.packageManager)
                                }
                                downloadedApkPath = file.absolutePath
                                updateStatus = "下载并校验完成。正在准备安装…"
                                if (android.os.Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()) {
                                    launchApkInstaller(context, file)
                                    updateStatus = "已打开系统安装界面，请确认安装。"
                                } else {
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)))
                                    updateStatus = "请允许智驾情报安装应用，返回后点击‘安装更新’。"
                                }
                            }.onFailure { updateStatus = "下载或校验失败：${it.message ?: "请重试"}" }
                        } },
                        { if (downloadedApkPath.isNotBlank()) {
                            val file = File(downloadedApkPath)
                            if (file.exists()) {
                                if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName)))
                                    updateStatus = "请允许安装应用，返回后再次点击‘安装更新’。"
                                } else runCatching { launchApkInstaller(context, file); updateStatus = "已打开系统安装界面，请确认安装。" }
                                    .onFailure { updateStatus = "无法启动安装：${it.message ?: "请重试"}" }
                            } else { downloadedApkPath = ""; updateStatus = "安装包已不存在，请重新下载。" }
                        } },
                        accent, panel, foreground, muted, isNewYear
                    )
                } else {
                    if (showSearch) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                            Surface(
                                color = if (dark) Color(0xFF1A2431) else Color(0xFFE9EEF5),
                                shape = RoundedCornerShape(28.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = muted, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    BasicTextField(
                                        value = query, onValueChange = { query = it },
                                        modifier = Modifier.weight(1f), singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = foreground),
                                        decorationBox = { inner ->
                                            if (query.isEmpty()) Text("搜索新闻、车型、模型…", color = muted, style = MaterialTheme.typography.bodyMedium)
                                            inner()
                                        }
                                    )
                                    if (query.isNotEmpty()) {
                                        Text(
                                            "清除", color = accent, style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.clickable { query = "" }.padding(start = 8.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("热搜", color = muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "管理", color = accent, style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.clickable { manageHotwords = true }.padding(vertical = 4.dp)
                                )
                            }
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                hotwords.forEach { word ->
                                    Surface(
                                        color = if (dark) Color(0xFF1C2735) else Color(0xFFEDF2F8),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.clickable { query = word }
                                    ) {
                                        Text(
                                            word, color = if (dark) Color(0xFFC6D7EB) else Color(0xFF42536B),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    PullToRefreshBox(
                        isRefreshing = loading,
                        onRefresh = { if (!loading) scope.launch { refresh() } },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Keep the scrollable list inside the pull-to-refresh container.
                        Box(Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when {
                                loading && stories.isEmpty() -> item {
                                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = accent)
                                    }
                                }
                                error != null && editorialVisible.isEmpty() -> item {
                                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(error ?: "加载失败", color = muted)
                                            Button(onClick = { if (!loading) scope.launch { refresh() } }) { Text("重新加载") }
                                            Text("也可以下拉页面重试", color = muted, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                editorialVisible.isEmpty() -> item {
                                    Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(if (section == "收藏") "还没有收藏内容" else if (section == "实测视频") "暂时没有加载到实测视频" else "暂无匹配内容", color = muted)
                                            if (section != "收藏") Button(onClick = { if (!loading) scope.launch { refresh() } }) { Text("重新加载") }
                                            Text("下拉页面也可以重试", color = muted, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                else -> {
                                    items(editorialVisible, key = { it.link }) { story ->
                                        StoryCard(story, bookmarks.contains(story.link),
                                            { toggleBookmark(bookmarks, story, prefs) },
                                            { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(story.link))) } },
                                            { shareStory(context, story) })
                                    }
                                    item { Spacer(Modifier.height(12.dp)) }
                                }
                            }
                        }
                        if (listState.firstVisibleItemIndex > 0) {
                            Surface(
                                color = accent,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(28.dp),
                                shadowElevation = 6.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                                    .padding(end = 20.dp, bottom = 18.dp)
                                    .clickable { scope.launch { listState.animateScrollToItem(0) } }
                            ) {
                                Text("↑", modifier = Modifier.padding(horizontal = 17.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                        }
                        // --- New Year Snowfall Overlay ---
                        if (isNewYear) {
                            SnowfallOverlay(modifier = Modifier.fillMaxSize(), isDark = dark)
                        }
                    }
                }
            }
        }
    }
}

private fun toggleBookmark(bookmarks: androidx.compose.runtime.snapshots.SnapshotStateList<String>, story: Story, prefs: android.content.SharedPreferences) {
    val snapshots = readStories(prefs, "bookmark_story_cache").associateBy { it.link }.toMutableMap()
    if (bookmarks.contains(story.link)) {
        bookmarks.remove(story.link)
        snapshots.remove(story.link)
    } else {
        bookmarks.add(story.link)
        snapshots[story.link] = story
    }
    prefs.edit().putStringSet("bookmarks", bookmarks.toSet())
        .putString("bookmark_story_cache", serializeStories(snapshots.values.toList())).apply()
}

private fun prefsHotwords(context: android.content.Context): Set<String> {
    val prefs = context.getSharedPreferences("zhijia_preferences", android.content.Context.MODE_PRIVATE)
    return prefs.getStringSet("search_hotwords", null)?.toSet() ?: linkedSetOf("特斯拉", "ChatGPT", "卓驭")
}

private fun shareStory(context: android.content.Context, story: Story) {
    val text = buildString {
        append(story.title); append("\n来源：").append(story.source)
        if (story.published.isNotBlank()) append("\n时间：").append(story.published)
        append("\n").append(story.link)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, story.title); putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "分享智驾情报"))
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
    updateChannel: String, onUpdateChannel: (String) -> Unit,
    currentVersion: String, updateStatus: String, latestVersion: String, releaseNotes: String, downloadUrl: String, downloadedApkPath: String,
    onCheckUpdates: () -> Unit, onDownloadUpdate: () -> Unit, onInstallUpdate: () -> Unit,
    accent: Color, panel: Color, foreground: Color, muted: Color, isNewYear: Boolean
) {
    var advancedOpen by remember { mutableStateOf(false) }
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
            PreferenceGroup("阅读体验", panel, muted) {
                PreferenceChoices("外观主题", listOf("跟随系统" to "system", "浅色" to "light", "深色" to "dark"), theme, onTheme, accent, muted)
                androidx.compose.material3.HorizontalDivider(color = muted.copy(alpha = 0.14f))
                PreferenceChoices("默认内容范围", listOf("24 小时" to "1", "3 天" to "3", "7 天" to "7", "14 天" to "14"), days.toString(), { onDays(it.toInt()) }, accent, muted)
            }
        }
        item {
            PreferenceGroup("视频来源", panel, muted) {
                PreferenceToggle("哔哩哔哩", "国内直连来源，独立刷新任务", bilibili, onBilibili, accent, muted)
                androidx.compose.material3.HorizontalDivider(color = muted.copy(alpha = 0.14f))
                PreferenceToggle("YouTube", "可选来源；网络不可达时自动跳过，不影响哔哩哔哩", youtube, onYoutube, accent, muted)
            }
        }
        item {
            PreferenceGroup("应用更新", panel, muted) {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("智驾情报", color = foreground, fontWeight = FontWeight.SemiBold)
                        Text("当前版本  $currentVersion", color = muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Surface(
                        color = accent.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.clickable(onClick = onCheckUpdates)
                    ) {
                        Text("检查更新", color = accent, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                }
                Text(updateStatus, color = muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 8.dp))
                if (latestVersion.isNotBlank() && latestVersion != currentVersion) {
                    Text("发现新版本  $latestVersion", color = accent, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 8.dp))
                }
                if (downloadUrl.isNotBlank() || downloadedApkPath.isNotBlank()) {
                    Surface(
                        color = accent, shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = if (downloadedApkPath.isNotBlank()) onInstallUpdate else onDownloadUpdate)
                    ) {
                        Text(if (downloadedApkPath.isNotBlank()) "安装更新" else "下载并安装更新",
                            color = Color.White, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(vertical = 13.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                    Text("下载后会校验安装包，并交由 Android 系统完成安装确认。",
                        color = muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 7.dp))
                }
                if (releaseNotes.isNotBlank() && latestVersion.isNotBlank() && latestVersion != currentVersion) {
                    Text(releaseNotes.take(180), color = muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        item {
            PreferenceGroup("高级设置", panel, muted) {
                Row(
                    Modifier.fillMaxWidth().clickable { advancedOpen = !advancedOpen }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("更新通道", color = foreground, fontWeight = FontWeight.Medium)
                        Text(if (updateChannel == "beta") "当前：内测版" else "当前：正式版", color = muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(if (advancedOpen) "收起 －" else "展开 ＋", color = accent, style = MaterialTheme.typography.labelLarge)
                }
                if (advancedOpen) {
                    PreferenceChoices("接收版本", listOf("内测版" to "beta", "正式版" to "stable"), updateChannel, onUpdateChannel, accent, muted)
                    Text("内测版更新较快，可能包含尚未完全验证的改动；正式版以稳定发布为准。",
                        color = muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 8.dp))
                }
            }
        }
        item {
            if (isNewYear) {
                val greeting = getNewYearGreeting()
                Text(
                    "🎆 $greeting",
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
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
private fun Circle(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier.fillMaxSize()) {
        drawCircle(color)
    }
}

@Composable
private fun PreferenceToggle(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit, accent: Color, muted: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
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
                Circle(
                    modifier = Modifier.size(22.dp).padding(4.dp),
                    color = Color.White
                )
            }
        }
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
fun StoryCard(
    story: Story, saved: Boolean, onBookmark: () -> Unit, onOpen: () -> Unit,
    onShare: () -> Unit, featured: Boolean = false
) {
    var imageFailed by remember(story.link) { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(if (featured) 22.dp else 18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f))
    ) {
        Column {
            if (story.imageUrl.startsWith("http") && !imageFailed) {
                Box {
                    AsyncImage(
                        model = story.imageUrl, contentDescription = "资讯封面",
                        modifier = Modifier.fillMaxWidth().height(if (featured || story.kind == "实测视频") 210.dp else 142.dp),
                        contentScale = ContentScale.Crop, onError = { imageFailed = true }
                    )
                    if (story.kind == "实测视频") {
                        Surface(color = Color(0xCC101820), shape = RoundedCornerShape(30.dp),
                            modifier = Modifier.align(Alignment.Center)) {
                            Text("▶", color = Color.White, style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.padding(horizontal = 17.dp, vertical = 9.dp))
                        }
                    }
                    Surface(color = Color(0xB8000000), shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                        Text(when(story.kind) { "实测视频" -> "实测视频"; "版本更新" -> "版本动态"; else -> if (story.category == "AI") "AI 前沿" else "行业进展" },
                            color = Color.White, style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp))
                    }
                }
            } else if (story.kind == "实测视频") {
                Box(Modifier.fillMaxWidth().height(150.dp).background(Color(0xFF102A46)), contentAlignment = Alignment.Center) {
                    Text("▶  智驾实测视频", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.padding(if (featured) 17.dp else 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (story.relatedCount > 1) "${story.source} · 聚合 ${story.relatedCount} 条报道" else story.source, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium,
                        maxLines = 1, modifier = Modifier.weight(1f))
                    Text(formatStoryTime(story), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(8.dp))
                Text(story.title, style = if (featured) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = if (featured) 3 else 2)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                    Text(if (story.kind == "实测视频") "查看原视频  ↗" else "阅读全文  ↗",
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.weight(1f))
                    Text(if (saved) "♥" else "♡", color = if (saved) Color(0xFFE45B76) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onBookmark).padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.titleMedium)
                    Text("分享", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onShare).padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private data class ReleaseInfo(val version: String, val notes: String, val apkUrl: String, val sha256: String, val status: String)

private fun fetchLatestRelease(currentVersion: String, channel: String): ReleaseInfo {
    return runCatching {
        val connection = (URL(if (channel == "beta") "https://api.github.com/repos/hunterlew/AutoPilot-Intelligence/releases/tags/beta-latest" else "https://api.github.com/repos/hunterlew/AutoPilot-Intelligence/releases/latest")
            .openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 6500
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ZhiJiaIntelligence-Android")
        }
        try {
            if (connection.responseCode == 404) {
                return ReleaseInfo("", "", "", "", if (channel == "beta") "暂未发布内测构建" else "暂未发布正式更新")
            }
            if (connection.responseCode !in 200..299) {
                return ReleaseInfo("", "", "", "", "更新服务暂不可用，请稍后重试")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val notes = json.optString("body")
            // Rolling beta has a fixed Git tag; read its semantic version from release notes.
            val tag = if (channel == "beta") {
                Regex("版本号：([0-9]+(?:\\.[0-9]+)+(?:-[A-Za-z0-9.-]+)?)").find(notes)?.groupValues?.getOrNull(1).orEmpty()
            } else {
                json.optString("tag_name").removePrefix("v")
            }
            val assets = json.optJSONArray("assets")
            var apk = ""
            var digest = ""
            if (assets != null) for (i in 0 until assets.length()) {
                val item = assets.optJSONObject(i) ?: continue
                val name = item.optString("name")
                if (name.endsWith(".apk", true)) {
                    apk = item.optString("browser_download_url")
                    digest = item.optString("digest").removePrefix("sha256:")
                    break
                }
            }
            val newer = compareVersions(tag, currentVersion) > 0
            val status = when {
                tag.isBlank() -> if (channel == "beta") "暂未找到内测构建" else "暂未找到正式发布版本"
                !newer -> if (channel == "beta") "当前已是最新内测版" else "当前已是最新正式版"
                apk.isBlank() -> "发现新版本，但发布页暂未提供 APK 安装包"
                else -> if (channel == "beta") "发现内测更新，可下载体验" else "发现正式更新，可下载安装"
            }
            ReleaseInfo(tag, notes, if (newer) apk else "", if (newer) digest else "", status)
        } finally { connection.disconnect() }
    }.getOrElse { ReleaseInfo("", "", "", "", "检查失败，请稍后重试或检查网络") }
}


private fun downloadAndVerifyApk(
    url: String, expectedVersion: String, expectedSha256: String, cacheDir: File,
    expectedPackage: String, packageManager: android.content.pm.PackageManager
): File {
    require(url.startsWith("https://")) { "下载地址不安全" }
    val directory = File(cacheDir, "updates").apply { mkdirs() }
    val target = File(directory, "zhijia-update.apk")
    val temp = File(directory, "zhijia-update.apk.part")
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20000
        readTimeout = 30000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "ZhiJiaIntelligence-Android")
        setRequestProperty("Accept", "application/octet-stream")
    }
    try {
        val code = connection.responseCode
        require(code in 200..299) { "下载服务器返回 HTTP $code" }
        connection.inputStream.use { input -> FileOutputStream(temp).use { output -> input.copyTo(output) } }
        require(temp.length() > 100_000L) { "安装包文件不完整" }
        if (expectedSha256.isNotBlank()) {
            val md = MessageDigest.getInstance("SHA-256")
            temp.inputStream().use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) { val count = input.read(buffer); if (count < 0) break; md.update(buffer, 0, count) }
            }
            val actual = md.digest().joinToString("") { "%02x".format(it) }
            require(actual.equals(expectedSha256, true)) { "安装包完整性校验未通过" }
        }
        @Suppress("DEPRECATION")
        val archive = packageManager.getPackageArchiveInfo(temp.absolutePath, 0)
            ?: throw IllegalStateException("无法识别 APK 文件")
        require(archive.packageName == expectedPackage) { "安装包应用标识不匹配" }
        require(archive.versionName == expectedVersion) { "安装包版本与更新信息不一致" }
        if (target.exists()) target.delete()
        require(temp.renameTo(target)) { "无法保存安装包" }
        return target
    } finally {
        connection.disconnect()
        if (temp.exists()) temp.delete()
    }
}

private fun launchApkInstaller(context: android.content.Context, file: File) {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun inferCategory(title: String, fallback: String): String = when {
    isRelevantDriving(title) -> "智能驾驶"
    isRelevantAi(title) -> "AI"
    else -> fallback
}

internal fun compareVersions(a: String, b: String): Int {
    fun parse(value: String): Pair<List<Int>, String?> {
        val pieces = value.trim().split("-", limit = 2)
        val numbers = pieces[0].split(".").map { it.toIntOrNull() ?: 0 }
        return numbers to pieces.getOrNull(1)
    }
    val (leftNumbers, leftPre) = parse(a)
    val (rightNumbers, rightPre) = parse(b)
    for (i in 0 until maxOf(leftNumbers.size, rightNumbers.size)) {
        val x = leftNumbers.getOrElse(i) { 0 }
        val y = rightNumbers.getOrElse(i) { 0 }
        if (x != y) return x.compareTo(y)
    }
    if (leftPre == null && rightPre == null) return 0
    if (leftPre == null) return 1
    if (rightPre == null) return -1
    val leftIds = leftPre.split(".")
    val rightIds = rightPre.split(".")
    for (i in 0 until maxOf(leftIds.size, rightIds.size)) {
        val x = leftIds.getOrNull(i) ?: return -1
        val y = rightIds.getOrNull(i) ?: return 1
        val xn = x.toLongOrNull()
        val yn = y.toLongOrNull()
        val compared = when {
            xn != null && yn != null -> xn.compareTo(yn)
            xn != null -> -1
            yn != null -> 1
            else -> x.compareTo(y)
        }
        if (compared != 0) return compared
    }
    return 0
}

internal fun isStoryWithinWindow(publishedAt: Long, cutoff: Long): Boolean {
    // If timestamp is 0 (parsing failure), use current time instead of discarding the item
    val actualTime = if (publishedAt > 0L) publishedAt else System.currentTimeMillis()
    return actualTime >= cutoff
}

internal fun mergeStoryCache(
    existing: List<Story>,
    fresh: List<Story>,
    cutoff: Long,
    maxItems: Int = 160
): List<Story> {
    val byLink = linkedMapOf<String, Story>()
    existing.filter { isStoryWithinWindow(it.publishedAt, cutoff) }.forEach { byLink[it.link] = it }
    fresh.filter { isStoryWithinWindow(it.publishedAt, cutoff) }.forEach { byLink[it.link] = it }
    return byLink.values.sortedByDescending { it.publishedAt }.take(maxItems)
}

private fun serializeStories(stories: List<Story>): String {
    val array = org.json.JSONArray()
    stories.distinctBy { it.link }.forEach { story ->
        array.put(JSONObject().apply {
            put("title", story.title); put("link", story.link); put("source", story.source)
            put("published", story.published); put("category", story.category); put("kind", story.kind)
            put("imageUrl", story.imageUrl); put("publishedAt", story.publishedAt); put("relatedCount", story.relatedCount)
        })
    }
    return array.toString()
}

private fun readStories(prefs: android.content.SharedPreferences, key: String): List<Story> = runCatching {
    val array = org.json.JSONArray(prefs.getString(key, "[]") ?: "[]")
    (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val link = item.optString("link")
        if (!link.startsWith("http")) return@mapNotNull null
        Story(item.optString("title"), link, item.optString("source"), item.optString("published"),
            item.optString("category"), item.optString("kind"), item.optString("imageUrl"), item.optLong("publishedAt"), item.optInt("relatedCount", 1))
    }
}.getOrDefault(emptyList())

private fun formatStoryTime(story: Story): String {
    val timestamp = if (story.publishedAt > 0L) story.publishedAt else parsePublishedAt(story.published)
    return if (timestamp > 0L) "发布于 " + SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(java.util.Date(timestamp))
    else "时间待确认"
}

private fun loadStories(includeYouTube: Boolean = false, includeBilibili: Boolean = true, daysWindow: Int = 14): List<Story> {
    // News and video use independent task pools and deadlines: a slow video provider
    // must never consume the time budget reserved for industry news (or vice versa).
    val newsSearches = listOf(
        SearchFeed("华为 ADS 乾崑 小鹏 XNGP 理想 AD Max 蔚来 NOP+ 比亚迪 天神之眼 小米 HAD 智驾 OTA 新版本 更新", "智能驾驶", "版本更新"),
        SearchFeed("Momenta 元戎启行 卓驭科技 地平线 轻舟智航 智驾 项目定点 量产 交付 客户合作", "智能驾驶", "定点量产"),
        SearchFeed("智能驾驶 华为车BU 小鹏 理想 蔚来 比亚迪 小米 供应商 裁员 组织调整 团队重组 人员变动", "智能驾驶", "组织变化"),
        SearchFeed("端到端 VLA 世界模型 城市NOA 高阶辅助驾驶 算法模型 技术突破 最新进展", "智能驾驶", "技术进展"),
        SearchFeed("Robotaxi Waymo 百度 Apollo Go 萝卜快跑 自动驾驶 商业化 运营 最新进展", "智能驾驶", "技术进展"),
        SearchFeed("特斯拉 FSD 吉利 极氪 长城 零跑 智驾 辅助驾驶 OTA 新版本 量产交付", "智能驾驶", "行业动态")
    )
    val aiSearches = listOf(
        SearchFeed("OpenAI ChatGPT GPT model release update official", "AI", "模型发布"),
        SearchFeed("Google Gemini DeepMind model release update official", "AI", "模型发布"),
        SearchFeed("Anthropic Claude model release update official", "AI", "模型发布"),
        SearchFeed("Meta Muse AI model release update", "AI", "模型发布"),
        SearchFeed("DeepSeek Qwen 通义 千问 大模型 新版本 API 更新", "AI", "模型发布"),
        SearchFeed("智谱 GLM MiniMax Kimi 大模型 新版本 API 更新", "AI", "模型发布"),
        SearchFeed("ChatGPT Gemini Claude Muse 实测 对比 benchmark benchmark results", "AI", "实测评测"),
        SearchFeed("ChatGPT Gemini Claude 使用技巧 工作流 实战案例", "AI", "使用实践"),
        SearchFeed("Gemini AI Studio Antigravity 实际项目 build demo", "AI", "使用实践"),
        SearchFeed("OpenAI Codex ChatGPT API coding agent developer workflow", "AI", "开发实践"),
        SearchFeed("Claude Code Cursor agent coding workflow 实战", "AI", "开发实践"),
        SearchFeed("Meta Muse Code agent coding use case", "AI", "开发实践"),
        SearchFeed("AI agent MCP tool calling browser computer use 实测", "AI", "使用实践"),
        SearchFeed("多模态模型 图像 视频 语音 理解 生成 实测", "AI", "实测评测"),
        SearchFeed("VLA 世界模型 具身智能 模型 技术论文 benchmark", "AI", "前沿研究")
    )
    val aiTasks = mutableListOf<java.util.concurrent.Callable<List<Story>>>()
    aiSearches.forEach { feed ->
        aiTasks.add(java.util.concurrent.Callable {
            runCatching {
                fetchRss(feed, daysWindow)
                    .filter { isRelevantAi(it.title) }
                    .map { it.copy(category = "AI", kind = inferAiStoryKind(it.title, feed.kind)) }
            }.getOrDefault(emptyList())
        })
    }
    val newsTasks = mutableListOf<java.util.concurrent.Callable<List<Story>>>()
    // Independent editorial/RSS sources add reporting beyond keyword search.
    listOf(
        Triple("https://36kr.com/feed", "36氪", "all"),
        Triple("https://36kr.com/feed-newsflash", "36氪快讯", "all"),
        Triple("https://www.ithome.com/rss/", "IT之家", "all"),
        Triple("https://www.tmtpost.com/rss", "钛媒体", "all"),
        Triple("https://www.huxiu.com/rss/0.xml", "虎嗅", "all"),
        Triple("https://www.ifanr.com/feed", "爱范儿", "all")
    ).forEach { (address, sourceName, _) ->
        newsTasks.add(java.util.concurrent.Callable {
            runCatching {
                fetchRssUrl(address, sourceName, "智能驾驶", "行业动态")
                    .filter { isRelevantDriving(it.title) || isRelevantAi(it.title) }
                    .map { story ->
                        val category = if (isRelevantDriving(story.title)) "智能驾驶" else "AI"
                        story.copy(category = category, kind = inferStoryKind(story.title, story.kind))
                    }
            }.getOrDefault(emptyList())
        })
    }


    newsSearches.forEach { feed ->
        newsTasks.add(java.util.concurrent.Callable {
            runCatching {
                fetchRss(feed, daysWindow)
                    .filter { if (feed.category == "AI") isRelevantAi(it.title) else isRelevantDriving(it.title) }
                    .map { it.copy(category = feed.category, kind = inferStoryKind(it.title, it.kind)) }
            }.getOrDefault(emptyList())
        })
    }
    val bilibiliTasks = mutableListOf<java.util.concurrent.Callable<List<Story>>>()
    val youtubeTasks = mutableListOf<java.util.concurrent.Callable<List<Story>>>()
    // Keep provider queues, workers and deadlines independent. A blocked YouTube
    // connection must never consume Bilibili workers or its refresh budget.
    val videoQueries = listOf(
        "华为 ADS 乾崑 城区道路 城市NOA 道路实测",
        "小鹏 XNGP VLA 城市NOA 复杂路口 道路实测",
        "理想 AD Max 城区NOA 端到端 道路实测",
        "蔚来 NOP+ 城区领航 高速领航 道路实测",
        "比亚迪 天神之眼 城市道路 智驾实测",
        "小米 HAD 城市领航 复杂路况 实测",
        "吉利 千里浩瀚 NZP 城市NOA 道路实测",
        "极氪 NZP 城市领航 辅助驾驶 道路实测",
        "长城 Coffee Pilot 城市NOA 辅助驾驶 实测",
        "零跑 城市NOA 高速领航 辅助驾驶 实测",
        "特斯拉 FSD supervised city streets real world test",
        "Waymo robotaxi real world driving test",
        "百度 Apollo 萝卜快跑 自动驾驶 道路测试",
        "Momenta 城市NOA 智驾实测",
        "卓驭科技 城市NOA 智驾实测",
        "元戎启行 城市NOA 智驾实测",
        "地平线 HSD 城市NOA 道路实测",
        "轻舟智航 城市NOA 道路实测",
        "智能驾驶 多车横评 复杂路口 无保护左转 实测"
    )
    videoQueries.forEach { query ->
        if (includeBilibili) bilibiliTasks.add(java.util.concurrent.Callable {
            runCatching { fetchBilibiliVideos(query).filter { isRelevantVideo(it.title) && isRelevantDrivingVideo(it.title) } }.getOrDefault(emptyList())
        })
        if (includeYouTube) youtubeTasks.add(java.util.concurrent.Callable {
            runCatching { fetchYouTubeVideos(query).filter { isRelevantVideo(it.title) && isRelevantDrivingVideo(it.title) } }.getOrDefault(emptyList())
        })
    }

    // Five isolated pipelines: AI, news, Bilibili and optional YouTube never share
    // a provider executor. Bilibili receives the larger, guaranteed time budget.
    val pipelineExecutor = java.util.concurrent.Executors.newFixedThreadPool(4)
    val aiFuture = pipelineExecutor.submit<List<Story>> { collectFeedTasks(aiTasks, 10) }
    val newsFuture = pipelineExecutor.submit<List<Story>> { collectFeedTasks(newsTasks, 9) }
    val bilibiliFuture = pipelineExecutor.submit<List<Story>> { collectFeedTasks(bilibiliTasks, 25, 12) }
    val youtubeFuture = pipelineExecutor.submit<List<Story>> { collectFeedTasks(youtubeTasks, 8, 6) }
    val aiStories = runCatching { aiFuture.get(11, java.util.concurrent.TimeUnit.SECONDS) }.getOrDefault(emptyList())
    val news = runCatching { newsFuture.get(10, java.util.concurrent.TimeUnit.SECONDS) }.getOrDefault(emptyList())
    val bilibiliVideos = runCatching { bilibiliFuture.get(26, java.util.concurrent.TimeUnit.SECONDS) }.getOrDefault(emptyList())
    val youtubeVideos = runCatching { youtubeFuture.get(9, java.util.concurrent.TimeUnit.SECONDS) }.getOrDefault(emptyList())
    val videos = (bilibiliVideos + youtubeVideos).map { it.copy(category = "智能驾驶", kind = "实测视频") }
    pipelineExecutor.shutdownNow()
    val cutoff = System.currentTimeMillis() - daysWindow.toLong() * 24 * 60 * 60 * 1000
    // Keep editorial stories and original demonstration videos in their own tabs.
    val distinctNews = news.distinctBy { it.link }
        .filter { isStoryWithinWindow(it.publishedAt, cutoff) && !isDirectVideoLink(it.link) }
    val distinctVideos = videos.distinctBy { it.link }
        .filter { isStoryWithinWindow(it.publishedAt, cutoff) && isDirectVideoLink(it.link) && isRelevantDrivingVideo(it.title) }
    val distinctAi = aiStories.distinctBy { it.link }
        .filter { isStoryWithinWindow(it.publishedAt, cutoff) && !isDirectVideoLink(it.link) }
    // Preserve organic source ranking; diagnose source bias before adding vendor quotas.
    return (distinctNews + distinctAi + distinctVideos)
        .sortedWith(compareByDescending<Story> { storyPriority(it) }.thenByDescending { it.publishedAt })
}

private fun collectFeedTasks(tasks: List<java.util.concurrent.Callable<List<Story>>>, seconds: Long, workerCount: Int = 12): List<Story> {
    if (tasks.isEmpty()) return emptyList()
    val executor = java.util.concurrent.Executors.newFixedThreadPool(workerCount.coerceAtLeast(1))
    val completion = java.util.concurrent.ExecutorCompletionService<List<Story>>(executor)
    val fetched = mutableListOf<Story>()
    try {
        tasks.forEach { completion.submit(it) }
        val deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(seconds)
        var remainingTasks = tasks.size
        while (remainingTasks > 0) {
            val remaining = deadline - System.nanoTime()
            if (remaining <= 0L) break
            val future = completion.poll(remaining, java.util.concurrent.TimeUnit.NANOSECONDS) ?: break
            remainingTasks--
            runCatching { fetched.addAll(future.get()) }
        }
    } finally {
        executor.shutdownNow()
    }
    return fetched
}

private fun isDirectVideoLink(link: String): Boolean =
    link.contains("bilibili.com/video/") || link.contains("youtube.com/watch") ||
        link.contains("youtu.be/") || link.contains("youtube.com/shorts/")

internal fun isRelevantVideo(title: String): Boolean {
    val t = title.lowercase(Locale.ROOT)
    val capability = listOf(
        "智驾", "自动驾驶", "辅助驾驶", "智能驾驶", "城市noa", "城区noa",
        "高速noa", "领航辅助", "道路实测", "实测", "横评", "对比测试",
        "挑战赛", "挑战", "无保护左转", "复杂路口", "泊车", "robotaxi",
        "fsd", "xngp", "乾崑", "ads", "nop+", "had", "nzp",
        "天神之眼", "momenta", "卓驭", "元戎启行", "地平线", "轻舟智航", "waymo", "萝卜快跑"
    )
    val unrelated = listOf("新车发布", "上市售价", "到店体验", "静态体验", "外观内饰", "汽车广告")
    return capability.any { t.contains(it) } && unrelated.none { t.contains(it) }
}

private fun fetchYouTubeVideos(query: String): List<Story> {
    // YouTube's legacy feeds/videos.xml endpoint does not support search_query.
    // Use RSSHub's YouTube search route and parse both RSS and Atom responses.
    val encoded = URLEncoder.encode(query, "UTF-8").replace("+", "%20")
    val address = "https://rsshub.app/youtube/search/$encoded"
    return runCatching {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 3000
            readTimeout = 4000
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
            connectTimeout = 3000
            readTimeout = 4500
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
            setRequestProperty("Referer", "https://www.bilibili.com/")
            setRequestProperty("Cookie", "buvid3=generated; ftClickLocation=ncr")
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

private fun fetchRss(feed: SearchFeed, daysWindow: Int): List<Story> {
    val encoded = URLEncoder.encode("${feed.term} when:${daysWindow}d", "UTF-8")
    val address = "https://news.google.com/rss/search?q=$encoded&hl=zh-CN&gl=CN&ceid=CN:zh-Hans"
    val connection = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = 2500
        readTimeout = 3500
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

private fun fetchRssUrl(address: String, sourceName: String, category: String, kind: String): List<Story> {
    val connection = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = 2500
        readTimeout = 3500
        setRequestProperty("User-Agent", "ZhiJiaIntelligence/2.0 (Android RSS reader)")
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
            var published = ""
            var description = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name.lowercase(Locale.ROOT)) {
                        "item", "entry" -> { inItem = true; title = ""; link = ""; published = ""; description = "" }
                        "title" -> if (inItem && title.isBlank()) title = parser.nextText().trim()
                        "link" -> if (inItem && link.isBlank()) {
                            val href = parser.getAttributeValue(null, "href")
                            link = href ?: parser.nextText().trim()
                        }
                        "pubdate", "published", "updated" -> if (inItem && published.isBlank()) published = parser.nextText().trim()
                        "description", "summary" -> if (inItem && description.isBlank()) description = parser.nextText()
                    }
                    XmlPullParser.END_TAG -> if ((parser.name.equals("item", true) || parser.name.equals("entry", true)) && inItem) {
                        if (title.isNotBlank() && link.startsWith("http")) {
                            val time = parsePublishedAt(published)
                            result.add(Story(title, link, sourceName, published, inferCategory(title, category), kind, extractThumbnail(description, link), time))
                        }
                        inItem = false
                    }
                }
                event = parser.next()
            }
            return result
        }
    } finally { connection.disconnect() }
}

internal fun eventClusterKey(story: Story): String? {
    if (story.category == "AI" || story.kind == "实测视频") return null
    val title = story.title.lowercase(Locale.ROOT)
    val vendor = when {
        listOf("比亚迪", "天神之眼").any { title.contains(it) } -> "比亚迪"
        listOf("华为", "乾崑", "ads").any { title.contains(it) } -> "华为"
        listOf("小鹏", "xngp").any { title.contains(it) } -> "小鹏"
        listOf("理想", "ad max").any { title.contains(it) } -> "理想"
        listOf("蔚来", "nop+").any { title.contains(it) } -> "蔚来"
        listOf("小米", "had").any { title.contains(it) } -> "小米"
        listOf("吉利", "极氪", "nzp").any { title.contains(it) } -> "吉利/极氪"
        else -> return null
    }
    val isOta = listOf("ota", "推送", "版本更新", "升级", "新版本").any { title.contains(it) }
    if (!isOta) return null
    val isUrbanPilot = listOf("城区", "城市").any { title.contains(it) } &&
        listOf("领航", "noa", "导航辅助").any { title.contains(it) }
    val isHighwayPilot = title.contains("高速") &&
        listOf("领航", "noa", "导航辅助").any { title.contains(it) }
    val system = when {
        isUrbanPilot -> "城区领航OTA"
        isHighwayPilot -> "高速领航OTA"
        else -> return null
    }
    return "$vendor|$system"
}

internal fun clusterRelatedEvents(stories: List<Story>): List<Story> {
    val groups = stories.groupBy { eventClusterKey(it) ?: "link|" + it.link }
    return groups.values.map { group ->
        val ordered = group.sortedWith(
            compareByDescending<Story> { it.publishedAt }
                .thenByDescending { storyPriority(it) }
        )
        val main = ordered.first()
        val distinctSources = ordered.map { it.source.substringBefore(" · ") }.distinct().take(3)
        main.copy(
            source = if (group.size > 1) distinctSources.joinToString(" / ") else main.source,
            relatedCount = group.size
        )
    }.sortedByDescending { it.publishedAt }
}

internal fun aiModelFamily(title: String): String? {
    val t = title.lowercase(Locale.ROOT)
    val families = listOf(
        "openai" to listOf("openai", "chatgpt", "gpt-", "codex", "sora"),
        "google" to listOf("gemini", "deepmind", "google ai", "veo", "antigravity"),
        "anthropic" to listOf("claude", "anthropic"),
        "meta" to listOf("meta", "muse", "llama"),
        "deepseek" to listOf("deepseek"),
        "qwen" to listOf("qwen", "通义", "千问"),
        "kimi" to listOf("kimi", "月之暗面"),
        "zhipu" to listOf("智谱", "glm"),
        "minimax" to listOf("minimax"),
        "doubao" to listOf("豆包"),
        "wenxin" to listOf("文心"),
        "iflytek" to listOf("讯飞星火")
    )
    return families.firstOrNull { (_, keys) -> keys.any { t.contains(it) } }?.first
        ?: listOf("具身智能", "人形机器人", "世界模型", "vla", "多模态模型").firstOrNull { t.contains(it) }
}

private fun aiTitleBigrams(value: String): Set<String> {
    val normalized = value.lowercase(Locale.ROOT)
        .replace(Regex("https?://\\S+"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), "")
    if (normalized.length < 2) return setOf(normalized)
    return (0 until normalized.length - 1).map { normalized.substring(it, it + 2) }.toSet()
}

internal fun aiTitlesDescribeSameEvent(a: String, b: String): Boolean {
    val familyA = aiModelFamily(a) ?: return false
    if (familyA != aiModelFamily(b)) return false
    val versionsA = Regex("(?:gpt|gemini|claude|glm|qwen)?\\s*\\d+(?:\\.\\d+){0,2}", RegexOption.IGNORE_CASE)
        .findAll(a.lowercase(Locale.ROOT)).map { it.value.replace(" ", "") }.toSet()
    val versionsB = Regex("(?:gpt|gemini|claude|glm|qwen)?\\s*\\d+(?:\\.\\d+){0,2}", RegexOption.IGNORE_CASE)
        .findAll(b.lowercase(Locale.ROOT)).map { it.value.replace(" ", "") }.toSet()
    if (versionsA.isNotEmpty() && versionsB.isNotEmpty() && versionsA != versionsB) return false
    val left = aiTitleBigrams(a)
    val right = aiTitleBigrams(b)
    val dice = 2.0 * left.intersect(right).size / (left.size + right.size).coerceAtLeast(1)
    return dice >= 0.48 || (versionsA.isNotEmpty() && versionsA == versionsB &&
        listOf("发布", "推出", "更新", "升级", "上线", "available", "release", "launch").any {
            a.contains(it, true) && b.contains(it, true)
        })
}

internal fun clusterAiStories(stories: List<Story>): List<Story> {
    val remaining = stories.toMutableList()
    val clusters = mutableListOf<List<Story>>()
    while (remaining.isNotEmpty()) {
        val seed = remaining.removeAt(0)
        val cluster = mutableListOf(seed)
        var changed = true
        while (changed) {
            changed = false
            val iterator = remaining.iterator()
            while (iterator.hasNext()) {
                val candidate = iterator.next()
                if (cluster.any { aiTitlesDescribeSameEvent(it.title, candidate.title) }) {
                    cluster.add(candidate)
                    iterator.remove()
                    changed = true
                }
            }
        }
        clusters.add(cluster)
    }
    return clusters.map { group ->
        val main = group.maxWithOrNull(
            compareBy<Story> { it.publishedAt }.thenBy { it.title.length }
        ) ?: group.first()
        val sources = group.map { it.source.substringBefore(" · ") }.distinct().take(3)
        main.copy(
            source = if (group.size > 1) sources.joinToString(" / ") else main.source,
            relatedCount = group.size
        )
    }.sortedByDescending { it.publishedAt }
}

internal fun isRelevantDriving(title: String): Boolean {
    val coreTerms = listOf(
        "智驾", "自动驾驶", "辅助驾驶", "智能驾驶", "智能网联", "城市NOA",
        "城区NOA", "高速NOA", "Robotaxi", "ADAS", "端到端", "VLA",
        "FSD", "XNGP", "乾崑", "ADS", "NOP+", "HAD", "NZP",
        "天神之眼", "Momenta", "卓驭", "元戎启行", "地平线", "轻舟智航"
    )
    if (coreTerms.any { title.contains(it, ignoreCase = true) }) return true
    val vendor = listOf("华为", "小鹏", "理想", "蔚来", "比亚迪", "小米", "特斯拉", "Waymo", "Momenta", "卓驭", "地平线")
    val event = listOf("裁员", "组织调整", "重组", "团队", "定点", "量产", "交付", "算法", "模型", "软件", "版本", "OTA", "实测", "合作", "项目")
    return vendor.any { title.contains(it, true) } && event.any { title.contains(it, true) }
}

internal fun isRelevantDrivingVideo(title: String): Boolean {
    val drivingTerms = listOf(
        "智驾", "智能驾驶", "自动驾驶", "辅助驾驶", "NOA", "城区领航", "城市领航", "高速领航",
        "ADS", "乾崑", "XNGP", "NOP+", "天神之眼", "HAD", "NZP", "FSD",
        "Robotaxi", "Momenta", "卓驭", "元戎启行", "地平线", "轻舟智航", "Waymo", "萝卜快跑"
    )
    val evidenceTerms = listOf(
        "实测", "实拍", "第一视角", "行车记录", "测试", "道路", "路测", "挑战", "比赛", "竞赛", "横评", "对比",
        "体验", "演示", "复杂路况", "无保护", "接管", "避障", "泊车", "领航", "通勤"
    )
    val hasDriving = drivingTerms.any { title.contains(it, ignoreCase = true) }
    val hasEvidence = evidenceTerms.any { title.contains(it, ignoreCase = true) }
    // Changed: OR condition instead of AND — matches if driving OR evidence term present
    return hasDriving || hasEvidence
}

internal fun videoVendorBucket(title: String): String {
    val vendors = listOf(
        "华为" to listOf("华为", "乾崑", "ADS"),
        "小鹏" to listOf("小鹏", "XNGP"),
        "理想" to listOf("理想", "AD Max"),
        "蔚来" to listOf("蔚来", "NOP+"),
        "比亚迪" to listOf("比亚迪", "天神之眼"),
        "小米" to listOf("小米", "HAD"),
        "吉利/极氪" to listOf("吉利", "极氪", "NZP", "千里浩瀚"),
        "特斯拉" to listOf("特斯拉", "Tesla", "FSD"),
        "卓驭" to listOf("卓驭"),
        "Momenta" to listOf("Momenta"),
        "元戎启行" to listOf("元戎"),
        "地平线" to listOf("地平线", "HSD"),
        "轻舟智航" to listOf("轻舟"),
        "Waymo" to listOf("Waymo"),
        "萝卜快跑" to listOf("萝卜快跑", "百度 Apollo")
    )
    return vendors.firstOrNull { (_, terms) ->
        terms.any { term ->
            if (term.all { it.code < 128 && it.isLetter() }) {
                Regex("""(?i)(?<![A-Za-z])${Regex.escape(term)}(?![A-Za-z])""").containsMatchIn(title)
            } else title.contains(term, ignoreCase = true)
        }
    }?.first ?: "其他智驾"
}

internal fun balanceVideoCoverage(stories: List<Story>, perVendorLimit: Int = 8): List<Story> {
    val buckets = stories.groupBy { videoVendorBucket(it.title) }
        .mapValues { (_, items) -> items.sortedByDescending { it.publishedAt }.take(perVendorLimit) }
    val orderedBuckets = buckets.entries.sortedByDescending { (_, items) ->
        items.maxOfOrNull { it.publishedAt } ?: 0L
    }
    val result = mutableListOf<Story>()
    val maxSize = orderedBuckets.maxOfOrNull { it.value.size } ?: 0
    for (index in 0 until maxSize) {
        orderedBuckets.forEach { (_, items) -> items.getOrNull(index)?.let(result::add) }
    }
    return result
}

internal fun isRelevantAi(title: String): Boolean {
    val t = title.lowercase(Locale.ROOT)
    val modelOrTool = listOf(
        "chatgpt", "openai", "gpt", "gemini", "deepmind", "claude", "anthropic",
        "muse", "meta ai", "deepseek", "qwen", "通义", "千问", "kimi", "智谱", "具身智能", "人形机器人", "世界模型", "机器人",
        "glm", "minimax", "豆包", "文心", "讯飞星火", "sora", "veo",
        "ai studio", "codex", "claude code", "cursor", "antigravity",
        "大模型", "语言模型", "多模态模型", "推理模型", "开源模型", "世界模型", "vla"
    )
    val practicalSignal = listOf(
        "发布", "推出", "更新", "升级", "版本", "api", "benchmark", "基准",
        "release", "introducing", "launch", "new", "model", "preview", "available",
        "workflow", "hands-on", "use case", "how to", "review", "test",
        "评测", "实测", "对比", "体验", "教程", "工作流", "实战", "案例",
        "怎么用", "使用", "效率", "coding", "agent", "智能体", "工具调用",
        "mcp", "代码", "编程", "图像", "视频", "语音", "推理", "开源", "论文", "新进展", "突破", "研究"
    )
    val vagueOnly = listOf("融资", "估值", "战略布局", "行业展望", "市场预测", "生态大会")
    val hasModel = modelOrTool.any { t.contains(it) }
    val hasPracticalSignal = practicalSignal.any { t.contains(it) }
    return hasModel && hasPracticalSignal &&
        !(vagueOnly.any { t.contains(it) } && !listOf("发布", "更新", "版本", "实测", "评测", "benchmark", "api").any { t.contains(it) })
}

internal fun inferAiStoryKind(title: String, fallback: String): String {
    val t = title.lowercase(Locale.ROOT)
    return when {
        listOf("benchmark", "基准", "评测", "实测", "对比").any { t.contains(it) } -> "实测评测"
        listOf("教程", "工作流", "实战", "案例", "怎么用", "使用", "coding", "编程").any { t.contains(it) } -> "使用实践"
        listOf("api", "发布", "推出", "更新", "升级", "版本").any { t.contains(it) } -> "模型发布"
        else -> fallback
    }
}

internal fun isRelevantChinaTech(title: String): Boolean =
    isRelevantDriving(title) || isRelevantAi(title)

internal fun inferStoryKind(title: String, fallback: String): String {
    val t = title.lowercase(Locale.ROOT)
    return when {
        listOf("裁员", "组织调整", "重组", "团队解散", "人员调整", "离职").any { t.contains(it) } -> "组织变化"
        listOf("ota", "版本", "推送", "升级", "新功能", "release notes").any { t.contains(it) } -> "版本更新"
        listOf("定点", "量产", "交付", "上车", "客户合作").any { t.contains(it) } -> "定点量产"
        else -> fallback
    }
}

internal fun storyPriority(story: Story): Int = when {
    story.kind == "组织变化" -> 5
    story.kind == "版本更新" -> 4
    story.kind == "定点量产" -> 3
    story.kind == "技术进展" -> 2
    story.category == "智能驾驶" -> 1
    else -> 0
}

internal fun parsePublishedAt(value: String): Long {
    if (value.isBlank()) return 0L
    runCatching { return Instant.parse(value).toEpochMilli() }
    runCatching { return java.time.OffsetDateTime.parse(value).toInstant().toEpochMilli() }
    val patterns = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z", "EEE, d MMM yyyy HH:mm:ss z",
        "EEE, d MMM yyyy HH:mm:ss Z", "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ss"
    )
    for (pattern in patterns) {
        try { return SimpleDateFormat(pattern, Locale.US).parse(value)?.time ?: continue }
        catch (_: Exception) { }
    }
    return 0L
}

internal fun extractThumbnail(description: String, link: String): String {
    val htmlImage = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        .find(description)?.groupValues?.getOrNull(1).orEmpty()
    if (htmlImage.startsWith("https://") || htmlImage.startsWith("http://")) return htmlImage
    val videoId = Regex("""(?:youtube\.com/watch\?v=|youtu\.be/)([A-Za-z0-9_-]{11})""")
        .find(link)?.groupValues?.getOrNull(1)
    return if (videoId != null) "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" else ""
}

// ===================== New Year Easter Egg =====================

/**
 * Returns true if the current date is within the New Year period
 * (December 28 of the previous year – January 5 of the new year).
 */
internal fun isNewYearPeriod(): Boolean {
    val today = LocalDate.now(ZoneId.of("Asia/Shanghai"))
    // Show from Dec 28 (previous year) to Jan 5 (inclusive) of the new year
    if (today.year == 2027 && today.monthValue == 1 && today.dayOfMonth <= 5) return true
    if (today.year == 2026 && today.monthValue == 12 && today.dayOfMonth >= 28) return true
    return false
}

/**
 * Returns the New Year label based on the current year, e.g. "2027 新年快乐".
 */
internal fun getNewYearGreeting(): String {
    val year = LocalDate.now(ZoneId.of("Asia/Shanghai")).year
    return "$year 新年快乐"
}

/**
 * Snowflake particle data used by the canvas-based snowfall animation.
 */
private data class Snowflake(
    var x: Float,
    var y: Float,
    val radius: Float,
    val speed: Float,
    val windOffset: Float,
    val opacity: Float
)

/**
 * Renders a snowfall overlay on top of the main content.
 * Only called when isNewYearPeriod() returns true.
 */
@Composable
fun SnowfallOverlay(
    modifier: Modifier = Modifier,
    isDark: Boolean
) {
    val colors = if (isDark) {
        SnowColorPalette.dark()
    } else {
        SnowColorPalette.light()
    }

    Canvas(modifier.fillMaxSize()) {
        // Number of snowflakes scales with canvas width
        val count = (size.width / 12f).toInt().coerceIn(30, 120)
        val time = System.currentTimeMillis()

        for (i in 0 until count) {
            // Deterministic position per snowflake index
            val seed = (i * 7919 + 104729)
            val baseX = (seed % 1000) / 1000f * size.width
            val baseY = (seed / 1000 % 1000) / 1000f * size.height
            val radius = (seed % 50 + 10) / 100f * 4f + 1.5f
            val speed = 0.3f + (seed % 30) / 100f
            val windOffset = (seed % 100) / 100f * 2f - 1f

            // Animate y position over time with wrapping
            val t = time / 1000f * speed
            val wrappedY = ((baseY + t * size.height * 0.15f) % (size.height + radius * 2f)) - radius
            val wrappedX = baseX + sin(t * 2f + windOffset * 3.14f) * 15f * windOffset

            // Opacity varies with size
            val alpha = (radius / 5.5f).coerceIn(0.4f, 1.0f) * colors.baseAlpha

            drawCircle(
                color = colors.snowflake.copy(alpha = alpha),
                center = Offset(wrappedX, wrappedY),
                radius = radius
            )
        }
    }
}


/**
 * Simple sine helper for snowflake oscillation.
 */
private fun sin(x: Float): Float = kotlin.math.sin(x.toDouble()).toFloat()

/**
 * Color palette for the snowfall overlay, adapts to light/dark theme.
 */
private class SnowColorPalette {
    companion object {
        fun light(): SnowColors {
            return SnowColors(
                snowflake = Color(0xFFFFFFFF),
                baseAlpha = 0.6f
            )
        }
        fun dark(): SnowColors {
            return SnowColors(
                snowflake = Color(0xFFD0E4FF),
                baseAlpha = 0.5f
            )
        }
    }
}

private data class SnowColors(
    val snowflake: Color,
    val baseAlpha: Float
)
