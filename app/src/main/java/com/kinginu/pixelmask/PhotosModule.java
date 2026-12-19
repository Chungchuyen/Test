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
 */
package com.kinginu.pixelmask;

import android.content.SharedPreferences;
import android.os.Build;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import io.github.libxposed.api.XposedModule;

/** Entry Google Photos của AppPatcher: giả lập Pixel (2016) trong tiến trình
 *  Google Photos để mở sao lưu chất lượng gốc không giới hạn. Google quyết
 *  định phía máy chủ nên quyền lợi có thể bị chấm dứt bất cứ lúc nào. */
public final class PhotosModule extends XposedModule {
    public static final String TARGET = "com.google.android.apps.photos";
    public static final String GROUP = "photos_settings";
    public static final String KEY_ENABLED = "photos_pixel_spoof";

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

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        processName = param.getProcessName();
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        if (!param.isFirstPackage()) return;
        if (!TARGET.equals(param.getPackageName())) return;
        if (!TARGET.equals(processName)) return;
        if (!enabled()) return;
        spoofBuildProps();
        hookHasSystemFeature(param.getClassLoader());
    }

    private boolean enabled() {
        try {
            SharedPreferences prefs = getRemotePreferences(GROUP);
            return prefs == null || prefs.getBoolean(KEY_ENABLED, true);
        } catch (Throwable failure) {
            return true;
        }
    }

    /** Build.* là static final; ghi bằng reflection gỡ final, dự phòng
     *  Unsafe. Lỗi từng trường không chặn các trường còn lại hay hook cờ. */
    private void spoofBuildProps() {
        for (String[] prop : PROPS) {
            try {
                Field field = Build.class.getField(prop[0]);
                if (!writeStatic(field, prop[1])) {
                    log(4, "AppPatcher Photos", "cannot spoof Build." + prop[0]);
                }
            } catch (Throwable failure) {
                log(4, "AppPatcher Photos", "cannot spoof Build." + prop[0], failure);
            }
        }
    }

    private static boolean writeStatic(Field field, String value) {
        try {
            field.setAccessible(true);
            try {
                Field accessFlags = Field.class.getDeclaredField("accessFlags");
                accessFlags.setAccessible(true);
                accessFlags.setInt(field, field.getModifiers() & ~Modifier.FINAL);
            } catch (Throwable ignored) {
                try {
                    Field modifiers = Field.class.getDeclaredField("modifiers");
                    modifiers.setAccessible(true);
                    modifiers.setInt(field, field.getModifiers() & ~Modifier.FINAL);
                } catch (Throwable ignoredAgain) {
                }
            }
            field.set(null, value);
            return value.equals(field.get(null));
        } catch (Throwable failure) {
            return writeStaticUnsafe(field, value);
        }
    }

    private static boolean writeStaticUnsafe(Field field, String value) {
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field theUnsafe = unsafeClass.getDeclaredField("theUnsafe");
            theUnsafe.setAccessible(true);
            Object unsafe = theUnsafe.get(null);
            Object base = unsafeClass.getMethod("staticFieldBase", Field.class)
                    .invoke(unsafe, field);
            long offset = (Long) unsafeClass.getMethod("staticFieldOffset", Field.class)
                    .invoke(unsafe, field);
            unsafeClass.getMethod("putObject", Object.class, long.class, Object.class)
                    .invoke(unsafe, base, offset, value);
            field.setAccessible(true);
            return value.equals(field.get(null));
        } catch (Throwable failure) {
            return false;
        }
    }

    private void hookHasSystemFeature(ClassLoader loader) {
        try {
            Class<?> pmClass = Class.forName(
                    "android.app.ApplicationPackageManager", false, loader);
            hookFeature(pmClass.getDeclaredMethod("hasSystemFeature", String.class));
            hookFeature(pmClass.getDeclaredMethod(
                    "hasSystemFeature", String.class, int.class));
        } catch (Throwable failure) {
            log(4, "AppPatcher Photos", "hasSystemFeature hook failed", failure);
        }
    }

    private void hookFeature(Method method) {
        hook(method).intercept(chain -> {
            Object arg = chain.getArgs().isEmpty() ? null : chain.getArgs().get(0);
            String feature = arg == null ? null : arg.toString();
            if (FEATURES_ON.contains(feature)) return true;
            if (FEATURES_OFF.contains(feature)) return false;
            return chain.proceed();
        });
    }
}
