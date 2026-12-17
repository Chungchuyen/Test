package com.apppatcher.module

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.libxposed.service.XposedService

/**
 * Màn hình chính App Patcher: một nơi duy nhất để mở cài đặt vá của
 * Facebook, TikTok, Zalo và Telegram. Mỗi app giữ màn hình cài đặt riêng
 * nhưng dùng chung hệ màu/thẻ của App Patcher.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AppPatcherTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    HomeScreen()
                }
            }
        }
    }
}

private data class TargetApp(
    val name: String,
    val letter: String,
    val color: Color,
    val description: String,
    val packages: List<String>,
    val settingsClass: String,
    val note: String? = null,
)

private val TARGETS = listOf(
    TargetApp(
        name = "Facebook",
        letter = "F",
        color = Color(0xFF2563EB),
        description = "Chặn quảng cáo, lọc bảng tin, tải video và story, AMOLED, mở link ngoài…",
        packages = listOf("com.facebook.katana"),
        settingsClass = "tn.loukious.facebookappadsremover.ui.MainActivity",
    ),
    TargetApp(
        name = "TikTok",
        letter = "T",
        color = Color(0xFF111827),
        description = "Chặn quảng cáo, tải không watermark, tự cuộn, ẩn LIVE, lọc video, chế độ ẩn danh…",
        packages = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
        settingsClass = "com.golda.patchertiktok.OpenInTikTok",
        note = "Cài đặt mở ngay trong TikTok",
    ),
    TargetApp(
        name = "Zalo",
        letter = "Z",
        color = Color(0xFF0F766E),
        description = "Ẩn quảng cáo và mục thừa, lọc thông báo, quyền riêng tư, ghi âm cuộc gọi…",
        packages = listOf("com.zing.zalo"),
        settingsClass = "com.ez.zalopatch.StatusActivity",
    ),
    TargetApp(
        name = "Telegram",
        letter = "Tg",
        color = Color(0xFF0284C7),
        description = "Giữ tin đã xoá, lịch sử chỉnh sửa, ẩn quảng cáo, chế độ ẩn danh…",
        packages = listOf(
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.telegram.messenger.beta",
        ),
        settingsClass = "io.github.bardelyne.telegramtweaks.MainActivity",
    ),
)

@Composable
private fun HomeScreen() {
    val context = LocalContext.current
    var framework by remember { mutableStateOf<String?>(null) }
    var bound by remember { mutableStateOf(XposedServiceHub.isBound()) }

    DisposableEffect(Unit) {
        val listener = object : XposedServiceHub.Listener {
            override fun onServiceBind(service: XposedService) {
                framework = runCatching {
                    "${service.frameworkName} ${service.frameworkVersion} (API ${service.apiVersion})"
                }.getOrNull()
                bound = true
            }

            override fun onServiceDied(service: XposedService) {
                bound = false
                framework = null
            }
        }
        XposedServiceHub.addListener(listener)
        onDispose { XposedServiceHub.removeListener(listener) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
    ) {
        Text(
            text = "App Patcher",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Vá Facebook, TikTok, Zalo và Telegram trong một module LSPosed duy nhất.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (bound) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = if (bound) "Đã kết nối LSPosed" else "Chưa kết nối LSPosed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (bound) {
                        framework ?: "Module đang hoạt động."
                    } else {
                        "Bật App Patcher trong LSPosed, tick các app muốn vá rồi khởi động lại máy."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "Ứng dụng được vá",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))

        TARGETS.forEach { target ->
            val installed = remember(target.name) {
                target.packages.any { pkg ->
                    runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess
                }
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable {
                        if (!installed) {
                            Toast.makeText(
                                context,
                                "${target.name} chưa được cài trên máy",
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent().setClassName(context, target.settingsClass),
                                )
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "Không mở được cài đặt ${target.name}",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(target.color),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = target.letter,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = target.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = target.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                !installed -> "Chưa cài trên máy"
                                target.note != null -> target.note
                                else -> "Đã cài · bấm để mở cài đặt"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (installed) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                    }
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = "Giới thiệu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Phiên bản ${BuildConfig.VERSION_NAME}\n" +
                        "Gộp từ FacebookAppAdsRemover (Loukious), TiktokPatchXposed (hik0w), " +
                        "Zalo Patch (amarinne) và Telegram Tweaks (bardelyne).\n" +
                        "Sau khi cài, gỡ hoặc tắt các module riêng cũ để tránh hai bản cùng vá một app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
