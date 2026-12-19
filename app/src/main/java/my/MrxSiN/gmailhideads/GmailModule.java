/*
 * Phần Gmail dựa trên Gmail Hide Ads của MrxSiN
 * (https://github.com/MrxSiN/GmailHideAds), giấy phép GPL-3.0; xem
 * LICENSE-GmailHideAds.txt ở thư mục gốc project. Bản gốc chạy libxposed
 * API 102 với lõi chính sách Brainfuck biên dịch native + DexKit dò lớp;
 * bản gộp giữ nguyên quy tắc nhận diện và cách thu gọn dòng quảng cáo của
 * bản gốc nhưng viết bằng Java thuần (không mang lõi native Brainfuck,
 * không hot reload) để không động hạ tầng build native chung của
 * AppPatcher. Cài đặt đọc từ remote preferences gmail_settings.
 *
 * Quy tắc gốc: một view là dòng quảng cáo khi lớp của nó hoặc lớp cha nằm
 * dưới com.google.android.gm.ads. hoặc
 * com.google.android.apps.gmail.libraries.ads. và tên lớp kết thúc bằng
 * AdTeaserItemView (Gmail giữ nguyên tên các lớp này vì layout XML nêu
 * tên lớp gốc). Dòng quảng cáo bị thu gọn trước khi đo: chiều cao 0 +
 * GONE, thu gọn lại khi gắn vào cửa sổ vì Gmail gán lại visibility khi
 * bind.
 */
package my.MrxSiN.gmailhideads;

import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.libxposed.api.XposedModule;

/** Entry Gmail của AppPatcher: xóa dòng quảng cáo tài trợ trong tab
 *  Quảng cáo/Mạng xã hội của Gmail. */
public final class GmailModule extends XposedModule {
    public static final String TARGET = "com.google.android.gm";
    public static final String GROUP = "gmail_settings";
    public static final String KEY_ENABLED = "gmail_hide_ads";

    private static final String[] ADS_PREFIXES = {
            "com.google.android.gm.ads.",
            "com.google.android.apps.gmail.libraries.ads."};
    // Sáu lớp dòng quảng cáo đã biết của bản gốc (Gmail 2026.08/2026.11),
    // thử hook onFinishInflate trực tiếp; lớp nào không có thì bỏ qua,
    // lớp addView dự phòng vẫn bắt được mọi dòng theo quy tắc tên lớp.
    private static final String[] KNOWN_ROWS = {
            "BasicAdTeaserItemView", "VideoAdTeaserItemView",
            "ImageCarouselAdTeaserItemView", "RichButtonChipAdTeaserItemView",
            "AppInstallButtonChipAdTeaserItemView", "EuSingleImageAdTeaserItemView"};
    private static final String[] ROW_PACKAGES = {
            "com.google.android.gm.ads.adteaser.",
            "com.google.android.apps.gmail.libraries.ads.adteaser."};

    private static final Map<Class<?>, Boolean> CACHE = new ConcurrentHashMap<>();
    private static final View.OnAttachStateChangeListener RECOLLAPSE =
            new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View row) {
                    collapse(row, row.getLayoutParams());
                }
                @Override public void onViewDetachedFromWindow(View row) {
                }
            };

    private String processName;

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        processName = param.getProcessName();
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        if (!param.isFirstPackage()) return;
        if (!TARGET.equals(param.getPackageName())) return;
        if (!TARGET.equals(processName)) return;
        if (!enabled()) return;
        installInflate(param.getClassLoader());
        installAddView();
    }

    private boolean enabled() {
        try {
            SharedPreferences prefs = getRemotePreferences(GROUP);
            return prefs == null || prefs.getBoolean(KEY_ENABLED, true);
        } catch (Throwable failure) {
            return true;
        }
    }

    private void installInflate(ClassLoader loader) {
        for (String pkg : ROW_PACKAGES) {
            for (String name : KNOWN_ROWS) {
                try {
                    Class<?> row = Class.forName(pkg + name, false, loader);
                    Method inflate = row.getDeclaredMethod("onFinishInflate");
                    hook(inflate).intercept(chain -> {
                        Object result = chain.proceed();
                        Object target = chain.getThisObject();
                        if (target instanceof View && isAd((View) target)) {
                            View view = (View) target;
                            collapse(view, view.getLayoutParams());
                            view.addOnAttachStateChangeListener(RECOLLAPSE);
                        }
                        return result;
                    });
                } catch (Throwable ignored) {
                    // Lớp không tồn tại ở bản Gmail này; addView dự phòng.
                }
            }
        }
    }

    private void installAddView() {
        try {
            Method addView = ViewGroup.class.getDeclaredMethod(
                    "addView", View.class, int.class, ViewGroup.LayoutParams.class);
            // Các overload addView ngắn đủ nhỏ để ART inline; deoptimize
            // như bản gốc để hook không bị caller đã biên dịch bỏ qua.
            try {
                deoptimize(addView);
            } catch (Throwable ignored) {
            }
            hook(addView).intercept(chain -> {
                try {
                    if (chain.getArgs().size() >= 3
                            && chain.getArgs().get(0) instanceof View
                            && isAd((View) chain.getArgs().get(0))) {
                        View child = (View) chain.getArgs().get(0);
                        Object params = chain.getArgs().get(2);
                        collapse(child, params instanceof ViewGroup.LayoutParams
                                ? (ViewGroup.LayoutParams) params
                                : child.getLayoutParams());
                    }
                } catch (Throwable ignored) {
                    // Fail-open: lỗi module không được chặn addView gốc.
                }
                return chain.proceed();
            });
        } catch (Throwable failure) {
            log(4, "AppPatcher Gmail", "addView hook failed", failure);
        }
    }

    static boolean isAd(View candidate) {
        return candidate != null && isAdType(candidate.getClass());
    }

    static boolean isAdType(Class<?> type) {
        Boolean cached = CACHE.get(type);
        if (cached != null) return cached;
        boolean result = false;
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            String name = current.getName();
            if (!name.endsWith("AdTeaserItemView")) continue;
            for (String prefix : ADS_PREFIXES) {
                if (name.startsWith(prefix)) {
                    result = true;
                    break;
                }
            }
            if (result) break;
        }
        Boolean existing = CACHE.putIfAbsent(type, result);
        return existing == null ? result : existing;
    }

    private static void collapse(View row, ViewGroup.LayoutParams params) {
        if (params != null && params.height != 0) params.height = 0;
        if (row.getVisibility() != View.GONE) row.setVisibility(View.GONE);
    }
}
