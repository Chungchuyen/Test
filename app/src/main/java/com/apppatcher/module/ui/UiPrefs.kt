package com.apppatcher.module.ui

import android.content.Context

enum class UiStyle(val title: String) {
    COUI("COUI"), MATERIAL("Material 3");
    val isCouiLike: Boolean get() = this == COUI
    companion object {
        val default = COUI
        fun fromPreference(value: String?): UiStyle =
            entries.firstOrNull { it.name == value } ?: default
    }
}

/** Cài đặt giao diện dùng chung, cùng khóa/giá trị với UiPrefs của Coogle
 *  (theme auto|light|dark|amoled, style, accent hex 6 ký tự) để sau này
 *  gộp vào OnePlus Ace3V chỉ việc nối nguồn đọc. */
object UiPrefs {
    private const val FILE = "ap_ui_shared"
    data class Snapshot(val style: UiStyle, val theme: String, val accent: String)
    fun read(ctx: Context): Snapshot {
        val p = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return Snapshot(
            UiStyle.fromPreference(p.getString("style", null)),
            p.getString("theme", "auto") ?: "auto",
            p.getString("accent", "") ?: "",
        )
    }
    fun write(ctx: Context, key: String, value: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(key, value).putLong("rev_$key", System.currentTimeMillis()).apply()
    }
}
