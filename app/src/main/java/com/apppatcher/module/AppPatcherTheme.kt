package com.apppatcher.module

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Hệ màu đơn sắc của màn hình cài đặt TikTok Patch gốc (Palette.settings),
 * dùng cho màn hình Facebook (Compose) để đồng bộ với màn hình chính
 * AppPatcher và màu zp_* của Zalo: nền #F2F2F4/#0A0A0B, thẻ trắng/#141518,
 * "bật" là chính màu chữ (#0D0D0F sáng / #EDEEF0 tối). Không dynamic color,
 * không gradient, không bóng.
 */
val AppPatcherLightColors = lightColorScheme(
    primary = Color(0xFF0D0D0F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEBEBED),
    onPrimaryContainer = Color(0xFF0D0D0F),
    secondary = Color(0xFF0D0D0F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBEBED),
    onSecondaryContainer = Color(0xFF0D0D0F),
    tertiary = Color(0xFF0D0D0F),
    background = Color(0xFFF2F2F4),
    onBackground = Color(0xFF0D0D0F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0D0D0F),
    surfaceVariant = Color(0xFFF2F2F4),
    onSurfaceVariant = Color(0xFF6B6F78),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF2F2F4),
    surfaceContainerHighest = Color(0xFFEBEBED),
    outline = Color(0xFF9DA1A9),
    outlineVariant = Color(0xFFDCDDE1),
    error = Color(0xFFD70015),
)

val AppPatcherDarkColors = darkColorScheme(
    primary = Color(0xFFEDEEF0),
    onPrimary = Color(0xFF0A0A0B),
    primaryContainer = Color(0xFF26282D),
    onPrimaryContainer = Color(0xFFEDEEF0),
    secondary = Color(0xFFEDEEF0),
    onSecondary = Color(0xFF0A0A0B),
    secondaryContainer = Color(0xFF26282D),
    onSecondaryContainer = Color(0xFFEDEEF0),
    tertiary = Color(0xFFEDEEF0),
    background = Color(0xFF0A0A0B),
    onBackground = Color(0xFFEDEEF0),
    surface = Color(0xFF141518),
    onSurface = Color(0xFFEDEEF0),
    surfaceVariant = Color(0xFF1E1F23),
    onSurfaceVariant = Color(0xFF8A8F98),
    surfaceContainer = Color(0xFF141518),
    surfaceContainerHigh = Color(0xFF1E1F23),
    surfaceContainerHighest = Color(0xFF26282D),
    outline = Color(0xFF5E636D),
    outlineVariant = Color(0xFF26282D),
    error = Color(0xFFFF453A),
)

/** Kiểu chữ màn hình cài đặt: tiêu đề semibold, tracking hơi âm như tiêu đề lớn gốc. */
val AppPatcherTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 34.sp, lineHeight = 41.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp,
    ),
    headlineLarge = TextStyle(
        fontSize = 28.sp, lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp, lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 21.sp, lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp, lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp,
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp,
    ),
    bodyLarge = TextStyle(
        fontSize = 17.sp, lineHeight = 25.sp, letterSpacing = (-0.4).sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp, lineHeight = 21.sp, letterSpacing = (-0.2).sp,
    ),
    bodySmall = TextStyle(
        fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = (-0.1).sp,
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
    ),
    labelSmall = TextStyle(
        fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
    ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppPatcherTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialExpressiveTheme(
        colorScheme = if (dark) AppPatcherDarkColors else AppPatcherLightColors,
        typography = AppPatcherTypography,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
