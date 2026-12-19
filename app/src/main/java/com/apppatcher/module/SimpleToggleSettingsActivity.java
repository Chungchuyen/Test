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

/** Màn hình cài đặt một công tắc dùng chung cho module Google Photos/Gmail,
 *  cùng bố cục và cơ chế remote preferences như màn hình Messenger. */
public abstract class SimpleToggleSettingsActivity extends Activity {
    protected abstract String title();
    protected abstract String targetPackage();
    protected abstract String targetName();
    protected abstract String prefsGroup();
    protected abstract String prefsKey();
    protected abstract String toggleName();
    protected abstract String toggleDesc();
    protected abstract String footer();

    private TextView note;
    private Switch toggle;
    private final XposedServiceHub.Listener listener = new XposedServiceHub.Listener() {
        @Override public void onServiceBind(XposedService service) {
            runOnUiThread(() -> load(service));
        }
        @Override public void onServiceDied(XposedService service) {
            runOnUiThread(() -> {
                toggle.setEnabled(false);
                note.setText("Chưa kết nối LSPosed — bật AppPatcher trong LSPosed rồi mở lại.");
            });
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
        title.setText(title());
        title.setTextSize(28);
        root.addView(title);
        note = new TextView(this);
        note.setText("Đang chờ kết nối LSPosed…");
        note.setPadding(0, dp(8), 0, dp(16));
        root.addView(note);
        Button restart = new Button(this);
        restart.setText("Khởi động lại " + targetName());
        restart.setAllCaps(false);
        restart.setOnClickListener(view -> restartTarget(restart));
        root.addView(restart, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(toggleName());
        name.setTextSize(16);
        TextView desc = new TextView(this);
        desc.setText(toggleDesc());
        desc.setTextSize(13);
        desc.setAlpha(0.65f);
        texts.addView(name);
        texts.addView(desc);
        toggle = new Switch(this);
        toggle.setEnabled(false);
        toggle.setOnCheckedChangeListener((button, checked) -> save(checked));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(toggle);
        root.addView(row);
        TextView footer = new TextView(this);
        footer.setText(footer());
        footer.setTextSize(13);
        footer.setAlpha(0.65f);
        footer.setPadding(0, dp(16), 0, 0);
        root.addView(footer);
        scroll.addView(root);
        // targetSdk 35 vẽ tràn viền: chừa thanh trạng thái/điều hướng như
        // màn hình Messenger, không để tiêu đề đè lên thanh trạng thái.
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

    @Override protected void onDestroy() {
        XposedServiceHub.removeListener(listener);
        super.onDestroy();
    }

    private void load(XposedService service) {
        try {
            SharedPreferences prefs = service.getRemotePreferences(prefsGroup());
            toggle.setOnCheckedChangeListener(null);
            toggle.setChecked(prefs.getBoolean(prefsKey(), true));
            toggle.setOnCheckedChangeListener((button, checked) -> save(checked));
            toggle.setEnabled(true);
            note.setText("Đã kết nối LSPosed. Đổi công tắc xong bấm Khởi động lại "
                    + targetName() + " để áp dụng.\n" + diagnostics(service));
        } catch (Throwable failure) {
            toggle.setEnabled(false);
            note.setText("Không đọc được cài đặt từ LSPosed.");
        }
    }

    private String diagnostics(XposedService service) {
        StringBuilder out = new StringBuilder();
        try {
            android.content.pm.PackageInfo info = getPackageManager()
                    .getPackageInfo(targetPackage(), 0);
            out.append(targetName()).append(" đang cài: ").append(info.versionName)
                    .append(" (").append(info.getLongVersionCode()).append(").");
        } catch (Throwable failure) {
            out.append("Không đọc được phiên bản ").append(targetName())
                    .append(" (chưa cài?).");
        }
        try {
            java.util.List<String> scope = service.getScope();
            boolean ticked = scope != null && scope.contains(targetPackage());
            out.append(ticked
                    ? " Phạm vi LSPosed: đã tick " + targetName() + "."
                    : " Phạm vi LSPosed: CHƯA tick " + targetName()
                            + " — tick rồi buộc dừng " + targetName() + " mở lại.");
        } catch (Throwable ignored) {
        }
        return out.toString();
    }

    private void save(boolean value) {
        XposedService service = XposedServiceHub.currentService();
        if (service == null) return;
        try {
            service.getRemotePreferences(prefsGroup()).edit()
                    .putBoolean(prefsKey(), value).apply();
        } catch (Throwable ignored) {
        }
    }

    /** Buộc dừng rồi mở lại app đích bằng root, cùng cơ chế nút
     *  “Khởi động lại Messenger”. */
    private void restartTarget(Button button) {
        button.setEnabled(false);
        button.setText("Đang khởi động lại " + targetName() + "…");
        new Thread(() -> {
            boolean ok = false;
            try {
                String pkg = targetPackage();
                String command = "launcher=$(cmd package resolve-activity --brief "
                        + "-a android.intent.action.MAIN "
                        + "-c android.intent.category.LAUNCHER " + pkg + " | tail -n 1) "
                        + "&& [ \"${launcher#" + pkg + "/}\" != \"$launcher\" ] "
                        + "&& am force-stop " + pkg + " "
                        + "&& am start -n \"$launcher\"";
                Process process = new ProcessBuilder("su", "-c", command)
                        .redirectErrorStream(true).start();
                ok = process.waitFor() == 0;
            } catch (Throwable ignored) {
            }
            boolean result = ok;
            runOnUiThread(() -> {
                button.setEnabled(true);
                button.setText("Khởi động lại " + targetName());
                Toast.makeText(this, result
                        ? "Đã khởi động lại " + targetName()
                        : "Không khởi động lại được, hãy buộc dừng " + targetName()
                                + " thủ công rồi mở lại",
                        Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
