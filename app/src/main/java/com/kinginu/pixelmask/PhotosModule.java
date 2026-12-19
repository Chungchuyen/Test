/*
 * Phần Google Photos dựa trên PixelMask của kinginu
 * (https://github.com/kinginu/PixelMask), giấy phép MIT; xem
 * LICENSE-PixelMask.txt ở thư mục gốc project. Bản gốc dùng YukiHookAPI trên
 * Xposed API 82; bản gộp viết lại lõi hook bằng libxposed API 102 của
 * AppPatcher, giữ nguyên hồ sơ thiết bị Pixel (2016) mặc định của bản gốc —
 * mức cho sao lưu chất lượng gốc không giới hạn — cùng danh sách cờ tính
 * năng PIXEL_2016 bật / các đời sau tắt. Cài đặt đọc từ remote preferences
 * photos_settings thay cho prefs của bản gốc; không mang giao diện, trình
 * cập nhật hay báo cáo hook của bản gốc.
 *
 * v1.2.7: bản gộp v1.2.6 chỉ cài ở tiến trình chính của Photos và ghi
 * Build.* muộn bằng reflection đơn lẻ — tiến trình sao lưu phụ không được
 * giả lập và ghi static final có thể thất bại im lặng trên Android mới
 * (bản gốc ghi qua XposedHelpers, framework gỡ final ở tầng native, và
 * loadApp không lọc tiến trình). Nay: cài ở mọi tiến trình của Photos,
 * giả lập ngay từ onModuleLoaded, ghi Build.* bằng nhiều lớp dự phòng,
 * chặn thêm SystemProperties + danh sách tính năng hệ thống, và báo cáo
 * chẩn đoán về màn hình Google Photos để xác minh hook có ăn thật không.
 */
package com.kinginu.pixelmask;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.FeatureInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import com.apppatcher.module.ModuleNativeLoader;

import io.github.libxposed.api.XposedModule;

/** Entry Google Photos của AppPatcher: giả lập Pixel (2016) trong mọi tiến
 *  trình Google Photos để mở sao lưu chất lượng gốc không giới hạn. Google
 *  quyết định phía máy chủ nên quyền lợi có thể bị chấm dứt bất cứ lúc nào;
 *  chỉ ảnh sao lưu mới mới được miễn dung lượng, ảnh cũ đã tính vẫn giữ. */
public final class PhotosModule extends XposedModule {
    public static final String TARGET = "com.google.android.apps.photos";
    public static final String GROUP = "photos_settings";
    public static final String KEY_ENABLED = "photos_pixel_spoof";
    public static final Uri DIAG_URI =
            Uri.parse("content://com.apppatcher.module.photos");

    // Hồ sơ Pixel (sailfish) mặc định của PixelMask gốc.
    private static final String[][] PROPS = {
            {"BRAND", "google"},
            {"MANUFACTURER", "Google"},
            {"DEVICE", "sailfish"},
            {"PRODUCT", "sailfish"},
            {"MODEL", "Pixel"},
            {"FINGERPRINT",
                    "google/sailfish/sailfish:10/QP1A.191005.007.A3/5972272:user/release-keys"},
    };

    // Cùng hồ sơ ở tầng system property: Photos/GMS có thể đọc thẳng
    // ro.product.* thay vì Build.*.
    private static final Map<String, String> SYS_PROPS = new HashMap<>();
    static {
        SYS_PROPS.put("ro.product.brand", "google");
        SYS_PROPS.put("ro.product.manufacturer", "Google");
        SYS_PROPS.put("ro.product.device", "sailfish");
        SYS_PROPS.put("ro.product.name", "sailfish");
        SYS_PROPS.put("ro.product.model", "Pixel");
        SYS_PROPS.put("ro.build.fingerprint",
                "google/sailfish/sailfish:10/QP1A.191005.007.A3/5972272:user/release-keys");
        SYS_PROPS.put("ro.build.product", "sailfish");
    }

    // Cờ PIXEL_2016 của bản gốc: báo có mặt. Mọi cờ đời sau: báo vắng mặt,
    // đúng cách bản gốc suy ra từ mức tính năng của thiết bị đã chọn.
    private static final Set<String> FEATURES_ON = new HashSet<>(Arrays.asList(
            "com.google.android.apps.photos.NEXUS_PRELOAD",
            "com.google.android.apps.photos.nexus_preload",
            "com.google.android.feature.PIXEL_EXPERIENCE",
            "com.google.android.apps.photos.PIXEL_PRELOAD",
            "com.google.android.apps.photos.PIXEL_2016_PRELOAD"));
    private static final Set<String> FEATURES_OFF = new HashSet<>(Arrays.asList(
            "com.google.android.feature.PIXEL_2017_EXPERIENCE",
            "com.google.android.apps.photos.PIXEL_2017_PRELOAD",
            "com.google.android.feature.PIXEL_2018_EXPERIENCE",
            "com.google.android.apps.photos.PIXEL_2018_PRELOAD",
            "com.google.android.feature.PIXEL_2019_MIDYEAR_EXPERIENCE",
            "com.google.android.feature.PIXEL_2019_EXPERIENCE",
            "com.google.android.apps.photos.PIXEL_2019_PRELOAD",
            "com.google.android.feature.PIXEL_2020_MIDYEAR_EXPERIENCE",
            "com.google.android.feature.PIXEL_2020_EXPERIENCE",
            "com.google.android.feature.PIXEL_2021_MIDYEAR_EXPERIENCE",
            "com.google.android.feature.PIXEL_2021_EXPERIENCE",
            "com.google.android.feature.PIXEL_2022_MIDYEAR_EXPERIENCE",
            "com.google.android.feature.PIXEL_2022_EXPERIENCE",
            "com.google.android.feature.PIXEL_2023_MIDYEAR_EXPERIENCE",
            "com.google.android.feature.PIXEL_2023_EXPERIENCE",
            "com.google.android.feature.PIXEL_2024_MIDYEAR_EXPERIENCE",
            "com.google.android.feature.PIXEL_2024_EXPERIENCE",
            "com.google.android.feature.PIXEL_2025_MIDYEAR_EXPERIENCE",
            "com.google.android.feature.PIXEL_2025_EXPERIENCE"));

    private String processName;
    private boolean installed;
    private int buildOk;
    private String buildDetail = "";
    private boolean featureHookOk;
    private final AtomicInteger featureTrue = new AtomicInteger();
    private final AtomicInteger featureFalse = new AtomicInteger();

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        processName = param.getProcessName();
        // Giả lập càng sớm càng tốt, trước khi Photos đọc/cache thông tin
        // thiết bị; onPackageReady là cơ hội thứ hai nếu lúc này chưa được.
        install();
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        if (!TARGET.equals(param.getPackageName())) return;
        install();
    }

    private boolean isPhotosProcess() {
        return processName != null
                && (TARGET.equals(processName) || processName.startsWith(TARGET + ":"));
    }

    private synchronized void install() {
        if (installed || !isPhotosProcess() || !enabled()) return;
        installed = true;
        buildOk = spoofBuildProps();
        featureHookOk = hookHasSystemFeature();
        hookSystemProperties();
        hookApplicationReport();
        log(4, "AppPatcher Photos", "installed in " + processName
                + " build=" + buildOk + "/" + PROPS.length
                + " featureHook=" + featureHookOk
                + " MODEL=" + Build.MODEL);
    }

    private boolean enabled() {
        try {
            SharedPreferences prefs = getRemotePreferences(GROUP);
            return prefs == null || prefs.getBoolean(KEY_ENABLED, true);
        } catch (Throwable failure) {
            return true;
        }
    }

    private static native int nativeSpoofBuild(String[] names, String[] values);

    /** Ghi Build.* static final: JNI trước (Android 17 chặn reflection),
     *  rồi các lớp Java dự phòng. Trả số trường đọc lại đúng giá trị. */
    private int spoofBuildProps() {
        StringBuilder detail = new StringBuilder();
        // Lớp gốc PixelMask: XposedHelpers.setStaticObjectField từng prop,
        // đúng thứ tự/hồ sơ của bản gốc, framework gỡ final ở tầng native.
        try {
            Class<?> buildClass = XposedHelpers.findClass(
                    "android.os.Build", PhotosModule.class.getClassLoader());
            int originalOk = 0;
            String originalError = null;
            for (String[] prop : PROPS) {
                try {
                    XposedHelpers.setStaticObjectField(buildClass, prop[0], prop[1]);
                    Field field = Build.class.getField(prop[0]);
                    if (valueSeen(field, prop[1])) originalOk++;
                } catch (Throwable failure) {
                    if (originalError == null) {
                        originalError = failure.getClass().getSimpleName();
                    }
                }
            }
            detail.append("Gốc XposedHelpers:").append(originalOk)
                    .append('/').append(PROPS.length);
            if (originalError != null) detail.append('(').append(originalError).append(')');
            if (originalOk == PROPS.length) {
                buildDetail = detail.toString();
                return originalOk;
            }
            detail.append(' ');
        } catch (Throwable failure) {
            detail.append("Gốc XposedHelpers:")
                    .append(failure.getClass().getSimpleName()).append(' ');
        }
        // Lớp JNI: SetStaticObjectField không qua kiểm tra final của
        // reflection; thư viện chỉ nạp trong tiến trình Photos.
        try {
            ModuleNativeLoader.Result loaded =
                    ModuleNativeLoader.load("photos_build", null, null, null);
            if (loaded.ok) {
                String[] names = new String[PROPS.length];
                String[] values = new String[PROPS.length];
                for (int i = 0; i < PROPS.length; i++) {
                    names[i] = PROPS[i][0];
                    values[i] = PROPS[i][1];
                }
                int jniOk = nativeSpoofBuild(names, values);
                detail.append("JNI:").append(jniOk).append('/').append(PROPS.length);
                if (jniOk == PROPS.length) {
                    buildDetail = detail.toString();
                    return jniOk;
                }
            } else {
                detail.append("JNI nạp lỗi:").append(loaded.method);
            }
        } catch (Throwable failure) {
            detail.append("JNI:").append(failure.getClass().getSimpleName());
        }
        int ok = 0;
        for (String[] prop : PROPS) {
            try {
                Field field = Build.class.getField(prop[0]);
                if (valueSeen(field, prop[1])) { ok++; continue; }
                StringBuilder layer = new StringBuilder();
                if (writeStatic(field, prop[1], layer)) ok++;
                else if ("MODEL".equals(prop[0])) {
                    detail.append(" Java MODEL[").append(layer).append(']');
                }
            } catch (Throwable failure) {
                if ("MODEL".equals(prop[0])) {
                    detail.append(" Java MODEL:")
                            .append(failure.getClass().getSimpleName());
                }
            }
        }
        buildDetail = detail.toString();
        return ok;
    }

    private static boolean valueSeen(Field field, String value) {
        try {
            field.setAccessible(true);
            return value.equals(field.get(null));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean writeStatic(Field field, String value, StringBuilder detail) {
        // Lớp 1: gỡ FINAL khỏi accessFlags rồi ghi reflection.
        try {
            field.setAccessible(true);
            removeFinal(field);
            field.set(null, value);
            if (value.equals(field.get(null))) return true;
            detail.append("accessFlags:không ăn");
        } catch (Throwable failure) {
            detail.append("accessFlags:")
                    .append(failure.getClass().getSimpleName());
        }
        // Lớp 2: VarHandle qua private lookup.
        try {
            Class<?> lookupClass = Class.forName("java.lang.invoke.MethodHandles$Lookup");
            Object lookup = Class.forName("java.lang.invoke.MethodHandles")
                    .getMethod("privateLookupIn", Class.class, lookupClass)
                    .invoke(null, Build.class,
                            Class.forName("java.lang.invoke.MethodHandles")
                                    .getMethod("lookup").invoke(null));
            Object handle = lookupClass
                    .getMethod("findStaticVarHandle", Class.class, String.class, Class.class)
                    .invoke(lookup, Build.class, field.getName(), String.class);
            handle.getClass().getMethod("set", Object[].class)
                    .invoke(handle, (Object) new Object[]{value});
            field.setAccessible(true);
            if (value.equals(field.get(null))) return true;
            detail.append(" VarHandle:không ăn");
        } catch (Throwable failure) {
            detail.append(" VarHandle:")
                    .append(failure.getClass().getSimpleName());
        }
        // Lớp 3: Unsafe ghi thẳng bộ nhớ trường static.
        boolean unsafeOk = writeStaticUnsafe(field, value, detail);
        return unsafeOk;
    }

    private static void removeFinal(Field field) {
        for (String name : new String[]{"accessFlags", "modifiers"}) {
            try {
                Field flags = Field.class.getDeclaredField(name);
                flags.setAccessible(true);
                flags.setInt(field, field.getModifiers() & ~Modifier.FINAL);
                return;
            } catch (Throwable ignored) {
            }
        }
        // Dự phòng: ghi accessFlags bằng Unsafe theo offset của trường.
        try {
            Object unsafe = unsafe();
            if (unsafe == null) return;
            Field flags = Field.class.getDeclaredField("accessFlags");
            long offset = (Long) unsafe.getClass()
                    .getMethod("objectFieldOffset", Field.class).invoke(unsafe, flags);
            unsafe.getClass().getMethod("putInt", Object.class, long.class, int.class)
                    .invoke(unsafe, field, offset, field.getModifiers() & ~Modifier.FINAL);
        } catch (Throwable ignored) {
        }
    }

    private static Object unsafe() {
        for (String className : new String[]{"sun.misc.Unsafe", "jdk.internal.misc.Unsafe"}) {
            try {
                Class<?> unsafeClass = Class.forName(className);
                for (String fieldName : new String[]{"theUnsafe", "THE_UNSAFE"}) {
                    try {
                        Field theUnsafe = unsafeClass.getDeclaredField(fieldName);
                        theUnsafe.setAccessible(true);
                        Object unsafe = theUnsafe.get(null);
                        if (unsafe != null) return unsafe;
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean writeStaticUnsafe(Field field, String value,
                                             StringBuilder detail) {
        try {
            Object unsafe = unsafe();
            if (unsafe == null) {
                detail.append(" Unsafe:không lấy được");
                return false;
            }
            Object base = unsafe.getClass()
                    .getMethod("staticFieldBase", Field.class).invoke(unsafe, field);
            long offset = (Long) unsafe.getClass()
                    .getMethod("staticFieldOffset", Field.class).invoke(unsafe, field);
            unsafe.getClass()
                    .getMethod("putObject", Object.class, long.class, Object.class)
                    .invoke(unsafe, base, offset, value);
            field.setAccessible(true);
            boolean seen = value.equals(field.get(null));
            if (!seen) detail.append(" Unsafe:không ăn");
            return seen;
        } catch (Throwable failure) {
            detail.append(" Unsafe:")
                    .append(failure.getClass().getSimpleName());
            return false;
        }
    }

    private boolean hookHasSystemFeature() {
        boolean ok = false;
        try {
            Class<?> pmClass = Class.forName("android.app.ApplicationPackageManager");
            hookFeature(pmClass.getDeclaredMethod("hasSystemFeature", String.class));
            hookFeature(pmClass.getDeclaredMethod(
                    "hasSystemFeature", String.class, int.class));
            hookFeatureList(pmClass);
            ok = true;
        } catch (Throwable failure) {
            log(4, "AppPatcher Photos", "hasSystemFeature hook failed", failure);
        }
        return ok;
    }

    private void hookFeature(Method method) {
        hook(method).intercept(chain -> {
            Object arg = chain.getArgs().isEmpty() ? null : chain.getArgs().get(0);
            String feature = arg == null ? null : arg.toString();
            if (FEATURES_ON.contains(feature)) {
                featureTrue.incrementAndGet();
                return true;
            }
            if (FEATURES_OFF.contains(feature)) {
                featureFalse.incrementAndGet();
                return false;
            }
            return chain.proceed();
        });
    }

    /** Photos có thể liệt kê tính năng hệ thống thay vì hỏi từng cờ:
     *  danh sách trả về cũng phải khớp hồ sơ Pixel 2016. */
    private void hookFeatureList(Class<?> pmClass) {
        try {
            Method method = pmClass.getDeclaredMethod("getSystemAvailableFeatures");
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (!(result instanceof FeatureInfo[])) return result;
                List<FeatureInfo> kept = new ArrayList<>();
                Set<String> present = new HashSet<>();
                for (FeatureInfo info : (FeatureInfo[]) result) {
                    if (info == null || info.name == null) continue;
                    if (FEATURES_OFF.contains(info.name)) continue;
                    kept.add(info);
                    present.add(info.name);
                }
                for (String name : FEATURES_ON) {
                    if (present.contains(name)) continue;
                    FeatureInfo info = new FeatureInfo();
                    info.name = name;
                    kept.add(info);
                }
                return kept.toArray(new FeatureInfo[0]);
            });
        } catch (Throwable ignored) {
        }
    }

    private void hookSystemProperties() {
        try {
            Class<?> props = Class.forName("android.os.SystemProperties");
            hook(props.getDeclaredMethod("get", String.class)).intercept(chain -> {
                Object arg = chain.getArgs().isEmpty() ? null : chain.getArgs().get(0);
                String spoofed = arg == null ? null : SYS_PROPS.get(arg.toString());
                return spoofed != null ? spoofed : chain.proceed();
            });
            hook(props.getDeclaredMethod("get", String.class, String.class))
                    .intercept(chain -> {
                        Object arg = chain.getArgs().isEmpty()
                                ? null : chain.getArgs().get(0);
                        String spoofed = arg == null ? null : SYS_PROPS.get(arg.toString());
                        return spoofed != null ? spoofed : chain.proceed();
                    });
        } catch (Throwable failure) {
            log(4, "AppPatcher Photos", "SystemProperties hook failed", failure);
        }
    }

    /** Báo chẩn đoán về AppPatcher khi Photos mở, như HookReport của bản
     *  gốc: tiến trình, số trường Build ghi được, MODEL Photos thật sự
     *  thấy, số lần cờ tính năng được hỏi. */
    private void hookApplicationReport() {
        try {
            Method onCreate = Application.class.getDeclaredMethod("onCreate");
            hook(onCreate).intercept(chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof Application) {
                    Application app = (Application) target;
                    report(app);
                    new Handler(Looper.getMainLooper())
                            .postDelayed(() -> report(app), 20_000);
                }
                return result;
            });
        } catch (Throwable failure) {
            log(4, "AppPatcher Photos", "report hook failed", failure);
        }
    }

    private void report(Context context) {
        try {
            Bundle extras = new Bundle();
            extras.putString("process", processName);
            extras.putInt("buildOk", buildOk);
            extras.putInt("buildTotal", PROPS.length);
            extras.putString("buildDetail", buildDetail);
            extras.putBoolean("featureHook", featureHookOk);
            extras.putInt("featureTrue", featureTrue.get());
            extras.putInt("featureFalse", featureFalse.get());
            extras.putString("model", Build.MODEL);
            extras.putString("manufacturer", Build.MANUFACTURER);
            context.getContentResolver().call(DIAG_URI, "report", null, extras);
        } catch (Throwable ignored) {
        }
    }
}
