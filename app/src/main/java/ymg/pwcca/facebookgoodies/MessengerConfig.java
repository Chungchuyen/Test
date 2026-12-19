/*
 * Phần Messenger lấy từ FacebookGoodies của YMGPwcca
 * (https://github.com/YMGPwcca/FacebookGoodies), giấy phép Apache-2.0.
 * Bản quyền thuộc tác giả gốc; xem LICENSE-FacebookGoodies.txt ở thư mục gốc
 * project. Đã sửa để chạy trên libxposed API 102 của AppPatcher (lớp đệm
 * de.robv.android.xposed) và đọc cài đặt từ remote preferences thay cho
 * ContentProvider của bản gốc.
 */
package ymg.pwcca.facebookgoodies;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import io.github.libxposed.api.XposedInterface;

/** Cài đặt Messenger: remote preferences nhóm messenger_settings, ghi từ
 *  màn hình Messenger trong AppPatcher, đọc trong tiến trình Messenger. */
public final class MessengerConfig {
    public static final String GROUP = "messenger_settings";
    public static final String[] KEYS = {
            "messenger_seen", "messenger_local_read", "messenger_markers",
            "messenger_typing", "messenger_story_seen", "messenger_hide_ai",
            "messenger_presence", "messenger_inbox_ads", "messenger_ai_summary",
            "messenger_hide_instant"};
    private static volatile XposedInterface module;
    private MessengerConfig() {}
    public static void init(XposedInterface m) { module = m; }
    /** Bản Messenger này có nằm trong danh sách bindings đã kiểm chứng không. */
    public static boolean supported(String versionName, long versionCode) {
        return MessengerBuild.identify(versionName, versionCode) != MessengerBuild.UNSUPPORTED;
    }
    public static boolean defaultFor(String key) {
        return !"messenger_hide_instant".equals(key);
    }
    static Bundle bundle() {
        Bundle out = new Bundle();
        SharedPreferences prefs = null;
        try {
            if (module != null) prefs = module.getRemotePreferences(GROUP);
        } catch (Throwable ignored) {}
        for (String key : KEYS) {
            boolean value = defaultFor(key);
            if (prefs != null) {
                try { value = prefs.getBoolean(key, value); } catch (Throwable ignored) {}
            }
            out.putBoolean(key, value);
        }
        return out;
    }
    static void report(Context app, Bundle status) {
        // Gửi bộ đếm chẩn đoán về provider của AppPatcher như SettingsProvider
        // gốc, để màn hình Messenger hiện số lần từng hook đã bắn.
        try {
            app.getContentResolver().call(
                    com.apppatcher.module.MessengerDiagnosticsProvider.URI,
                    "report", null, status);
        } catch (RuntimeException ignored) { }
    }
}
