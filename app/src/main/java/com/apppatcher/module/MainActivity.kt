package com.apppatcher.module

import android.content.Intent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
 * Màn hình chính App Patcher theo Apple design: nền parchment, danh sách
 * nhóm kiểu iOS Settings (thẻ trắng bo 18, hairline ngăn hàng), một màu
 * nhấn Action Blue. Hiện rõ từng app đã tick phạm vi LSPosed chưa và hook
 * có đang chạy trong app đó không.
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
        color = Color(0xFF1877F2),
        description = "Chặn quảng cáo, lọc bảng tin, tải video và story, AMOLED, mở link ngoài…",
        packages = listOf("com.facebook.katana"),
        settingsClass = "tn.loukious.facebookappadsremover.ui.MainActivity",
    ),
    TargetApp(
        name = "TikTok",
        letter = "T",
        color = Color(0xFF1D1D1F),
        description = "Chặn quảng cáo, tải không watermark, tự cuộn, ẩn LIVE, lọc video, chế độ ẩn danh…",
        packages = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
        settingsClass = "com.golda.patchertiktok.OpenInTikTok",
        note = "Cài đặt mở ngay trong TikTok",
    ),
    TargetApp(
        name = "Zalo",
        letter = "Z",
        color = Color(0xFF0068FF),
        description = "Ẩn quảng cáo và mục thừa, lọc thông báo, quyền riêng tư, ghi âm cuộc gọi…",
        packages = listOf("com.zing.zalo"),
        settingsClass = "com.ez.zalopatch.StatusActivity",
    ),
    TargetApp(
        name = "Telegram",
        letter = "Tg",
        color = Color(0xFF229ED9),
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
    var service by remember { mutableStateOf<XposedService?>(null) }
    var framework by remember { mutableStateOf<String?>(null) }
    var scope by remember { mutableStateOf<Set<String>>(emptySet()) }
    var running by remember { mutableStateOf<Set<String>>(emptySet()) }
    var scopeTick by remember { mutableStateOf(0) }

    fun refresh(svc: XposedService?) {
        scope = runCatching { svc?.scope?.toSet() }.getOrNull() ?: emptySet()
        running = runCatching {
            svc?.runningTargets?.map { it.processName }?.toSet()
        }.getOrNull() ?: emptySet()
    }

    DisposableEffect(Unit) {
        val listener = object : XposedServiceHub.Listener {
            override fun onServiceBind(svc: XposedService) {
                service = svc
                framework = runCatching {
                    "${svc.frameworkName} ${svc.frameworkVersion} (API ${svc.apiVersion})"
                }.getOrNull()
                refresh(svc)
            }

            override fun onServiceDied(svc: XposedService) {
                service = null
                framework = null
                scope = emptySet()
                running = emptySet()
            }
        }
        XposedServiceHub.addListener(listener)
        onDispose { XposedServiceHub.removeListener(listener) }
    }

    val installed = remember(scopeTick) {
        TARGETS.associate { target ->
            target.name to target.packages.filter { pkg ->
                runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess
            }
        }
    }
    val missingScope = TARGETS.flatMap { installed[it.name].orEmpty() }
        .filter { it !in scope }
    val bound = service != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = "App Patcher",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Vá Facebook, TikTok, Zalo và Telegram trong một module LSPosed duy nhất.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        SectionHeader("Trạng thái")
        GroupCard {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (bound) Color(0xFF34C759)
                            else MaterialTheme.colorScheme.error,
                        ),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (bound) "Đã kết nối LSPosed" else "Chưa kết nối LSPosed",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (bound) {
                            framework ?: "Module đang hoạt động."
                        } else {
                            "Bật App Patcher trong LSPosed rồi mở lại app này."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (bound && missingScope.isNotEmpty()) {
                RowDivider()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = "Chưa tick phạm vi cho: " +
                            TARGETS.filter { target ->
                                installed[target.name].orEmpty().any { it in missingScope }
                            }.joinToString(", ") { it.name } +
                            ". Chưa tick thì app đó không được vá.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val svc = service
                            if (svc == null) return@Button
                            runCatching {
                                svc.requestScope(
                                    missingScope,
                                    object : XposedService.OnScopeEventListener {
                                        override fun onScopeRequestApproved(
                                            approved: List<String>,
                                        ) {
                                            refresh(svc)
                                            scopeTick++
                                            Toast.makeText(
                                                context,
                                                "Đã bật phạm vi. Hãy khởi động lại các app được vá.",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }

                                        override fun onScopeRequestFailed(message: String) {
                                            Toast.makeText(
                                                context,
                                                "Không bật được phạm vi: $message",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    },
                                )
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "Hãy tick phạm vi thủ công trong LSPosed.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text("Bật phạm vi LSPosed")
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        SectionHeader("Ứng dụng được vá")
        GroupCard {
            TARGETS.forEachIndexed { index, target ->
                if (index > 0) RowDivider(inset = 68.dp)
                val targetInstalled = installed[target.name].orEmpty()
                val isInstalled = targetInstalled.isNotEmpty()
                val inScope = targetInstalled.any { it in scope }
                val isRunning = targetInstalled.any { pkg ->
                    running.any { it == pkg || it.startsWith("$pkg:") }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!isInstalled) {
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
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(target.color),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = target.letter,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = target.name,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = target.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = when {
                                !isInstalled -> "Chưa cài trên máy"
                                bound && !inScope -> "Chưa tick phạm vi LSPosed"
                                isRunning -> "Hook đang chạy" +
                                    (target.note?.let { " · $it" } ?: "")
                                inScope -> "Đã tick phạm vi · khởi động lại app để áp dụng"
                                else -> target.note ?: "Bấm để mở cài đặt"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                !isInstalled -> MaterialTheme.colorScheme.onSurfaceVariant
                                bound && !inScope -> MaterialTheme.colorScheme.error
                                isRunning -> Color(0xFF248A3D)
                                else -> MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "›",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        SectionHeader("Giới thiệu")
        GroupCard {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = "Phiên bản ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Gộp từ FacebookAppAdsRemover (Loukious), TiktokPatchXposed (hik0w), " +
                        "Zalo Patch (amarinne) và Telegram Tweaks (bardelyne). " +
                        "Sau khi cài, gỡ hoặc tắt các module riêng cũ để tránh hai bản cùng vá một app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun GroupCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column { content() }
    }
}

@Composable
private fun RowDivider(inset: androidx.compose.ui.unit.Dp = 16.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = inset),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}
