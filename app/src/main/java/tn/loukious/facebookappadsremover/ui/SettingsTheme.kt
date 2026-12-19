package tn.loukious.facebookappadsremover.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.apppatcher.module.AppPatcherDarkColors
import com.apppatcher.module.AppPatcherLightColors
import com.apppatcher.module.ui.UiPrefs
import androidx.compose.ui.platform.LocalContext

/** Spacing and shape tokens shared by every settings screen. */
object Tokens {
    val ScreenMargin = 16.dp
    val RowGap = 2.dp
    val RowPadding = 16.dp
    val RowMinHeight = 72.dp
    val OuterCorner = 16.dp
    val InnerCorner = 4.dp
    val HeaderCardCorner = 16.dp
}

/** Status card palette: green = working, amber = connecting. */
data class StatusColors(val container: Color, val badge: Color, val onContainer: Color)

fun okColors(dark: Boolean) = if (dark) {
    StatusColors(Color(0xFF173D22), Color(0xFF3FB950), Color(0xFFC8F0D0))
} else {
    StatusColors(Color(0xFFD7F5DD), Color(0xFF1A7F37), Color(0xFF0B3D1A))
}

fun waitColors(dark: Boolean) = if (dark) {
    StatusColors(Color(0xFF3D3214), Color(0xFFD29922), Color(0xFFFBE7B0))
} else {
    StatusColors(Color(0xFFFFF0C2), Color(0xFF9A6700), Color(0xFF4A3300))
}

/**
 * Theme của mục Facebook trong AppPatcher: dùng chung bảng màu đơn sắc của
 * màn hình cài đặt TikTok Patch gốc (không dynamic color theo hình nền,
 * không font riêng) để đồng bộ với màn hình chính và mục Zalo, đồng thời
 * font hệ thống hiển thị đúng dấu tiếng Việt.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsTheme(content: @Composable () -> Unit) {
    val snap = UiPrefs.read(LocalContext.current)
    val systemDark = isSystemInDarkTheme()
    val dark = when (snap.theme) {
        "light" -> false
        "dark", "amoled" -> true
        else -> systemDark
    }
    val accent = snap.accent.takeIf { it.length == 6 }
        ?.toLongOrNull(16)?.let { Color(0xFF000000 or it) } ?: Color(0xFF1A8CFF)
    val base = if (dark) AppPatcherDarkColors else AppPatcherLightColors
    MaterialExpressiveTheme(
        colorScheme = base.copy(
            primary = accent,
            background = if (snap.theme == "amoled") Color.Black else base.background,
            surface = if (snap.theme == "amoled") Color.Black else base.surface,
        ),
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
