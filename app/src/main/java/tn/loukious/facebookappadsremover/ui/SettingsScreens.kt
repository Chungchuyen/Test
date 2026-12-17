package tn.loukious.facebookappadsremover.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import tn.loukious.facebookappadsremover.core.Settings
import com.apppatcher.module.BuildConfig
import com.apppatcher.module.R

/** Everything the screens read; owned by MainActivity. */
interface SettingsModel {
    val moduleState: ModuleState
    val frameworkDetail: String?
    val bound: Boolean
    val changed: Boolean
    val keywords: String
    val contributors: List<Pair<Contributor, ImageBitmap?>>
    fun isOn(spec: ToggleSpec): Boolean
    fun setOn(spec: ToggleSpec, on: Boolean)
    fun updateKeywords(value: String)
    fun restartFacebook()
    fun sessionExport()
    fun sessionImportLatest()
    fun sessionImportFile()
    fun openUrl(url: String)
    val reportLoading: Boolean
    fun saveReport()
    fun shareReport()
}

private sealed interface Screen {
    data object Home : Screen
    data class Section(val title: String) : Screen
    data object Diagnostics : Screen
    data object About : Screen

    val route: String
        get() = when (this) {
            Home -> "home"
            is Section -> "section:$title"
            Diagnostics -> "diagnostics"
            About -> "about"
        }

    companion object {
        fun fromRoute(route: String): Screen = when {
            route == "diagnostics" -> Diagnostics
            route == "about" -> About
            route.startsWith("section:") ->
                route.removePrefix("section:").let { t ->
                    if (TOGGLE_SECTIONS.any { it.title == t }) Section(t) else Home
                }
            else -> Home
        }
    }
}

private const val REPO = "https://github.com/Loukious/FacebookAppAdsRemover"

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsApp(model: SettingsModel) {
    // Saved as route strings so rotation or a theme switch keeps the page.
    val stack = rememberSaveable(
        saver = listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<Screen>, String>(
            save = { list -> list.map { it.route } },
            restore = { routes -> mutableStateListOf(*routes.map(Screen::fromRoute).toTypedArray()) },
        ),
    ) { mutableStateListOf<Screen>(Screen.Home) }
    // Home's scroll position survives a visit to a section page.
    val homeList = rememberLazyListState()
    BackHandler(enabled = stack.size > 1) {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    val slide = with(LocalDensity.current) { 24.dp.roundToPx() }
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    var depth by remember { mutableStateOf(1) }
    Column(Modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = stack.last(),
        modifier = Modifier.weight(1f),
        transitionSpec = {
            // Forward slides in from the right, back from the left.
            val sign = if (stack.size >= depth) 1 else -1
            depth = stack.size
            (slideInHorizontally(spatial) { sign * slide } + fadeIn(effects)) togetherWith
                (slideOutHorizontally(spatial) { -sign * slide } + fadeOut(effects))
        },
        label = "screen",
    ) { screen ->
        val back: (() -> Unit)? = if (screen == Screen.Home) null else ({
            // AnimatedContent keeps the outgoing page clickable during exit.
            if (stack.size > 1 && stack.last() == screen) stack.removeAt(stack.lastIndex)
        })
        when (screen) {
            Screen.Home -> HomeScreen(model, homeList) { stack.add(it) }
            is Screen.Section -> SectionScreen(model, screen.title, back!!)
            Screen.Diagnostics -> DiagnosticsScreen(model, back!!)
            Screen.About -> AboutScreen(model, back!!)
        }
    }
    // One bar for every page where settings are edited, so it stays put
    // while pages slide and is there the moment something changes.
    val current = stack.last()
    ApplyBar(visible = model.changed && (current == Screen.Home || current is Screen.Section), model::restartFacebook)
    }
}

/** Pinned to the bottom while there are changes Facebook has not picked up yet. */
@Composable
private fun ApplyBar(visible: Boolean, restart: () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
    ) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painterResource(R.drawable.fb_ic_restart), contentDescription = null)
                Text(
                    "Khởi động lại Facebook để áp dụng thay đổi",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Button(onClick = restart) { Text("Khởi động lại") }
            }
        }
    }
}

/** Large flexible app bar that collapses on scroll, over a lazy list. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsScaffold(
    title: String,
    onBack: (() -> Unit)?,
    listState: LazyListState = rememberLazyListState(),
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(painterResource(R.drawable.fb_ic_arrow_back), contentDescription = "Quay lại")
                        }
                    }
                },
                scrollBehavior = scroll,
                // Khai báo rõ inset thanh trạng thái cho top bar (không dựa mặc định
                // của bản alpha): tiêu đề/nút không tràn lên status bar khi edge-to-edge.
                windowInsets = TopAppBarDefaults.windowInsets,
            )
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            content = content,
        )
    }
}

private fun summaryFor(model: SettingsModel, section: ToggleSection): String {
    if (section.toggles.isEmpty()) return when (section.extra) {
        SectionExtra.SESSION -> "Sao lưu và khôi phục đăng nhập"
        else -> ""
    }
    val on = section.toggles.count { model.isOn(it) }
    return when {
        on == 0 -> "Đang tắt"
        section.toggles.size == 1 -> "Đang bật"
        else -> "Bật $on/${section.toggles.size}"
    }
}

@Composable
private fun HomeScreen(model: SettingsModel, list: LazyListState, open: (Screen) -> Unit) {
    SettingsScaffold("Facebook", onBack = null, listState = list) {
        item("status") { StatusCard(model.moduleState, model.frameworkDetail) }
        val sections = TOGGLE_SECTIONS
        item("filters") {
            SectionHeader("Lọc nội dung")
            val rows: List<@Composable (androidx.compose.ui.graphics.Shape) -> Unit> =
                sections.take(3).map<ToggleSection, @Composable (androidx.compose.ui.graphics.Shape) -> Unit> { s ->
                    { shape ->
                        NavigationRow(shape, SECTION_INFO[s.title]?.icon, s.title, summaryFor(model, s)) {
                            open(Screen.Section(s.title))
                        }
                    }
                }
            RowGroup(rows)
        }
        item("app") {
            SectionHeader("Ứng dụng")
            val rows: List<@Composable (androidx.compose.ui.graphics.Shape) -> Unit> =
                sections.drop(3).map<ToggleSection, @Composable (androidx.compose.ui.graphics.Shape) -> Unit> { s ->
                    { shape ->
                        NavigationRow(shape, SECTION_INFO[s.title]?.icon, s.title, summaryFor(model, s)) {
                            open(Screen.Section(s.title))
                        }
                    }
                } + listOf(
                    { shape ->
                        NavigationRow(shape, R.drawable.fb_ic_terminal, "Chẩn đoán", "Nhật ký tìm hook") {
                            open(Screen.Diagnostics)
                        }
                    },
                    { shape ->
                        NavigationRow(shape, R.drawable.fb_ic_info, "Giới thiệu", "Phiên bản, người đóng góp và liên kết") {
                            open(Screen.About)
                        }
                    },
                )
            RowGroup(rows)
        }
    }
}

@Composable
private fun SectionScreen(model: SettingsModel, title: String, back: () -> Unit) {
    val section = TOGGLE_SECTIONS.first { it.title == title }
    SettingsScaffold(title, back) {
        SECTION_INFO[title]?.intro?.let { intro ->
            item("intro") { Footnote(intro, Modifier.padding(bottom = 4.dp)) }
        }
        // A page with sub-headings (Menu): one block of switches per heading, in declaration order.
        for (group in section.toggles.mapNotNull { it.group }.distinct()) {
            item("group:$group") {
                SectionHeader(group)
                RowGroup(section.toggles.filter { it.group == group }.map { spec ->
                    { shape ->
                        SwitchRow(
                            shape, TOGGLE_ICONS[spec.key], spec.title, spec.subtitle,
                            checked = model.isOn(spec), enabled = model.bound,
                        ) { model.setOn(spec, it) }
                    }
                })
            }
        }
        item("rows") {
            val rows = ArrayList<@Composable (androidx.compose.ui.graphics.Shape) -> Unit>()
            for (spec in section.toggles.filter { it.group == null }) {
                rows += { shape ->
                    SwitchRow(
                        shape, TOGGLE_ICONS[spec.key], spec.title, spec.subtitle,
                        checked = model.isOn(spec), enabled = model.bound,
                    ) { model.setOn(spec, it) }
                }
                // The keyword list belongs to its switch: right under it, and only while it is on.
                if (section.extra == SectionExtra.KEYWORDS &&
                    spec.key == Settings.FEED_KEYWORDS_ENABLED && model.isOn(spec)
                ) {
                    rows += { shape ->
                        ContentRow(shape) {
                            OutlinedTextField(
                                value = model.keywords,
                                onValueChange = model::updateKeywords,
                                enabled = model.bound,
                                label = { Text("Từ khoá") },
                                placeholder = { Text("tặng quà, crypto, theo dõi mình tại") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            when (section.extra) {
                SectionExtra.KEYWORDS -> {} // drawn with its switch above
                SectionExtra.SESSION -> rows += { shape ->
                    ContentRow(shape) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Sao lưu đăng nhập", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Lưu vào Download/FacebookAppAdsRemover. Khôi phục trên máy này hoặc máy khác, " +
                                    "rồi bấm Khởi động lại.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(model::sessionExport, Modifier.weight(1f)) { Text("Xuất") }
                                FilledTonalButton(model::sessionImportLatest, Modifier.weight(1f)) { Text("Nhập bản mới nhất") }
                            }
                            FilledTonalButton(model::sessionImportFile, Modifier.fillMaxWidth()) {
                                Text("Nhập từ file…")
                            }
                        }
                    }
                }
                SectionExtra.NONE -> {}
            }
            RowGroup(rows)
        }
        if (section.toggles.isNotEmpty()) {
            item("note") { Footnote("Thay đổi có hiệu lực sau khi Facebook khởi động lại.") }
        }
    }
}

@Composable
private fun DiagnosticsScreen(model: SettingsModel, back: () -> Unit) {
    SettingsScaffold("Chẩn đoán", back) {
        item("intro") {
            Footnote(
                "Báo cáo những gì App Patcher tìm thấy trong Facebook. Đính kèm khi bạn báo lỗi. " +
                    "Facebook phải đã được mở ít nhất một lần.",
            )
        }
        item("debug") {
            RowGroup(DEBUG_TOGGLES.map<ToggleSpec, @Composable (androidx.compose.ui.graphics.Shape) -> Unit> { spec ->
                { shape ->
                    SwitchRow(
                        shape, TOGGLE_ICONS[spec.key], spec.title, spec.subtitle,
                        checked = model.isOn(spec), enabled = model.bound,
                    ) { model.setOn(spec, it) }
                }
            })
            Spacer(Modifier.height(8.dp))
        }
        item("actions") {
            val busy = model.reportLoading
            RowGroup(listOf(
                { shape ->
                    NavigationRow(
                        shape, R.drawable.fb_ic_download, "Lưu báo cáo",
                        if (busy) "Đang hỏi Facebook…" else "Lưu thành file văn bản", Trailing.None,
                    ) { model.saveReport() }
                },
                { shape ->
                    NavigationRow(
                        shape, R.drawable.fb_ic_open_in_new, "Chia sẻ báo cáo",
                        "Gửi file tới issue, email hoặc cuộc trò chuyện", Trailing.None,
                    ) { model.shareReport() }
                },
            ))
        }
    }
}

@Composable
private fun AboutScreen(model: SettingsModel, back: () -> Unit) {
    SettingsScaffold("Giới thiệu", back) {
        item("identity") {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Tokens.ScreenMargin),
                shape = RoundedCornerShape(Tokens.HeaderCardCorner),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MorphingBadge(Modifier.size(96.dp)) {
                        // The launcher icon's own blue background layer under its foreground.
                        Image(painterResource(R.drawable.fb_ic_launcher_background), null, Modifier.fillMaxSize())
                        Image(
                            painterResource(R.drawable.fb_ic_launcher_foreground), null,
                            Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Facebook · App Patcher", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Xoá quảng cáo và nội dung thừa khỏi Facebook. Thêm tải media và công cụ tài khoản. " +
                            "Dựa trên FacebookAppAdsRemover của Loukious.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.fb_ic_tag), null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Button({ model.openUrl(REPO) }, Modifier.fillMaxWidth().height(56.dp)) {
                        Icon(painterResource(R.drawable.fb_ic_star), null)
                        Spacer(Modifier.width(8.dp))
                        Text("Gắn sao trên GitHub")
                    }
                }
            }
        }
        item("links") {
            Spacer(Modifier.height(8.dp))
            RowGroup(listOf(
                { s -> NavigationRow(s, R.drawable.fb_ic_history, "Nhật ký thay đổi", "Ghi chú phát hành mọi phiên bản", Trailing.External) { model.openUrl("$REPO/releases") } },
                { s -> NavigationRow(s, R.drawable.fb_ic_terminal, "Mã nguồn", "Loukious/FacebookAppAdsRemover", Trailing.External) { model.openUrl(REPO) } },
                { s -> NavigationRow(s, R.drawable.fb_ic_bug, "Báo lỗi hoặc đề xuất tính năng", "Mở issue trên GitHub", Trailing.External) { model.openUrl("$REPO/issues") } },
            ))
        }
        item("contributors") {
            SectionHeader("Người đóng góp")
            RowGroup(model.contributors.map<Pair<Contributor, ImageBitmap?>, @Composable (androidx.compose.ui.graphics.Shape) -> Unit> { (c, avatar) ->
                { shape -> ContributorRow(shape, c, avatar) { model.openUrl(c.url) } }
            })
            Footnote(
                "Thiết kế gốc bởi hxreborn",
                Modifier.clickable { model.openUrl("https://github.com/hxreborn") },
            )
        }
    }
}
