package io.github.bardelyne.telegramtweaks;

import com.apppatcher.module.R;
import com.apppatcher.module.XposedServiceHub;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import io.github.libxposed.service.HookedTarget;
import io.github.libxposed.service.XposedService;

/**
 * Settings and status screen. Switches are written to LSPosed's remote preferences, which Telegram
 * reads live. Status comes from Telegram itself, on request, and the last report is kept for when
 * Telegram isn't running.
 */
public final class MainActivity extends Activity {

    /** Bảng màu Apple design của App Patcher: header theo nền trang, một màu nhấn xanh Apple. */
    private static final class Palette {
        final int header, headerText, headerSub, gray, block, title, sub, section, divider, accent, red, green, orange;

        Palette(int header, int headerText, int headerSub, int gray, int block, int title, int sub, int section,
                int divider, int accent, int red, int green, int orange) {
            this.header = header; this.headerText = headerText; this.headerSub = headerSub; this.gray = gray;
            this.block = block; this.title = title; this.sub = sub; this.section = section; this.divider = divider;
            this.accent = accent; this.red = red; this.green = green; this.orange = orange;
        }

        // header, headerText, headerSub, gray(nền), block, title, sub, section, divider, accent, red, green, orange
        static final Palette LIGHT = new Palette(0xFFF5F5F7, 0xFF1D1D1F, 0xFF6E6E73, 0xFFF5F5F7, 0xFFFFFFFF,
                0xFF1D1D1F, 0xFF6E6E73, 0xFF6E6E73, 0xFFE0E0E0, 0xFF0066CC, 0xFFFF3B30, 0xFF34C759, 0xFFFF9500);
        static final Palette DARK = new Palette(0xFF000000, 0xFFFFFFFF, 0xFF98989F, 0xFF000000, 0xFF1C1C1E,
                0xFFFFFFFF, 0xFF98989F, 0xFF98989F, 0xFF38383A, 0xFF2997FF, 0xFFFF453A, 0xFF30D158, 0xFFFF9F0A);
    }

    private Palette c;

    private final Handler main = new Handler(Looper.getMainLooper());
    private XposedService service;
    private SharedPreferences remote;     // switches, shared with Telegram through LSPosed
    private SharedPreferences reports;    // last status report per Telegram package, local to this app

    private LinearLayout root;
    private float dp;
    private boolean dark;

    /** Nhận kết nối LSPosed qua hub chung của App Patcher (một listener duy nhất cho cả app). */
    private final XposedServiceHub.Listener serviceListener = new XposedServiceHub.Listener() {
        @Override
        public void onServiceBind(XposedService s) {
            main.post(() -> {
                service = s;
                try {
                    remote = s.getRemotePreferences(Keys.PREFS);
                } catch (Throwable ignored) {
                    remote = null;
                }
                render();
                requestStatus();
            });
        }

        @Override
        public void onServiceDied(XposedService s) {
            main.post(() -> {
                if (service != s) return;
                service = null;
                remote = null;
                render();
            });
        }
    };

    private final BroadcastReceiver replies = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Bundle status = intent.getBundleExtra(Keys.EXTRA_STATUS);
            String pkg = intent.getStringExtra("pkg");
            if (status == null || pkg == null) return;
            saveReport(pkg, status);
            render();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dp = getResources().getDisplayMetrics().density;
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        reports = getSharedPreferences("reports", MODE_PRIVATE);
        if (getActionBar() != null) getActionBar().hide();

        c = dark ? Palette.DARK : Palette.LIGHT;
        getWindow().setStatusBarColor(c.header);
        getWindow().setNavigationBarColor(c.gray);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(c.gray);
        scroll.addView(root);
        setContentView(scroll);

        render();
        XposedServiceHub.addListener(serviceListener);
    }

    @Override
    protected void onDestroy() {
        XposedServiceHub.removeListener(serviceListener);
        super.onDestroy();
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(Keys.ACTION_STATUS_REPLY);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(replies, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(replies, filter);
        }
        requestStatus();
    }

    @Override
    protected void onStop() {
        unregisterReceiver(replies);
        super.onStop();
    }

    // ---- talking to Telegram --------------------------------------------------------------------

    /** Ask every installed Telegram to report. Replies arrive through a PendingIntent only we can make. */
    private void requestStatus() {
        int i = 0;
        for (String pkg : installedTelegrams()) {
            Intent reply = new Intent(Keys.ACTION_STATUS_REPLY).setPackage(getPackageName()).putExtra("pkg", pkg);
            PendingIntent pi = PendingIntent.getBroadcast(this, i++, reply,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
            sendBroadcast(new Intent(Keys.ACTION_STATUS_REQUEST).setPackage(pkg).putExtra(Keys.EXTRA_REPLY, pi));
        }
        // If Telegram is running but in the background, Android may hold the request until it wakes up.
        main.postDelayed(this::render, 1500);
    }

    private List<String> installedTelegrams() {
        List<String> out = new ArrayList<>();
        for (String pkg : Keys.TELEGRAM_PACKAGES) {
            try {
                getPackageManager().getPackageInfo(pkg, 0);
                out.add(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        return out;
    }

    private void saveReport(String pkg, Bundle b) {
        SharedPreferences.Editor e = reports.edit().putBoolean(pkg + ".has", true);
        for (String key : b.keySet()) {
            Object v = b.get(key);
            if (v instanceof String) e.putString(pkg + "." + key, (String) v);
            else if (v instanceof Integer) e.putInt(pkg + "." + key, (Integer) v);
            else if (v instanceof Long) e.putLong(pkg + "." + key, (Long) v);
        }
        e.apply();
    }

    private HookedTarget runningTarget(String pkg) {
        if (service == null) return null;
        try {
            for (HookedTarget t : service.getRunningTargets()) {
                if (t.getProcessName().equals(pkg)) return t;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private long ownVersionCode() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }

    private String ownVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    // ---- UI: laid out like Telegram's own settings -----------------------------------------------

    private void render() {
        root.removeAllViews();
        header();

        // Status
        List<String> telegrams = installedTelegrams();
        String reportPkg = null;
        for (String pkg : telegrams) {
            if (reportPkg == null && reports.getBoolean(pkg + ".has", false)) reportPkg = pkg;
        }
        LinearLayout status = block("Trạng thái");
        if (service == null) {
            status.addView(row(R.drawable.tg_ic_close, c.red, "Module chưa hoạt động",
                    "Bật App Patcher trong LSPosed, tick Telegram rồi khởi động lại Telegram.", null, null, null));
        } else {
            status.addView(row(R.drawable.tg_ic_check, c.green, "Module đang hoạt động",
                    service.getFrameworkName() + " " + service.getFrameworkVersion() + " · API " + service.getApiVersion(),
                    null, null, null));
        }
        if (telegrams.isEmpty()) {
            status.addView(divider(true));
            status.addView(row(R.drawable.tg_ic_close, c.sub, "Chưa cài Telegram", null, null, null, null));
        }
        for (String pkg : telegrams) {
            status.addView(divider(true));
            status.addView(telegramRow(pkg));
        }
        root.addView(status);
        gap(null);

        // Messages
        LinearLayout msgs = block("Tin nhắn");
        msgs.addView(featureRow(0, 0, Keys.ANTI_DELETE, "Chống thu hồi tin nhắn",
                "Giữ lại tin người khác đã xoá, đánh dấu thùng rác đỏ. Cả cuộc trò chuyện cũng được giữ: "
                        + "trò chuyện riêng và bí mật bị phía kia xoá, nhóm và kênh bị xoá hoặc đuổi bạn ra, "
                        + "kèm mọi nội dung bạn đã tải về.",
                reportPkg, Keys.F_ANTI_DELETE, reportPkg == null ? null
                        : reports.getInt(reportPkg + ".keptTotal", 0) + " tin đã giữ"));
        View del = row(0, 0, "Xoá các tin đã giữ", null, null, null, v -> confirmDeleteKept());
        ((TextView) del.findViewWithTag("title")).setTextColor(c.red);
        del.setEnabled(remote != null);
        del.setMinimumHeight(px(48));
        msgs.addView(del);
        msgs.addView(divider(false));
        msgs.addView(featureRow(0, 0, Keys.EDIT_HISTORY, "Lịch sử chỉnh sửa",
                "Lưu mọi phiên bản của tin đã sửa. Bấm biểu tượng đồng hồ xanh cạnh tin nhắn.",
                reportPkg, Keys.F_EDIT_HISTORY, reportPkg == null ? null
                        : reports.getInt(reportPkg + ".editedTotal", 0) + " tin đã sửa"));
        msgs.addView(divider(false));
        msgs.addView(featureRow(0, 0, Keys.SECONDS, "Giây trong giờ tin nhắn",
                "Hiện giờ gửi tin chính xác tới giây, ví dụ 13:14:07.",
                reportPkg, Keys.F_SECONDS, null));
        msgs.addView(divider(false));
        msgs.addView(featureRow(0, 0, Keys.HIDE_ADS, "Ẩn quảng cáo",
                "Không còn tin tài trợ trong kênh, dưới video và trò chuyện tài trợ trong tìm kiếm.",
                reportPkg, Keys.F_ADS, count(reportPkg, "adsBlocked", "yêu cầu quảng cáo đã chặn", "yêu cầu quảng cáo đã chặn")));
        root.addView(msgs);
        gap("Tắt chống thu hồi sẽ ẩn các tin đã giữ cho tới khi bật lại; mở lại cuộc trò chuyện để thấy "
                + "thay đổi. Xoá các tin đã giữ là xoá vĩnh viễn.");

        // Protected content
        LinearLayout prot = block("Nội dung được bảo vệ");
        prot.addView(featureRow(0, 0, Keys.UNLOCK, "Mở khoá nội dung được bảo vệ",
                "Lưu và sao chép trong kênh, nhóm và trò chuyện đã tắt tính năng này.",
                reportPkg, Keys.F_UNLOCK, null));
        prot.addView(divider(false));
        prot.addView(featureRow(0, 0, Keys.TIMED_MEDIA, "Giữ media xem một lần và tự huỷ",
                "Ảnh, video và tin thoại tự huỷ mở như media thường và không biến mất.",
                reportPkg, Keys.F_TIMED_MEDIA, reportPkg == null ? null
                        : reports.getInt(reportPkg + ".timedKept", 0) + " media đã giữ trong phiên này"));
        prot.addView(divider(false));
        prot.addView(featureRow(0, 0, Keys.SCREENSHOTS, "Cho phép chụp màn hình",
                "Chụp và quay màn hình ở mọi nơi trong Telegram. Không ai được thông báo.",
                reportPkg, Keys.F_SCREENSHOTS, null));
        prot.addView(divider(false));
        prot.addView(featureRow(0, 0, Keys.SAVE_STORIES, "Lưu story",
                "Lưu vào thư viện từ menu ⋮ của story bất kỳ, kể cả story được bảo vệ.",
                reportPkg, Keys.F_SAVE_STORIES, null));
        root.addView(prot);
        gap("Các tuỳ chọn này áp dụng khi Telegram tải tin nhắn và story; hãy mở lại cuộc trò chuyện "
                + "hoặc story nếu đã mở từ trước.");

        // Interface
        LinearLayout ui = block("Giao diện");
        ui.addView(featureRow(0, 0, Keys.SHOW_IDS, "Hiện ID",
                "ID người dùng, nhóm và kênh trong menu ⋮ của mọi trang cá nhân. Bấm để sao chép.",
                reportPkg, Keys.F_IDS, null));
        ui.addView(divider(false));
        ui.addView(featureRow(0, 0, Keys.NO_CHANNEL_SWITCH, "Không tự chuyển kênh",
                "Kéo lên ở cuối kênh không còn nhảy sang kênh chưa đọc tiếp theo.",
                reportPkg, Keys.F_CHANNEL_SWITCH, null));
        root.addView(ui);
        gap(null);

        // Ghost mode
        LinearLayout ghost = block("Chế độ ẩn danh");
        String[] g = statusOf(reportPkg, Keys.F_GHOST, reportPkg == null ? null
                : reports.getInt(reportPkg + ".blocked", 0) + " đã chặn · "
                + reports.getInt(reportPkg + ".readOnReply", 0) + " đã đọc khi trả lời trong phiên này");
        ghost.addView(row(0, 0, "Chế độ ẩn danh", null, g, null, null));
        ghost.addView(divider(false));
        ghost.addView(switchRow(0, 0, Keys.GHOST_READ, "Ẩn dấu đã đọc",
                "Kể cả dấu \"đã nghe\" ở tin thoại và video. Khi bạn gửi tin trong cuộc trò chuyện, "
                        + "nó sẽ được đánh dấu đã đọc vì rõ ràng bạn đã xem.", null));
        ghost.addView(divider(false));
        ghost.addView(switchRow(0, 0, Keys.GHOST_READ_SECRET, "Ẩn dấu đã đọc trong trò chuyện bí mật",
                "Không gì tự huỷ trên máy bạn. Khi bạn gửi tin, cuộc trò chuyện được đánh dấu đã đọc và "
                        + "hẹn giờ bên họ bắt đầu. Bấm đồng hồ cát cam cạnh tin nhắn để đánh dấu đã xem và "
                        + "bắt đầu hẹn giờ bên máy họ (kể cả các tin trước đó).", null));
        ghost.addView(divider(false));
        ghost.addView(switchRow(0, 0, Keys.GHOST_TYPING, "Ẩn trạng thái đang nhập",
                "Không hiện \"đang nhập…\", \"đang ghi âm…\" hay \"đang chọn sticker…\"", null));
        ghost.addView(divider(false));
        ghost.addView(switchRow(0, 0, Keys.GHOST_ONLINE, "Luôn ngoại tuyến",
                "Khi gửi tin, bạn vẫn có thể hiện trực tuyến trong chốc lát", null));
        ghost.addView(divider(false));
        ghost.addView(switchRow(0, 0, Keys.GHOST_STORIES, "Ẩn lượt xem story", null, null));
        root.addView(ghost);
        gap(null);

        // Actions
        LinearLayout actions = block(null);
        actions.addView(row(0, 0, "Làm mới trạng thái", null, null, null, v -> requestStatus()));
        if (!telegrams.isEmpty()) {
            String pkg = telegrams.get(0);
            actions.addView(divider(false));
            actions.addView(row(0, 0, "Mở Telegram", null, null, null, v -> {
                Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
                if (launch != null) startActivity(launch);
            }));
        }
        root.addView(actions);
        gap("Công tắc có hiệu lực ngay. Sau khi Telegram cập nhật, hãy kiểm tra Trạng thái ở đây trước: "
                + "mỗi tính năng sẽ cho biết nó có tìm thấy thứ cần thiết trong bản mới hay không.");
    }

    /** Header theo nền trang (không xanh đặc), tiêu đề chữ chính, icon app bên trái. */
    private void header() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable headerBg = new GradientDrawable();
        headerBg.setColor(c.header);
        float hr = px(24);
        headerBg.setCornerRadii(new float[]{0, 0, 0, 0, hr, hr, hr, hr});
        h.setBackground(headerBg);
        h.setPadding(px(20), px(20), px(20), px(22));
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(px(64), px(64));
        ilp.setMargins(0, 0, px(16), 0);
        h.addView(icon, ilp);
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        TextView t = text("Telegram", 22, c.headerText, true);
        names.addView(t);
        names.addView(text("App Patcher · phiên bản " + ownVersionName(), 14, c.headerSub, false));
        h.addView(names);
        root.addView(h);
    }

    private View telegramRow(String pkg) {
        String installed = "?";
        long installedCode = 0;
        android.graphics.drawable.Drawable icon = null;
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(pkg, 0);
            installed = pi.versionName;
            installedCode = pi.getLongVersionCode();
            icon = pi.applicationInfo.loadIcon(getPackageManager());
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        String name = pkg.endsWith(".web") ? "Telegram (bản web)" : pkg.endsWith(".beta") ? "Telegram Beta" : "Telegram";
        HookedTarget t = runningTarget(pkg);
        boolean has = reports.getBoolean(pkg + ".has", false);
        long reported = reports.getLong(pkg + ".reported", 0);
        long reportCode = reports.getLong(pkg + ".telegram.code", 0);

        int color;
        String detail;
        if (service == null) {
            color = c.sub;
            detail = "Chưa biết được khi module chưa hoạt động";
        } else if (t == null) {
            color = c.sub;
            detail = "Chưa chạy" + (has ? " · báo cáo cuối " + ago(reported) : " · mở một lần để có báo cáo");
        } else if (t.getState() == HookedTarget.State.STALE || t.getLoadedVersionCode() != ownVersionCode()) {
            color = c.orange;
            detail = "Đang chạy bản App Patcher cũ · hãy khởi động lại Telegram";
        } else {
            color = c.green;
            detail = "Đang chạy cùng bản này" + (has ? " · báo cáo " + ago(reported) : " · đang chờ báo cáo…");
        }
        if (has && reportCode != 0 && reportCode != installedCode) {
            color = c.orange;
            detail += "\nBáo cáo thuộc về Telegram " + reports.getString(pkg + ".telegram.version", "?")
                    + "; mở Telegram để kiểm tra bản này";
        }
        View row = row(R.drawable.tg_ic_open, c.accent, name + " " + installed, null, new String[]{Integer.toString(color), detail}, null, null);
        if (icon != null) {
            FrameLayout box = row.findViewWithTag("icon");
            box.removeAllViews();
            box.setBackground(null);
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(icon);
            box.addView(iv, new FrameLayout.LayoutParams(px(32), px(32), Gravity.CENTER));
        }
        return row;
    }

    /** A feature with a switch and a coloured line saying whether it works on this Telegram. */
    private View featureRow(int icon, int iconColor, String key, String title, String summary,
                            String pkg, String feature, String counter) {
        return switchRow(icon, iconColor, key, title, summary, statusOf(pkg, feature, counter));
    }

    private View switchRow(int icon, int iconColor, String key, String title, String summary, String[] status) {
        Switch sw = new Switch(this);
        sw.setChecked(remote == null || remote.getBoolean(key, true));
        sw.setEnabled(remote != null);
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{c.accent, 0xFFFFFFFF}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{(c.accent & 0x00FFFFFF) | 0x80000000,
                dark ? 0x55FFFFFF : 0x40000000}));
        sw.setOnCheckedChangeListener((b, checked) -> {
            if (remote != null) remote.edit().putBoolean(key, checked).apply();
        });
        return row(icon, iconColor, title, summary, status, sw, v -> { if (sw.isEnabled()) sw.toggle(); });
    }

    /** {color, text} for a feature's status line, or null when there's nothing to say. */
    private String[] statusOf(String pkg, String feature, String counter) {
        if (pkg == null) return new String[]{Integer.toString(c.sub), "Chưa có trạng thái · mở Telegram rồi bấm Làm mới trạng thái"};
        String state = reports.getString(pkg + ".f." + feature + ".state", "");
        int ok = reports.getInt(pkg + ".f." + feature + ".ok", 0);
        int total = reports.getInt(pkg + ".f." + feature + ".total", 0);
        String version = reports.getString(pkg + ".telegram.version", "?");
        String problems = reports.getString(pkg + ".f." + feature + ".problems", "");
        switch (state) {
            case "WORKING":
                return new String[]{Integer.toString(c.green),
                        "Đang hoạt động trên bản " + version + (counter == null ? "" : " · " + counter)};
            case "PARTIAL":
                return new String[]{Integer.toString(c.orange),
                        "Hoạt động một phần trên bản " + version + " (" + ok + "/" + total + ")" + (problems.isEmpty() ? "" : "\n" + problems)};
            default:
                return new String[]{Integer.toString(c.red),
                        "Chưa hoạt động trên bản " + version + (problems.isEmpty() ? "" : "\n" + problems)};
        }
    }

    /**
     * One Telegram-style list row: coloured rounded-square icon, title, optional summary, optional
     * coloured status line ({color, text}), optional widget on the right.
     */
    private View row(int icon, int iconColor, String title, String summary, String[] status, View end,
                     View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(px(56));
        row.setPadding(px(18), px(10), px(18), px(10));

        if (icon != 0) {
            FrameLayout box = new FrameLayout(this);
            box.setTag("icon");
            GradientDrawable sq = new GradientDrawable();
            sq.setColor(iconColor);
            sq.setCornerRadius(px(9));
            box.setBackground(sq);
            ImageView iv = new ImageView(this);
            iv.setImageResource(icon);
            box.addView(iv, new FrameLayout.LayoutParams(px(20), px(20), Gravity.CENTER));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(px(32), px(32));
            blp.setMargins(0, 0, px(20), 0);
            blp.gravity = Gravity.TOP;
            blp.topMargin = px(2);
            row.addView(box, blp);
        }

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = text(title, 16, c.title, false);
        t.setTag("title");
        texts.addView(t);
        if (summary != null) {
            TextView s = text(summary, 13, c.sub, false);
            s.setPadding(0, px(2), 0, 0);
            texts.addView(s);
        }
        if (status != null) {
            TextView s = text(status[1], 13, Integer.parseInt(status[0]), false);
            s.setPadding(0, px(3), 0, 0);
            texts.addView(s);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (end != null) {
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.setMargins(px(12), 0, 0, 0);
            row.addView(end, elp);
        }
        if (click != null) {
            row.setOnClickListener(click);
            android.util.TypedValue tv = new android.util.TypedValue();
            getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
            row.setForeground(getDrawable(tv.resourceId));
        }
        return row;
    }

    /** Thẻ bo góc theo hệ giao diện App Patcher, có tiêu đề mục tuỳ chọn. */
    private LinearLayout block(String title) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(c.block);
        bg.setCornerRadius(px(18));
        b.setBackground(bg);
        b.setClipToOutline(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(px(16), px(4), px(16), px(4));
        b.setLayoutParams(lp);
        if (title != null) {
            TextView t = text(title, 15, c.section, true);
            t.setPadding(px(18), px(14), px(18), px(2));
            b.addView(t);
        }
        return b;
    }

    /** The grey space between blocks, with an optional footnote, as in Telegram. */
    private void gap(String note) {
        if (note == null) {
            View v = new View(this);
            root.addView(v, new LinearLayout.LayoutParams(1, px(12)));
            return;
        }
        TextView t = text(note, 13, c.sub, false);
        t.setPadding(px(34), px(10), px(34), px(16));
        root.addView(t);
    }

    /** A hairline; {@code inset} lines up with text that follows an icon. */
    private View divider(boolean inset) {
        View v = new View(this);
        v.setBackgroundColor(c.divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, px(1) / 2));
        lp.setMargins(px(inset ? 70 : 18), 0, 0, 0);
        v.setLayoutParams(lp);
        return v;
    }

    /** Really deletes every kept message, through Telegram, after asking. */
    private void confirmDeleteKept() {
        if (remote == null) return;
        int n = 0;
        for (String pkg : installedTelegrams()) n = Math.max(n, reports.getInt(pkg + ".keptTotal", 0));
        String what = n > 0 ? n + " tin đã giữ" : "mọi tin đã giữ";
        new android.app.AlertDialog.Builder(this)
                .setTitle("Xoá các tin đã giữ?")
                .setMessage("Telegram sẽ xoá " + what + ", giống như khi không có App Patcher. "
                        + "Không thể hoàn tác. Nếu Telegram chưa chạy, việc xoá sẽ diễn ra ở lần mở tiếp theo.")
                .setPositiveButton("Xoá", (d, w) -> {
                    remote.edit().putLong(Keys.DELETE_KEPT_AT, System.currentTimeMillis()).apply();
                    main.postDelayed(this::requestStatus, 2000);
                })
                .setNegativeButton("Huỷ", null)
                .show();
    }

    private String count(String pkg, String key, String one, String many) {
        if (pkg == null) return null;
        int n = reports.getInt(pkg + "." + key, 0);
        return n + " " + many + " trong phiên này";
    }

    private CharSequence ago(long when) {
        if (when == 0) return "trước đây";
        long diff = System.currentTimeMillis() - when;
        if (diff < 60_000) return "vừa xong";
        long minutes = diff / 60_000;
        if (minutes < 60) return minutes + " phút trước";
        long hours = minutes / 60;
        if (hours < 24) return hours + " giờ trước";
        return (hours / 24) + " ngày trước";
    }

    private TextView text(String s, int sp, int color, boolean medium) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (medium) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private int px(float dps) {
        return Math.round(dps * dp);
    }
}
