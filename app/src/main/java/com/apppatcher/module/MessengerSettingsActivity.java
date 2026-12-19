package com.apppatcher.module;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import io.github.libxposed.service.XposedService;
import ymg.pwcca.facebookgoodies.MessengerConfig;

/** Cài đặt Messenger (phần Messenger của FacebookGoodies, Apache-2.0).
 *  Ghi remote preferences messenger_settings; tiến trình Messenger đọc lại
 *  mỗi vài giây, riêng một số mục cần khởi động lại Messenger. */
public final class MessengerSettingsActivity extends Activity {
    private static final String[][] ITEMS = {
            {"messenger_seen", "Ẩn đã xem",
                    "Đọc tin mà không gửi trạng thái đã xem. Nhấn giữ biểu tượng cảm xúc trong đoạn chat để gửi đã xem thủ công."},
            {"messenger_local_read", "Đánh dấu đã đọc trên máy",
                    "Danh sách chat hiện đã đọc mà không gửi đã xem. Đổi xong khởi động lại Messenger."},
            {"messenger_markers", "Hiện biểu tượng trạng thái tin nhắn",
                    "Hiện biểu tượng chờ đã xem cạnh tin nhắn, kể cả tin đã thu hồi."},
            {"messenger_typing", "Ẩn trạng thái đang nhập",
                    "Không gửi hoạt động đang nhập tới Messenger."},
            {"messenger_story_seen", "Ẩn lượt xem story",
                    "Xem story mà không bị ghi vào danh sách người xem. Story có thể vẫn hiện chưa xem."},
            {"messenger_hide_ai", "Ẩn nút Meta AI",
                    "Ẩn nút Meta AI ở hộp thư đến. Đổi xong khởi động lại Messenger."},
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
        setContentView(scroll);
        XposedServiceHub.addListener(listener);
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
                    + "mục ghi chú khởi động lại thì buộc dừng Messenger mở lại.");
        } catch (Throwable failure) {
            setEnabledAll(false);
            note.setText("Không đọc được cài đặt từ LSPosed.");
        }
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
