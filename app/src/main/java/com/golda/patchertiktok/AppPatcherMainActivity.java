package com.golda.patchertiktok;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.apppatcher.module.BuildConfig;
import com.apppatcher.module.XposedServiceHub;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.libxposed.service.HookedTarget;
import io.github.libxposed.service.XposedService;

/**
 * Màn hình chính của AppPatcher, dựng đúng cấu trúc và phong cách giao diện
 * cài đặt gốc của TikTok Patch ({@link ModSettingsActivity#mainPage}):
 * tiêu đề lớn thu gọn, một dòng trạng thái lặng, thẻ bo 16dp với hàng cao
 * 54dp, bảng màu đơn sắc {@link Palette#settings}. Khác bản gốc ở nội dung:
 * thay danh sách công tắc TikTok (chỉ đọc được trong tiến trình TikTok, nơi
 * cài đặt TikTok vẫn mở như gốc) bằng ba ứng dụng được vá — Facebook, TikTok,
 * Zalo — cùng trạng thái phạm vi LSPosed và hook đang chạy.
 */
public final class AppPatcherMainActivity extends Activity {

    private static final class Target {
        final String name;
        final String description;
        final String[] packages;
        final String settingsClass;
        final Glyph.Kind fallbackIcon;

        Target(String name, String description, String[] packages,
               String settingsClass, Glyph.Kind fallbackIcon) {
            this.name = name;
            this.description = description;
            this.packages = packages;
            this.settingsClass = settingsClass;
            this.fallbackIcon = fallbackIcon;
        }
    }

    private static final Target[] TARGETS = {
            new Target("Facebook",
                    "Chặn quảng cáo, lọc bảng tin, tải video và story, AMOLED, mở link ngoài…",
                    new String[]{"com.facebook.katana"},
                    "tn.loukious.facebookappadsremover.ui.MainActivity",
                    Glyph.Kind.FEED),
            new Target("TikTok",
                    "Chặn quảng cáo, tải không watermark, tự cuộn, ẩn LIVE, lọc video, ẩn danh…",
                    new String[]{"com.zhiliaoapp.musically", "com.ss.android.ugc.trill"},
                    "com.golda.patchertiktok.OpenInTikTok",
                    Glyph.Kind.PLAY),
            new Target("Messenger",
                    "Ẩn đã xem/đang nhập, xem story ẩn danh, ẩn quảng cáo hộp thư, ẩn Meta AI…",
                    new String[]{"com.facebook.orca"},
                    "com.apppatcher.module.MessengerSettingsActivity",
                    Glyph.Kind.COMMENT),
            new Target("Zalo",
                    "Ẩn quảng cáo và mục thừa, lọc thông báo, quyền riêng tư, ghi âm cuộc gọi…",
                    new String[]{"com.zing.zalo"},
                    "com.ez.zalopatch.StatusActivity",
                    Glyph.Kind.COMMENT),
            new Target("Google Photos",
                    "Sao lưu ảnh/video chất lượng gốc không giới hạn…",
                    new String[]{"com.google.android.apps.photos"},
                    "com.apppatcher.module.PhotosSettingsActivity",
                    Glyph.Kind.IMAGE),
            new Target("Gmail",
                    "Ẩn quảng cáo tài trợ trong tab Quảng cáo/Mạng xã hội…",
                    new String[]{"com.google.android.gm"},
                    "com.apppatcher.module.GmailSettingsActivity",
                    Glyph.Kind.NOTE),
    };

    private final ArrayDeque<View> pages = new ArrayDeque<>();
    private Palette palette;
    private FrameLayout stack;
    private View scopeBar;
    private TextView scopeBarHint;
    private Object backCallback;
    private int topInset;
    private int bottomInset;

    private XposedService service;
    private String framework;
    private final Set<String> scope = new HashSet<>();
    private final Set<String> running = new HashSet<>();

    // Các view của trang chính cần cập nhật khi trạng thái LSPosed đổi.
    private View statusDot;
    private TextView statusText;
    private final List<TextView> targetValues = new ArrayList<>();

    private final XposedServiceHub.Listener listener = new XposedServiceHub.Listener() {
        @Override
        public void onServiceBind(XposedService bound) {
            runOnUiThread(() -> {
                service = bound;
                framework = null;
                try {
                    framework = bound.getFrameworkName() + " " + bound.getFrameworkVersion()
                            + " (API " + bound.getApiVersion() + ")";
                } catch (Throwable ignored) {
                }
                refreshState();
            });
        }

        @Override
        public void onServiceDied(XposedService dead) {
            runOnUiThread(() -> {
                if (service == dead) service = null;
                framework = null;
                scope.clear();
                running.clear();
                refreshUi();
            });
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        boolean dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        // Đơn sắc như màn hình cài đặt gốc; không đọc được AMOLED/màu nhấn của
        // TikTok từ tiến trình AppPatcher nên dùng mặc định của bản gốc.
        palette = Palette.settings(dark, false, 0);

        FrameLayout root = new FrameLayout(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.setTextDirection(View.TEXT_DIRECTION_LTR);
        root.setBackgroundColor(palette.background);
        stack = new FrameLayout(this);
        root.addView(stack, new FrameLayout.LayoutParams(-1, -1));
        scopeBar = scopeBar();
        root.addView(scopeBar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout());
                topInset = bars.top;
                bottomInset = bars.bottom;
            } else {
                topInset = insets.getSystemWindowInsetTop();
                bottomInset = insets.getSystemWindowInsetBottom();
            }
            for (int i = 0; i < stack.getChildCount(); i++) applyInsets(stack.getChildAt(i));
            scopeBar.setPadding(dp(12), dp(8), dp(12), dp(12) + bottomInset);
            return insets;
        });
        setContentView(root);
        setupWindow();
        push(mainPage(), false);
        refreshUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        XposedServiceHub.addListener(listener);
    }

    @Override
    protected void onStop() {
        XposedServiceHub.removeListener(listener);
        super.onStop();
    }

    @Override
    @SuppressWarnings("deprecation")
    @android.annotation.SuppressLint("GestureBackNavigation")
    public void onBackPressed() {
        if (pages.size() > 1) pop();
        else super.onBackPressed();
    }

    // ---- window ----------------------------------------------------------------

    @SuppressWarnings("deprecation")
    private void setupWindow() {
        Window window = getWindow();
        window.setBackgroundDrawable(new ColorDrawable(palette.background));
        window.setStatusBarColor(0);
        window.setNavigationBarColor(0);
        if (Build.VERSION.SDK_INT >= 29) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            int light = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            android.view.WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.setSystemBarsAppearance(palette.dark ? 0 : light, light);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (!palette.dark) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            window.getDecorView().setSystemUiVisibility(flags);
        }
    }

    // ---- trạng thái LSPosed ------------------------------------------------------

    private void refreshState() {
        scope.clear();
        running.clear();
        XposedService svc = service;
        if (svc != null) {
            try {
                List<String> current = svc.getScope();
                if (current != null) scope.addAll(current);
            } catch (Throwable ignored) {
            }
            try {
                List<HookedTarget> targets = svc.getRunningTargets();
                if (targets != null) {
                    for (HookedTarget target : targets) {
                        if (target != null && target.getProcessName() != null) {
                            running.add(target.getProcessName());
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        refreshUi();
    }

    private List<String> installedPackages(Target target) {
        List<String> installed = new ArrayList<>();
        for (String pkg : target.packages) {
            try {
                getPackageManager().getPackageInfo(pkg, 0);
                installed.add(pkg);
            } catch (Throwable ignored) {
            }
        }
        return installed;
    }

    private boolean isRunning(Target target) {
        for (String pkg : installedPackages(target)) {
            for (String process : running) {
                if (process.equals(pkg) || process.startsWith(pkg + ":")) return true;
            }
        }
        return false;
    }

    private boolean inScope(Target target) {
        for (String pkg : installedPackages(target)) {
            if (scope.contains(pkg)) return true;
        }
        return false;
    }

    private List<String> missingScopePackages() {
        List<String> missing = new ArrayList<>();
        for (Target target : TARGETS) {
            for (String pkg : installedPackages(target)) {
                if (!scope.contains(pkg)) missing.add(pkg);
            }
        }
        return missing;
    }

    private String missingScopeNames() {
        List<String> names = new ArrayList<>();
        for (Target target : TARGETS) {
            List<String> installed = installedPackages(target);
            boolean missing = false;
            for (String pkg : installed) {
                if (!scope.contains(pkg)) missing = true;
            }
            if (missing) names.add(target.name);
        }
        return TextUtils.join(", ", names);
    }

    /** Giá trị ngắn ở cuối hàng ứng dụng, như cột giá trị của hàng điều hướng gốc. */
    private String targetValue(Target target) {
        if (installedPackages(target).isEmpty()) return "Chưa cài";
        if (service == null) return "";
        if (!inScope(target)) return "Chưa tick phạm vi";
        if (isRunning(target)) return "Đang chạy";
        return "Đã tick phạm vi";
    }

    private String targetDetail(Target target) {
        if (installedPackages(target).isEmpty()) return "Chưa cài trên máy";
        if (service == null) return "Chưa kết nối LSPosed";
        if (!inScope(target)) return "Chưa tick phạm vi LSPosed — chưa được vá";
        if (isRunning(target)) {
            return "Hook đang chạy" + ("TikTok".equals(target.name)
                    ? " · cài đặt mở ngay trong TikTok" : "");
        }
        return "Đã tick phạm vi · khởi động lại app để áp dụng";
    }

    private void refreshUi() {
        if (statusText != null) {
            boolean bound = service != null;
            boolean missing = bound && !missingScopePackages().isEmpty();
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(bound && !missing ? 0xFF2BB673 : 0xFFFF9F0A);
            statusDot.setBackground(circle);
            if (!bound) {
                statusText.setText("Chưa kết nối LSPosed · bật AppPatcher trong LSPosed rồi mở lại");
            } else if (missing) {
                statusText.setText("Đã kết nối LSPosed · chưa tick phạm vi cho "
                        + missingScopeNames());
            } else {
                statusText.setText("Đã kết nối LSPosed"
                        + (framework != null ? " · " + framework : "")
                        + " · phạm vi đã đủ");
            }
        }
        for (int i = 0; i < targetValues.size() && i < TARGETS.length; i++) {
            targetValues.get(i).setText(targetValue(TARGETS[i]));
        }
        boolean showBar = service != null && !missingScopePackages().isEmpty();
        scopeBar.setVisibility(showBar ? View.VISIBLE : View.GONE);
        if (showBar) {
            scopeBarHint.setText("Chưa tick phạm vi cho: " + missingScopeNames()
                    + ". Chưa tick thì app đó không được vá.");
        }
        for (View page : pages) {
            if (page.getTag() instanceof Runnable) ((Runnable) page.getTag()).run();
        }
    }

    private void requestScope() {
        XposedService svc = service;
        List<String> missing = missingScopePackages();
        if (svc == null || missing.isEmpty()) return;
        try {
            svc.requestScope(missing, new XposedService.OnScopeEventListener() {
                @Override
                public void onScopeRequestApproved(List<String> approved) {
                    runOnUiThread(() -> {
                        refreshState();
                        Toast.makeText(AppPatcherMainActivity.this,
                                "Đã bật phạm vi. Hãy khởi động lại các app được vá.",
                                Toast.LENGTH_LONG).show();
                    });
                }

                @Override
                public void onScopeRequestFailed(String message) {
                    runOnUiThread(() -> Toast.makeText(AppPatcherMainActivity.this,
                            "Không bật được phạm vi: " + message,
                            Toast.LENGTH_LONG).show());
                }
            });
        } catch (Throwable error) {
            Toast.makeText(this, "Hãy tick phạm vi thủ công trong LSPosed.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void openTarget(Target target) {
        if (installedPackages(target).isEmpty()) {
            Toast.makeText(this, target.name + " chưa được cài trên máy",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent().setClassName(this, target.settingsClass));
        } catch (RuntimeException error) {
            Toast.makeText(this, "Không mở được cài đặt " + target.name,
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ---- các trang ---------------------------------------------------------------

    private View mainPage() {
        Page page = new Page("AppPatcher", true);
        statusLine(page.content);

        header(page.content, "Ứng dụng được vá");
        LinearLayout card = card(page.content);
        targetValues.clear();
        for (Target target : TARGETS) {
            LinearLayout row = row(card);
            leadingIcon(row, target);
            texts(row, target.name, target.description);
            TextView value = new TextView(this);
            value.setTextColor(palette.textSecondary);
            value.setTextSize(16);
            value.setTypeface(Fonts.regular(this));
            value.setSingleLine(true);
            value.setEllipsize(TextUtils.TruncateAt.END);
            value.setMaxWidth(dp(150));
            LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(-2, -2);
            valueParams.setMarginStart(dp(12));
            row.addView(value, valueParams);
            targetValues.add(value);
            ImageView chevron = new ImageView(this);
            chevron.setImageDrawable(new Glyph(Glyph.Kind.CHEVRON, palette.chevron, dp(20)));
            LinearLayout.LayoutParams chevronParams = new LinearLayout.LayoutParams(dp(20), dp(20));
            chevronParams.setMarginStart(dp(4));
            row.addView(chevron, chevronParams);
            row.setOnClickListener(view -> openTarget(target));
        }

        page.content.addView(new View(this), new LinearLayout.LayoutParams(-1, dp(12)));
        LinearLayout about = card(page.content);
        LinearLayout more = row(about);
        texts(more, "Thêm", "Phiên bản " + BuildConfig.VERSION_NAME + ", giới thiệu, mã nguồn");
        ImageView moreChevron = new ImageView(this);
        moreChevron.setImageDrawable(new Glyph(Glyph.Kind.CHEVRON, palette.chevron, dp(20)));
        more.addView(moreChevron, new LinearLayout.LayoutParams(dp(20), dp(20)));
        more.setOnClickListener(view -> push(morePage(), true));

        page.footer("Sau khi cài, gỡ hoặc tắt các module riêng cũ (Facebook App Ads Remover, FacebookGoodies, "
                + "TiktokPatchXposed, Zalo Patch) để tránh hai bản cùng vá một app. "
                + "Riêng TikTok, cài đặt mở ngay trong TikTok và giữ nguyên cài đặt cũ.");
        return page.root;
    }

    /** Một dòng lặng dưới tiêu đề, như statusLine của bản gốc; bấm mở trang Trạng thái. */
    private void statusLine(LinearLayout content) {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(dp(14), dp(6), dp(12), dp(6));
        line.setBackground(new RippleDrawable(ColorStateList.valueOf(palette.pressed), null,
                rounded(0xFFFFFFFF, dp(10))));
        line.setClickable(true);
        line.setFocusable(true);
        line.setOnClickListener(view -> push(statusPage(), true));
        statusDot = new View(this);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(7), dp(7));
        dotParams.setMarginEnd(dp(10));
        line.addView(statusDot, dotParams);
        statusText = new TextView(this);
        statusText.setTextColor(palette.textSecondary);
        statusText.setTextSize(13.5f);
        statusText.setTypeface(Fonts.regular(this));
        line.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView chevron = new ImageView(this);
        chevron.setImageDrawable(new Glyph(Glyph.Kind.CHEVRON, palette.chevron, dp(16)));
        line.addView(chevron, new LinearLayout.LayoutParams(dp(16), dp(16)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(dp(10), 0, dp(10), dp(10));
        content.addView(line, params);
    }

    private View statusPage() {
        Page page = new Page("Trạng thái", true);
        LinearLayout card = page.card();
        List<View> dots = new ArrayList<>();
        List<TextView> details = new ArrayList<>();
        for (Target target : TARGETS) {
            LinearLayout row = row(card);
            row.setClickable(false);
            row.setBackground(null);
            View dot = new View(this);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(8), dp(8));
            dotParams.setMarginEnd(dp(14));
            row.addView(dot, dotParams);
            dots.add(dot);
            LinearLayout texts = texts(row, target.name, targetDetail(target));
            details.add((TextView) texts.getChildAt(1));
        }

        page.content.addView(new View(this), new LinearLayout.LayoutParams(-1, dp(12)));
        LinearLayout actions = card(page.content);
        LinearLayout enable = row(actions);
        texts(enable, "Bật phạm vi LSPosed",
                "Tick phạm vi cho các app đã cài mà chưa được tick");
        ImageView chevron = new ImageView(this);
        chevron.setImageDrawable(new Glyph(Glyph.Kind.CHEVRON, palette.chevron, dp(20)));
        enable.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(20)));
        enable.setOnClickListener(view -> {
            if (service == null) {
                Toast.makeText(this,
                        "Chưa kết nối LSPosed. Bật AppPatcher trong LSPosed rồi mở lại app này.",
                        Toast.LENGTH_LONG).show();
            } else if (missingScopePackages().isEmpty()) {
                Toast.makeText(this, "Phạm vi đã đủ cho các app đã cài.",
                        Toast.LENGTH_SHORT).show();
            } else {
                requestScope();
            }
        });

        page.footer("Chưa tick phạm vi thì app đó không được vá. Sau khi tick, khởi động lại "
                + "app đích để hook chạy. Lần đầu mở Facebook sau khi cài, module cần vài phút "
                + "quét để tìm điểm chặn quảng cáo; trong lúc quét quảng cáo có thể vẫn hiện — "
                + "hãy để Facebook mở yên 3–5 phút rồi kiểm tra lại.");
        page.root.setTag((Runnable) () -> {
            for (int i = 0; i < TARGETS.length; i++) {
                Target target = TARGETS[i];
                boolean ok = service != null && inScope(target) && isRunning(target);
                GradientDrawable circle = new GradientDrawable();
                circle.setShape(GradientDrawable.OVAL);
                circle.setColor(ok ? 0xFF2BB673 : 0xFFFF9F0A);
                dots.get(i).setBackground(circle);
                details.get(i).setText(targetDetail(target));
            }
        });
        ((Runnable) page.root.getTag()).run();
        return page.root;
    }

    private View morePage() {
        Page page = new Page("Thêm", false);
        LinearLayout about = page.card();
        navigation(about, "Phiên bản", BuildConfig.VERSION_NAME, null);
        LinearLayout credits = row(about);
        credits.setClickable(false);
        credits.setBackground(null);
        texts(credits, "Giới thiệu",
                "Gộp từ FacebookAppAdsRemover (Loukious), TiktokPatchXposed (hik0w), "
                        + "Zalo Patch (amarinne) và phần Messenger của FacebookGoodies "
                        + "(YMGPwcca, Apache-2.0) thành một module LSPosed duy nhất.");

        header(page.content, "Mã nguồn");
        LinearLayout sources = card(page.content);
        navigation(sources, "TikTok Patch", "hik0w", view -> openUrl(
                "https://github.com/hik0w/TiktokPatchXposed"));
        navigation(sources, "Facebook Patch", "Loukious", view -> openUrl(
                "https://github.com/Loukious/FacebookAppAdsRemover"));
        navigation(sources, "Zalo Patch", "amarinne", view -> openUrl(
                "https://github.com/amarinne/zalo-patch"));
        return page.root;
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (RuntimeException ignored) {
        }
    }

    /** Thanh đáy đảo màu như restartBar gốc, chỉ hiện khi còn thiếu phạm vi. */
    private View scopeBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout inner = new LinearLayout(this);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setPadding(dp(16), dp(8), dp(8), dp(8));
        inner.setBackground(rounded(palette.textPrimary, dp(12)));
        scopeBarHint = new TextView(this);
        scopeBarHint.setTextColor(blend(palette.background, palette.textPrimary, 0.35f));
        scopeBarHint.setTextSize(13.5f);
        scopeBarHint.setTypeface(Fonts.regular(this));
        inner.addView(scopeBarHint, new LinearLayout.LayoutParams(0, -2, 1));
        TextView button = new TextView(this);
        button.setText("Bật phạm vi");
        button.setTextColor(palette.background);
        button.setTextSize(15);
        button.setTypeface(Fonts.semibold(this));
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), 0, dp(14), 0);
        button.setMinHeight(dp(40));
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(palette.dark ? 0x22000000 : 0x33FFFFFF), null,
                rounded(0xFFFFFFFF, dp(10))));
        button.setOnClickListener(view -> requestScope());
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-2, dp(40));
        buttonParams.setMarginStart(dp(12));
        inner.addView(button, buttonParams);
        bar.addView(inner, new LinearLayout.LayoutParams(-1, -2));
        bar.setVisibility(View.GONE);
        return bar;
    }

    // ---- điều hướng trang (rút gọn từ ModSettingsActivity) ------------------------

    private void push(View page, boolean animate) {
        View previous = pages.peek();
        pages.push(page);
        stack.addView(page, new FrameLayout.LayoutParams(-1, -1));
        applyInsets(page);
        if (previous != null) {
            if (animate) {
                page.setAlpha(0f);
                page.setTranslationX(dp(18));
                page.animate().alpha(1f).translationX(0).setDuration(200).start();
                previous.animate().alpha(0f).setDuration(200)
                        .withEndAction(() -> previous.setVisibility(View.INVISIBLE)).start();
            } else {
                previous.setVisibility(View.INVISIBLE);
            }
        }
        syncBackCallback();
    }

    private void pop() {
        if (pages.size() < 2) return;
        View page = pages.pop();
        View previous = pages.peek();
        previous.setVisibility(View.VISIBLE);
        previous.setAlpha(1f);
        previous.setTranslationX(0);
        page.animate().alpha(0f).translationX(dp(18)).setDuration(150)
                .withEndAction(() -> stack.removeView(page)).start();
        if (previous.getTag() instanceof Runnable) ((Runnable) previous.getTag()).run();
        syncBackCallback();
    }

    private void syncBackCallback() {
        if (Build.VERSION.SDK_INT < 33) return;
        android.window.OnBackInvokedDispatcher dispatcher = getOnBackInvokedDispatcher();
        if (pages.size() > 1 && backCallback == null) {
            android.window.OnBackInvokedCallback callback = this::pop;
            dispatcher.registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
            backCallback = callback;
        } else if (pages.size() <= 1 && backCallback != null) {
            dispatcher.unregisterOnBackInvokedCallback(
                    (android.window.OnBackInvokedCallback) backCallback);
            backCallback = null;
        }
    }

    private void applyInsets(View page) {
        Object holder = page.getTag(R_ID_INSETS);
        if (holder instanceof Insettable) ((Insettable) holder).apply(topInset, bottomInset);
    }

    private interface Insettable {
        void apply(int top, int bottom);
    }

    private static final int R_ID_INSETS = 0x7f0b0001;

    // ---- component dùng chung (đúng số đo của ModSettingsActivity gốc) ------------

    private void header(LinearLayout parent, String title) {
        TextView header = new TextView(this);
        header.setText(title);
        header.setTextColor(palette.textTertiary);
        header.setTextSize(12.5f);
        header.setTypeface(Fonts.regular(this));
        header.setPadding(dp(34), dp(24), dp(34), dp(8));
        if (Build.VERSION.SDK_INT >= 28) header.setAccessibilityHeading(true);
        parent.addView(header);
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(palette.card, dp(16)));
        card.setClipToOutline(true);
        GradientDrawable line = new GradientDrawable();
        line.setColor(palette.hairline);
        line.setSize(0, Math.max(1, dp(0.5f)));
        card.setDividerDrawable(new android.graphics.drawable.InsetDrawable(line, dp(18), 0, 0, 0));
        card.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(dp(16), 0, dp(16), 0);
        parent.addView(card, params);
        return card;
    }

    private LinearLayout row(LinearLayout card) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(54));
        row.setPadding(dp(18), dp(11), dp(16), dp(11));
        row.setClipToPadding(false);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(palette.pressed), null,
                new ColorDrawable(0xFFFFFFFF)));
        row.setClickable(true);
        row.setFocusable(true);
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private LinearLayout texts(LinearLayout row, String title, String description) {
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextColor(palette.textPrimary);
        titleView.setTextSize(16);
        titleView.setTypeface(Fonts.semibold(this));
        texts.addView(titleView);
        if (description != null) {
            TextView descriptionView = new TextView(this);
            descriptionView.setText(description);
            descriptionView.setTextColor(palette.textSecondary);
            descriptionView.setTextSize(13.5f);
            descriptionView.setLineSpacing(0, 1.08f);
            descriptionView.setTypeface(Fonts.regular(this));
            descriptionView.setPadding(0, dp(2), 0, 0);
            texts.addView(descriptionView);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        return texts;
    }

    private void navigation(LinearLayout card, String title, String value,
                            View.OnClickListener click) {
        LinearLayout row = row(card);
        texts(row, title, null);
        TextView end = new TextView(this);
        end.setTextColor(palette.textSecondary);
        end.setTextSize(16);
        end.setTypeface(Fonts.regular(this));
        end.setSingleLine(true);
        end.setEllipsize(TextUtils.TruncateAt.END);
        end.setMaxWidth(dp(180));
        if (value != null) end.setText(value);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(-2, -2);
        valueParams.setMarginStart(dp(12));
        row.addView(end, valueParams);
        if (click != null) {
            ImageView chevron = new ImageView(this);
            chevron.setImageDrawable(new Glyph(Glyph.Kind.CHEVRON, palette.chevron, dp(20)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(20), dp(20));
            params.setMarginStart(dp(4));
            row.addView(chevron, params);
            row.setOnClickListener(click);
        } else {
            row.setClickable(false);
            row.setBackground(null);
        }
    }

    /** Icon thật của app đích ở đầu hàng; chưa cài thì dùng glyph dự phòng. */
    private void leadingIcon(LinearLayout row, Target target) {
        ImageView icon = new ImageView(this);
        Drawable appIcon = null;
        for (String pkg : target.packages) {
            try {
                appIcon = getPackageManager().getApplicationIcon(pkg);
                break;
            } catch (Throwable ignored) {
            }
        }
        if (appIcon != null) {
            icon.setImageDrawable(appIcon);
        } else {
            icon.setImageDrawable(new Glyph(target.fallbackIcon, palette.textSecondary, dp(22)));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(28), dp(28));
        params.setMarginEnd(dp(14));
        row.addView(icon, params);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private static int blend(int from, int to, float amount) {
        int a = (int) (((from >>> 24) & 255) + (((to >>> 24) & 255) - ((from >>> 24) & 255)) * amount);
        int r = (int) (((from >> 16) & 255) + (((to >> 16) & 255) - ((from >> 16) & 255)) * amount);
        int g = (int) (((from >> 8) & 255) + (((to >> 8) & 255) - ((from >> 8) & 255)) * amount);
        int b = (int) ((from & 255) + ((to & 255) - (from & 255)) * amount);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    /** Trang cuộn với tiêu đề lớn thu gọn và toolbar, như Page của bản gốc. */
    private final class Page {
        final FrameLayout root = new FrameLayout(AppPatcherMainActivity.this);
        final LinearLayout content = new LinearLayout(AppPatcherMainActivity.this);
        private final ScrollView scroll = new ScrollView(AppPatcherMainActivity.this);
        private final FrameLayout toolbar = new FrameLayout(AppPatcherMainActivity.this);

        Page(String title, boolean rootPage) {
            root.setBackgroundColor(palette.background);
            root.setClickable(true);
            content.setOrientation(LinearLayout.VERTICAL);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
            scroll.setClipToPadding(false);
            scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
            root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

            ColorDrawable toolbarFill = new ColorDrawable(palette.background);
            toolbarFill.setAlpha(0);
            toolbar.setBackground(toolbarFill);
            ImageView back = new ImageView(AppPatcherMainActivity.this);
            back.setImageDrawable(new Glyph(Glyph.Kind.BACK, palette.textPrimary, dp(24)));
            back.setScaleType(ImageView.ScaleType.CENTER);
            back.setContentDescription("Quay lại");
            back.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(palette.pressed), null, null));
            back.setOnClickListener(view -> {
                if (pages.size() > 1) pop();
                else finish();
            });
            FrameLayout.LayoutParams backParams = new FrameLayout.LayoutParams(
                    dp(48), dp(48), Gravity.START | Gravity.BOTTOM);
            backParams.setMarginStart(dp(4));
            backParams.bottomMargin = dp(4);
            toolbar.addView(back, backParams);
            TextView small = new TextView(AppPatcherMainActivity.this);
            small.setText(title);
            small.setTextColor(palette.textPrimary);
            small.setTextSize(18);
            small.setTypeface(Fonts.bold(AppPatcherMainActivity.this));
            small.setSingleLine(true);
            small.setEllipsize(TextUtils.TruncateAt.END);
            small.setGravity(Gravity.CENTER_VERTICAL);
            FrameLayout.LayoutParams smallParams = new FrameLayout.LayoutParams(
                    -1, dp(56), Gravity.BOTTOM);
            smallParams.setMarginStart(dp(60));
            smallParams.setMarginEnd(dp(16));
            toolbar.addView(small, smallParams);
            root.addView(toolbar, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

            View large = null;
            if (rootPage) {
                TextView heading = new TextView(AppPatcherMainActivity.this);
                heading.setText(title);
                heading.setTextColor(palette.textPrimary);
                heading.setTextSize(32);
                heading.setLetterSpacing(-0.025f);
                heading.setTypeface(Fonts.bold(AppPatcherMainActivity.this));
                heading.setPadding(dp(24), dp(8), dp(24), dp(14));
                content.addView(heading);
                large = heading;
                small.setAlpha(0f);
            }
            View largeTitle = large;
            scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
                toolbarFill.setAlpha(Math.round(255 * Math.min(1f, y / (float) dp(20))));
                if (largeTitle == null) return;
                float fade = Math.max(0f, Math.min(1f,
                        (y - largeTitle.getHeight() * 0.5f) / (largeTitle.getHeight() * 0.4f)));
                small.setAlpha(fade);
            });
            root.setTag(R_ID_INSETS, (Insettable) (top, bottom) -> {
                toolbar.setPadding(0, top, 0, 0);
                toolbar.getLayoutParams().height = top + dp(56);
                toolbar.requestLayout();
                scroll.setPadding(0, top + dp(56), 0, bottom + dp(96));
            });
        }

        LinearLayout card() {
            return AppPatcherMainActivity.this.card(content);
        }

        void footer(String text) {
            TextView footer = new TextView(AppPatcherMainActivity.this);
            footer.setText(text);
            footer.setTextColor(palette.textTertiary);
            footer.setTextSize(13);
            footer.setTypeface(Fonts.regular(AppPatcherMainActivity.this));
            footer.setPadding(dp(24), dp(8), dp(24), 0);
            content.addView(footer);
        }
    }
}
