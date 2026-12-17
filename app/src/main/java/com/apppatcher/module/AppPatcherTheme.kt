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
 * Hệ màu Apple design của App Patcher, dùng chung cho màn hình chính và
 * Facebook (Compose), đồng bộ với màu zp_* của Zalo, Palette của TikTok và
 * bảng màu Telegram. Một màu nhấn duy nhất: Action Blue #0066CC (sáng) /
 * Sky Link Blue #2997FF (tối). Không dynamic color, không gradient, không bóng.
 */
val AppPatcherLightColors = lightColorScheme(
    primary = Color(0xFF0066CC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8F2FC),
    onPrimaryContainer = Color(0xFF1D1D1F),
    secondary = Color(0xFF0066CC),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8F2FC),
    onSecondaryContainer = Color(0xFF1D1D1F),
    tertiary = Color(0xFF0066CC),
    background = Color(0xFFF5F5F7),
    onBackground = Color(0xFF1D1D1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1D1F),
    surfaceVariant = Color(0xFFF5F5F7),
    onSurfaceVariant = Color(0xFF6E6E73),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF5F5F7),
    surfaceContainerHighest = Color(0xFFE8E8ED),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE0E0E0),
    error = Color(0xFFD70015),
)

val AppPatcherDarkColors = darkColorScheme(
    primary = Color(0xFF2997FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0A2A4A),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = Color(0xFF2997FF),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF0A2A4A),
    onSecondaryContainer = Color(0xFFD6E9FF),
    tertiary = Color(0xFF2997FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    surfaceContainerHighest = Color(0xFF3A3A3C),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
    error = Color(0xFFFF453A),
)

/** Kiểu chữ Apple: tiêu đề 600, tracking hơi âm, body 17/15. */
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
