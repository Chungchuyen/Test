package com.apppatcher.module;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import io.github.libxposed.service.XposedService;
import ymg.pwcca.facebookgoodies.MessengerConfig;

/** Cài đặt Messenger (phần Messenger của FacebookGoodies, Apache-2.0).
 *  Ghi remote preferences messenger_settings; tiến trình Messenger đọc lại
 *  mỗi vài giây, riêng một số mục cần khởi động lại Messenger. */
public final class MessengerSettingsActivity extends Activity {
    private static final String[][] ITEMS = {
            {"messenger_seen", "Ẩn đã xem",
                    "Đọc tin mà không gửi trạng thái đã xem. Khi nút biểu tượng cảm xúc cạnh ô nhập tin có chấm xanh, nhấn giữ nút đó để gửi đã xem thủ công."},
            {"messenger_local_read", "Đánh dấu đã đọc trên máy",
                    "Danh sách chat hiện đã đọc mà không gửi đã xem. Đổi xong khởi động lại Messenger."},
            {"messenger_markers", "Hiện biểu tượng trạng thái tin nhắn",
                    "Hiện biểu tượng mắt gạch chéo cạnh tin chưa gửi đã xem, kể cả tin đã thu hồi."},
            {"messenger_typing", "Ẩn trạng thái đang nhập",
                    "Không gửi hoạt động đang nhập tới Messenger."},
            {"messenger_story_seen", "Ẩn lượt xem story",
                    "Xem story mà không bị ghi vào danh sách người xem. Story có thể vẫn hiện chưa xem."},
            {"messenger_hide_ai", "Ẩn nút Meta AI",
                    "Ẩn nút Meta AI nổi ở hộp thư đến, không ẩn tab Meta AI ở thanh dưới. Đổi xong khởi động lại Messenger."},
            {"messenger_ai_summary", "Ẩn nút tóm tắt AI",
                    "Bỏ nút tóm tắt tin chưa đọc trong đoạn chat."},
            {"messenger_presence", "Ẩn trạng thái hoạt động",
                    "Không báo đang hoạt động; bạn bè cũng có thể không hiện trạng thái hoạt động nữa."},
            {"messenger_inbox_ads", "Ẩn quảng cáo hộp thư đến",
                    "Bỏ các cuộc trò chuyện được tài trợ khỏi danh sách chat."},
            {"messenger_hide_instant", "Ẩn nút Instant",
                    "Ẩn nút Instant ở hộp thư đến. Đổi xong khởi động lại Messenger."},
    };
    private final java.util.Map<String, Switch> switches = new java.util.HashMap<>();
    private TextView note;
    private TextView counters;
    private final XposedServiceHub.Listener listener = new XposedServiceHub.Listener() {
        @Override public void onServiceBind(XposedService service) {
            runOnUiThread(() -> load(service));
        }
        @Override public void onServiceDied(XposedService service) {
            runOnUiThread(() -> setEnabledAll(false));
        }
    };

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        TextView title = new TextView(this);
        title.setText("Messenger");
        title.setTextSize(28);
        root.addView(title);
        note = new TextView(this);
        note.setText("Đang chờ kết nối LSPosed…");
        note.setPadding(0, dp(8), 0, dp(16));
        root.addView(note);
        Button restart = new Button(this);
        restart.setText("Khởi động lại Messenger");
        restart.setAllCaps(false);
        restart.setOnClickListener(view -> restartMessenger(restart));
        root.addView(restart, new LinearLayout.LayoutParams(-1, -2));
        counters = new TextView(this);
        counters.setTextSize(13);
        counters.setPadding(0, dp(12), 0, dp(4));
        root.addView(counters);
        Button refreshCounters = new Button(this);
        refreshCounters.setText("Làm mới số liệu chẩn đoán");
        refreshCounters.setAllCaps(false);
        refreshCounters.setOnClickListener(view -> updateCounters());
        root.addView(refreshCounters, new LinearLayout.LayoutParams(-1, -2));
        for (String[] item : ITEMS) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(10), 0, dp(10));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(item[1]);
            name.setTextSize(16);
            TextView desc = new TextView(this);
            desc.setText(item[2]);
            desc.setTextSize(13);
            desc.setAlpha(0.65f);
            texts.addView(name);
            texts.addView(desc);
            Switch toggle = new Switch(this);
            toggle.setEnabled(false);
            toggle.setOnCheckedChangeListener((button, checked) -> save(item[0], checked));
            switches.put(item[0], toggle);
            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(toggle);
            root.addView(row);
        }
        TextView footer = new TextView(this);
        footer.setText("Hỗ trợ Messenger 584.1–590.0 đúng bản dựng đã kiểm chứng của "
                + "FacebookGoodies (YMGPwcca, Apache-2.0); bản khác hook tự tắt. "
                + "Tick phạm vi Messenger trong LSPosed rồi buộc dừng Messenger mở lại.");
        footer.setTextSize(13);
        footer.setAlpha(0.65f);
        footer.setPadding(0, dp(16), 0, 0);
        root.addView(footer);
        scroll.addView(root);
        // targetSdk 35 vẽ tràn viền: chừa thanh trạng thái/điều hướng như
        // màn hình chính, không để tiêu đề đè lên thanh trạng thái.
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            int top;
            int bottom;
            int left;
            int right;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout());
                top = bars.top;
                bottom = bars.bottom;
                left = bars.left;
                right = bars.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            view.setPadding(left, top, right, bottom);
            return insets;
        });
        setContentView(scroll);
        XposedServiceHub.addListener(listener);
    }

    @Override protected void onResume() {
        super.onResume();
        updateCounters();
    }

    /** Số lần từng hook Messenger đã bắn trong tiến trình Messenger hiện tại
     *  (bộ đếm chẩn đoán gốc FacebookGoodies): 0 nghĩa là chưa có sự kiện
     *  nào kích hoạt, không hẳn là hook hỏng. */
    private void updateCounters() {
        if (counters == null) return;
        SharedPreferences prefs = getSharedPreferences(
                MessengerDiagnosticsProvider.PREFS, 0);
        long updated = prefs.getLong("updated", 0);
        if (updated == 0) {
            counters.setText("Chẩn đoán hook: chưa nhận được số liệu từ Messenger. "
                    + "Tick phạm vi Messenger rồi bấm Khởi động lại Messenger.");
            return;
        }
        String time = new java.text.SimpleDateFormat("HH:mm:ss",
                java.util.Locale.getDefault()).format(new java.util.Date(updated));
        counters.setText("Chẩn đoán hook (cập nhật " + time + "):"
                + "\nHook đã cài: " + prefs.getInt("hooks", 0)
                + " · Lỗi: " + prefs.getInt("errors", 0)
                + "\nĐã chặn đã xem: " + prefs.getInt("reads", 0)
                + " · Đang nhập: " + prefs.getInt("typing", 0)
                + " · Lượt xem story: " + prefs.getInt("stories", 0)
                + "\nTrạng thái hoạt động: " + prefs.getInt("presence", 0)
                + " · Quảng cáo hộp thư đã bỏ: " + prefs.getInt("inboxAds", 0)
                + "\nNút Meta AI: " + (prefs.getInt("aiFab", 0) > 0 ? "đã ẩn" : "chưa ẩn")
                + " · Tóm tắt AI đã ẩn: " + prefs.getInt("aiSummary", 0)
                + "\nMenu đoạn chat đã hiện: " + prefs.getInt("chatMenuShown", 0)
                + " · Đã xem được gửi (ngoại lệ): " + prefs.getInt("readsAllowed", 0)
                + " · Gửi đã xem thủ công: " + prefs.getInt("manualSeen", 0));
    }

    @Override protected void onDestroy() {
        XposedServiceHub.removeListener(listener);
        super.onDestroy();
    }

    private void load(XposedService service) {
        try {
            SharedPreferences prefs = service.getRemotePreferences(MessengerConfig.GROUP);
            for (String[] item : ITEMS) {
                Switch toggle = switches.get(item[0]);
                toggle.setOnCheckedChangeListener(null);
                toggle.setChecked(prefs.getBoolean(item[0], MessengerConfig.defaultFor(item[0])));
                toggle.setOnCheckedChangeListener((button, checked) -> save(item[0], checked));
            }
            setEnabledAll(true);
            note.setText("Đã kết nối LSPosed. Thay đổi áp dụng sau vài giây; "
                    + "mục ghi chú khởi động lại thì buộc dừng Messenger mở lại.\n"
                    + diagnostics(service));
        } catch (Throwable failure) {
            setEnabledAll(false);
            note.setText("Không đọc được cài đặt từ LSPosed.");
        }
    }

    /** Chẩn đoán nhanh: phiên bản Messenger đang cài, có được hỗ trợ không,
     *  đã tick phạm vi LSPosed chưa — ba nguyên nhân hook không chạy. */
    private String diagnostics(XposedService service) {
        StringBuilder out = new StringBuilder();
        try {
            android.content.pm.PackageInfo info = getPackageManager()
                    .getPackageInfo("com.facebook.orca", 0);
            boolean supported = MessengerConfig.supported(info.versionName,
                    info.getLongVersionCode());
            out.append("Messenger đang cài: ").append(info.versionName)
                    .append(" (").append(info.getLongVersionCode()).append(") — ")
                    .append(supported ? "được hỗ trợ" : "CHƯA được hỗ trợ, hook tự tắt")
                    .append('.');
        } catch (Throwable failure) {
            out.append("Không đọc được phiên bản Messenger (chưa cài?).");
        }
        try {
            java.util.List<String> scope = service.getScope();
            boolean ticked = scope != null && scope.contains("com.facebook.orca");
            out.append(ticked
                    ? " Phạm vi LSPosed: đã tick Messenger."
                    : " Phạm vi LSPosed: CHƯA tick Messenger — tick rồi buộc dừng Messenger mở lại.");
        } catch (Throwable ignored) {
        }
        return out.toString();
    }

    private void save(String key, boolean value) {
        XposedService service = XposedServiceHub.currentService();
        if (service == null) return;
        try {
            service.getRemotePreferences(MessengerConfig.GROUP).edit()
                    .putBoolean(key, value).apply();
        } catch (Throwable ignored) {}
    }

    private void setEnabledAll(boolean enabled) {
        for (Switch toggle : switches.values()) toggle.setEnabled(enabled);
        if (!enabled) note.setText("Chưa kết nối LSPosed — bật AppPatcher trong LSPosed rồi mở lại.");
    }

    /** Buộc dừng rồi mở lại Messenger bằng root, cùng cơ chế mục
     *  “Khởi động lại Zalo” (resolve launcher, am force-stop, am start). */
    private void restartMessenger(Button button) {
        button.setEnabled(false);
        button.setText("Đang khởi động lại Messenger…");
        new Thread(() -> {
            boolean ok = false;
            try {
                String command = "launcher=$(cmd package resolve-activity --brief "
                        + "-a android.intent.action.MAIN "
                        + "-c android.intent.category.LAUNCHER com.facebook.orca | tail -n 1) "
                        + "&& [ \"${launcher#com.facebook.orca/}\" != \"$launcher\" ] "
                        + "&& am force-stop com.facebook.orca "
                        + "&& am start -n \"$launcher\"";
                Process process = new ProcessBuilder("su", "-c", command)
                        .redirectErrorStream(true).start();
                ok = process.waitFor() == 0;
            } catch (Throwable ignored) {
            }
            boolean result = ok;
            runOnUiThread(() -> {
                button.setEnabled(true);
                button.setText("Khởi động lại Messenger");
                Toast.makeText(this, result
                        ? "Đã khởi động lại Messenger"
                        : "Không khởi động lại được, hãy buộc dừng Messenger thủ công",
                        Toast.LENGTH_SHORT).show();
            });
        }, "messenger-restart").start();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
