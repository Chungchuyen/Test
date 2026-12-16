package com.oneplus.controlcenter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplus.controlcenter.data.DeviceRepository
import com.oneplus.controlcenter.data.DeviceSnapshot
import kotlinx.coroutines.launch

private val Black = Color(0xFF000000)
private val Panel = Color(0xFF111114)
private val Panel2 = Color(0xFF1B1B20)
private val Accent = Color(0xFFB8A7FF)
private val Muted = Color(0xFF92929B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        setContent { AppRoot() }
    }
}

private enum class Tab { HOME, CONTROL, APPEARANCE, SETTINGS }

@Composable
private fun AppRoot() {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var english by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf<DeviceSnapshot?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val t: (String, String) -> String = { vi, en -> if (english) en else vi }

    MaterialTheme(colorScheme = darkColorScheme(background = Black, surface = Panel, primary = Accent, secondary = Accent)) {
        Scaffold(containerColor = Black, bottomBar = {
            NavigationBar(containerColor = Black, contentColor = Color.White) {
                val items = listOf(
                    Triple(Tab.HOME, Icons.Rounded.Home, t("Trang chủ", "Home")),
                    Triple(Tab.CONTROL, Icons.Rounded.Tune, t("Điều khiển", "Control")),
                    Triple(Tab.APPEARANCE, Icons.Rounded.Palette, t("Giao diện", "Appearance")),
                    Triple(Tab.SETTINGS, Icons.Rounded.Settings, t("Cài đặt", "Settings"))
                )
                items.forEach { (key, icon, label) ->
                    NavigationBarItem(selected = tab == key, onClick = { tab = key }, icon = { Icon(icon, null) }, label = { Text(label, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Panel2, unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            AnimatedContent(tab, modifier = Modifier.padding(padding), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { current ->
                when (current) {
                    Tab.HOME -> HomeScreen(t, snapshot, loading, error, onInspect = {
                        loading = true; error = ""
                        scope.launch { try { snapshot = DeviceRepository.inspect() } catch (e: Throwable) { error = e.message ?: "Lỗi đọc thiết bị" }; loading = false }
                    })
                    Tab.CONTROL -> ControlScreen(t, snapshot, loading, onInspect = {
                        loading = true; scope.launch { snapshot = DeviceRepository.inspect(); loading = false }
                    })
                    Tab.APPEARANCE -> AppearanceScreen(t, snapshot)
                    Tab.SETTINGS -> SettingsScreen(t, english, { english = it })
                }
            }
        }
    }
}

@Composable
private fun Page(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().background(Black), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(5.dp)) { Text(title, color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted, fontSize = 13.sp) } }
        item { Column(verticalArrangement = Arrangement.spacedBy(14.dp), content = content) }
    }
}

@Composable
private fun PanelCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(24.dp)).padding(17.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
private fun HomeScreen(t: (String, String) -> String, data: DeviceSnapshot?, loading: Boolean, error: String, onInspect: () -> Unit) {
    Page(t("OnePlus Control Center", "OnePlus Control Center"), "PJF110 Edition · v0.1.0") {
        PanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ACE 3V", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(data?.let { "${it.device} · Android ${it.android}" } ?: "PJF110 · ColorOS 17", color = Muted, fontSize = 12.sp)
                }
                Box(Modifier.size(48.dp).background(Panel2, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PhoneAndroid, null, tint = Accent, modifier = Modifier.size(25.dp)) }
            }
            HorizontalDivider(color = Panel2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatusPill(t("KernelSU", "KernelSU"), if (data?.root == true) t("Đã cấp root", "Root granted") else t("Chưa kiểm tra", "Not checked"), data?.root == true)
                StatusPill("SystemUI", data?.systemUi?.lineSequence()?.firstOrNull() ?: "—", data != null)
            }
            Button(onClick = onInspect, enabled = !loading, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Black), shape = RoundedCornerShape(16.dp)) {
                if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Black, strokeWidth = 2.dp) else Icon(Icons.Rounded.Security, null)
                Spacer(Modifier.width(8.dp)); Text(t("Kiểm tra thiết bị & Root", "Inspect device & Root"), fontWeight = FontWeight.SemiBold)
            }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80), fontSize = 12.sp)
        }
        Text(t("Trung tâm hệ thống", "System center"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        GridFeature(t("Hiệu năng", "Performance"), "CPU · GPU · RAM", Icons.Rounded.Speed)
        GridFeature(t("Pin & sạc", "Battery"), "Health · Charging", Icons.Rounded.BatteryChargingFull)
        GridFeature(t("Giao diện", "Appearance"), "SystemUI · Status bar", Icons.Rounded.Palette)
        GridFeature("Root", "KernelSU · Shell", Icons.Rounded.Terminal)
        Text(t("Các thẻ hiệu năng nâng cao sẽ được bật ở phiên bản sau; bản này tập trung vào nhận diện máy, Root và kiểm tra SystemUI an toàn.", "Advanced performance panels are planned for later releases; this build focuses on device detection, Root and safe SystemUI inspection."), color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun StatusPill(title: String, value: String, good: Boolean) {
    Column(Modifier.widthIn(max = 150.dp).background(Panel2, RoundedCornerShape(14.dp)).padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = Muted, fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(7.dp).background(if (good) Color(0xFF63D6A0) else Color(0xFFFFC56B), CircleShape)); Spacer(Modifier.width(6.dp)); Text(value, color = Color.White, fontSize = 11.sp, maxLines = 2) }
    }
}

@Composable
private fun GridFeature(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(Panel2, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Accent) }
        Spacer(Modifier.width(13.dp)); Column { Text(title, color = Color.White, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 11.sp) }
        Spacer(Modifier.weight(1f)); Icon(Icons.Rounded.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun ControlScreen(t: (String, String) -> String, data: DeviceSnapshot?, loading: Boolean, onInspect: () -> Unit) {
    Page(t("Điều khiển hệ thống", "System control"), t("Chẩn đoán root và thông tin nền tảng", "Root and platform diagnostics")) {
        PanelCard {
            Text(t("Trạng thái KernelSU", "KernelSU status"), color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(data?.rootOutput?.ifBlank { "Chưa chạy kiểm tra" } ?: t("Nhấn kiểm tra để yêu cầu quyền su và xác nhận UID 0.", "Run inspection to request su and verify UID 0."), color = Muted, fontSize = 12.sp)
            Button(onClick = onInspect, enabled = !loading, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Black)) { Text(t("Kiểm tra Root", "Check Root")) }
        }
        PanelCard {
            Text(t("Thông tin thiết bị", "Device information"), color = Color.White, fontWeight = FontWeight.SemiBold)
            InfoLine("Model", data?.model ?: "PJF110")
            InfoLine("Device", data?.device ?: "OP5CFBL1")
            InfoLine("Android / SDK", data?.let { "${it.android} / ${it.sdk}" } ?: "17 / 37 (theo log đã cung cấp)")
            InfoLine("ROM", data?.rom ?: "PJF110_11.H.08_3080 (theo log)")
            InfoLine("Kernel", data?.kernel ?: "6.1.157 (theo log)")
            InfoLine("SystemUI", data?.systemUi ?: "17.99.02.1020 (theo log)")
            InfoLine("APK path", data?.systemUiPath ?: "/system_ext/priv-app/SystemUI/SystemUI.apk")
        }
        PanelCard {
            Text(t("Overlay SystemUI", "SystemUI overlays"), color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(data?.overlays ?: "Đã ghi nhận trong log: com.android.systemui.overlay.common, com.android.systemui.oplus.res.overlay, com.android.SystemUIResOverlay. Nhấn kiểm tra để đọc trạng thái hiện tại.", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) { Text(label, color = Muted, fontSize = 12.sp); Spacer(Modifier.width(12.dp)); Text(value, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End) }
}

@Composable
private fun AppearanceScreen(t: (String, String) -> String, data: DeviceSnapshot?) {
    Page(t("Status Bar Studio", "Status Bar Studio"), t("Bộ kiểm tra tương thích ColorOS 17", "ColorOS 17 compatibility inspector")) {
        PanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Visibility, null, tint = Accent); Spacer(Modifier.width(9.dp)); Text(t("Chế độ kiểm tra an toàn", "Safe inspection mode"), color = Color.White, fontWeight = FontWeight.SemiBold) }
            Text(t("Đã nhận diện SystemUI phiên bản 17.99.02.1020 theo dữ liệu bạn cung cấp. Chưa bật thao tác Apply vì cần xác minh resource ID, Settings key và khả năng overlay thực tế.", "SystemUI 17.99.02.1020 is recorded from your diagnostics. Apply remains disabled until resource IDs, Settings keys and overlay support are verified."), color = Muted, fontSize = 12.sp)
            InfoLine("SystemUI APK", data?.systemUiPath ?: "/system_ext/priv-app/SystemUI/SystemUI.apk")
            InfoLine("SystemUI version", data?.systemUi ?: "17.99.02.1020")
        }
        listOf(
            Triple(t("Đồng hồ", "Clock"), t("Định dạng · vị trí · giây", "Format · position · seconds"), Icons.Rounded.Schedule),
            Triple(t("Pin", "Battery"), t("Phần trăm · biểu tượng", "Percentage · icon"), Icons.Rounded.BatteryFull),
            Triple(t("Mạng", "Network"), "Wi-Fi · SIM · dữ liệu di động", Icons.Rounded.Wifi),
            Triple(t("Biểu tượng thông báo", "Notification icons"), t("Ẩn / hiện nếu ROM hỗ trợ", "Hide / show if supported"), Icons.Rounded.Notifications),
            Triple(t("Khoảng cách", "Spacing"), t("Bố cục thanh trạng thái", "Status bar layout"), Icons.Rounded.SpaceBar)
        ).forEach { (title, desc, icon) ->
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Accent); Spacer(Modifier.width(12.dp)); Column { Text(title, color = Color.White, fontWeight = FontWeight.Medium); Text(desc, color = Muted, fontSize = 11.sp) }; Spacer(Modifier.weight(1f)); Text(t("Chưa xác minh", "Unverified"), color = Color(0xFFFFC56B), fontSize = 10.sp) }
        }
        Text(t("Không ghi trực tiếp vào SystemUI hoặc tắt Thermal Protection / SELinux. Backup và Restore sẽ được triển khai trước khi bật Apply.", "No direct SystemUI writes or disabling Thermal Protection / SELinux. Backup and Restore must be implemented before enabling Apply."), color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun SettingsScreen(t: (String, String) -> String, english: Boolean, onLanguage: (Boolean) -> Unit) {
    Page(t("Cài đặt", "Settings"), t("Tùy chỉnh trải nghiệm ứng dụng", "App preferences")) {
        PanelCard {
            Text(t("Ngôn ngữ", "Language"), color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Tiếng Việt", color = Color.White); Spacer(Modifier.weight(1f)); Switch(checked = english, onCheckedChange = onLanguage); Spacer(Modifier.width(8.dp)); Text("English", color = Color.White) }
        }
        PanelCard {
            Text(t("An toàn Root", "Root safety"), color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(t("Chỉ chạy lệnh chẩn đoán đọc dữ liệu trong bản 0.1. Mọi thao tác thay đổi hệ thống cần có backup, xác nhận rõ ràng và đường khôi phục.", "Version 0.1 runs read-only diagnostics. Any system modification requires backup, explicit confirmation and a recovery path."), color = Muted, fontSize = 12.sp)
        }
        Text("OnePlus Control Center · 0.1.0", color = Muted, fontSize = 11.sp)
    }
}
