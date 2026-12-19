package com.kinginu.pixelmask;

import java.lang.reflect.Field;

/**
 * Lớp đệm gọn đúng cơ chế PixelMask gốc dùng: bản gốc gọi
 * {@code XposedHelpers.findClass("android.os.Build", appClassLoader)} rồi
 * {@code XposedHelpers.setStaticObjectField(buildClass, key, value)} cho
 * từng prop, dựa vào framework Xposed/LSPosed gỡ cờ final ở tầng native
 * khi ghi trường static final. AppPatcher chạy libxposed 102 nên không có
 * sẵn XposedHelpers của API 82; lớp này nằm gọn trong module Photos
 * (không sửa lớp đệm chung của Messenger, không kéo YukiHookAPI) và giữ
 * nguyên đúng hai thao tác của gốc: tìm lớp, setAccessible, ghi trường.
 * Nếu framework trên máy không gỡ final (Android 17/ColorOS), ghi sẽ ném
 * IllegalAccessException và PhotosModule mới dùng JNI dự phòng.
 */
final class XposedHelpers {
    private XposedHelpers() {}

    static Class<?> findClass(String className, ClassLoader classLoader)
            throws ClassNotFoundException {
        return Class.forName(className, false, classLoader);
    }

    static void setStaticObjectField(Class<?> clazz, String fieldName, Object value)
            throws NoSuchFieldException, IllegalAccessException {
        Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(null, value);
    }
}
