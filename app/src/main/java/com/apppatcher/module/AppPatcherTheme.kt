package com.apppatcher.module

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Bảng màu cố định của App Patcher, dùng chung cho màn hình chính, Facebook và
 * Telegram (Compose), đồng bộ với màu zp_* của Zalo và Palette của TikTok.
 * Không dùng dynamic color để mọi màn hình luôn cùng một hệ màu.
 */
val AppPatcherLightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0A1F44),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7F0EC),
    onSecondaryContainer = Color(0xFF07332F),
    tertiary = Color(0xFFB45309),
    background = Color(0xFFF4F6FB),
    onBackground = Color(0xFF14213D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14213D),
    surfaceVariant = Color(0xFFE8EDF5),
    onSurfaceVariant = Color(0xFF5B6B82),
    surfaceContainer = Color(0xFFEDF1F8),
    surfaceContainerHigh = Color(0xFFE4EAF4),
    surfaceContainerHighest = Color(0xFFDBE3F0),
    outline = Color(0xFF8FA1B8),
    outlineVariant = Color(0xFFC4CFDE),
    error = Color(0xFFB3261E),
)

val AppPatcherDarkColors = darkColorScheme(
    primary = Color(0xFF8FB4FF),
    onPrimary = Color(0xFF0A1F44),
    primaryContainer = Color(0xFF1D3A6E),
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF07332F),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFD7F0EC),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE6EDF7),
    surface = Color(0xFF121C2E),
    onSurface = Color(0xFFE6EDF7),
    surfaceVariant = Color(0xFF1C2A42),
    onSurfaceVariant = Color(0xFFA8B8CC),
    surfaceContainer = Color(0xFF16233A),
    surfaceContainerHigh = Color(0xFF1C2C47),
    surfaceContainerHighest = Color(0xFF233657),
    outline = Color(0xFF5B718F),
    outlineVariant = Color(0xFF3A4C68),
    error = Color(0xFFFFB4AB),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppPatcherTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialExpressiveTheme(
        colorScheme = if (dark) AppPatcherDarkColors else AppPatcherLightColors,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
