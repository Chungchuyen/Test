package com.oneplus.controlcenter.data

import android.os.Build
import com.oneplus.controlcenter.core.RootShell

 data class DeviceSnapshot(
    val model: String,
    val device: String,
    val android: String,
    val sdk: String,
    val fingerprint: String,
    val kernel: String,
    val rom: String,
    val systemUi: String,
    val root: Boolean,
    val rootOutput: String,
    val overlays: String,
    val systemUiPath: String
)

object DeviceRepository {
    suspend fun inspect(): DeviceSnapshot {
        val script = """
            echo '###ROOT###'; id
            echo '###KERNEL###'; uname -r
            echo '###ROM###'; getprop ro.build.version.ota
            echo '###SYSTEMUI###'; dumpsys package com.android.systemui | grep -E 'versionName=|versionCode=' | head -2
            echo '###OVERLAYS###'; cmd overlay list | grep -E 'com.android.systemui|com.android.SystemUIResOverlay'
            echo '###PATH###'; pm path com.android.systemui | head -1
        """.trimIndent()
        val result = RootShell.runReadOnly(script)
        fun section(name: String): String = result.output.substringAfter("###$name###", "").substringBefore("###").trim()
        val root = section("ROOT").contains("uid=0")
        return DeviceSnapshot(
            model = Build.MODEL.ifBlank { Build.PRODUCT },
            device = Build.DEVICE,
            android = Build.VERSION.RELEASE,
            sdk = Build.VERSION.SDK_INT.toString(),
            fingerprint = Build.FINGERPRINT,
            kernel = section("KERNEL").ifBlank { "Chưa đọc được" },
            rom = section("ROM").ifBlank { "Chưa đọc được" },
            systemUi = section("SYSTEMUI").ifBlank { "Chưa đọc được" },
            root = root,
            rootOutput = section("ROOT").ifBlank { result.output },
            overlays = section("OVERLAYS").ifBlank { "Không đọc được danh sách overlay" },
            systemUiPath = section("PATH").ifBlank { "Không xác định" }
        )
    }
}
