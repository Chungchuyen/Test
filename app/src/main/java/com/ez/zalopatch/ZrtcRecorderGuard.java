package com.ez.zalopatch;

/** Initializes the inspected native recorder before ZRTC publishes it to either audio thread. */
public final class ZrtcRecorderGuard {
    private static volatile boolean loaded;
    private static String loadError;

    private ZrtcRecorderGuard() { }

    public static synchronized void load() {
        if (loaded || loadError != null) return;
        try {
            System.loadLibrary("zalo_recorder_guard");
            loaded = true;
        } catch (LinkageError error) {
            loadError = error.getClass().getSimpleName();
        }
    }

    public static synchronized boolean loaded() { return loaded; }

    public static synchronized int status() {
        load();
        return loaded ? nativePrepare() : -2;
    }

    public static synchronized String errorForState(int state) {
        return errorForState(state, loadError);
    }

    static String errorForState(int state, String failure) {
        switch (state) {
            case 1:
            case 2:
                return null;
            case -2:
                return "Recorder guard load failed: " + failure;
            case 0:
                return "Thư viện native ZRTC chưa được nạp";
            case -3:
                return "Không tìm thấy biểu tượng ZRTC FileRecorderImpl";
            case -4:
                return "Bố cục ZRTC FileRecorderImpl không được bộ gác ghi âm hỗ trợ";
            default:
                return "Bộ ghi âm native đã kiểm tra cần bộ gác khởi tạo";
        }
    }

    public static synchronized String prepare() {
        return errorForState(status(), loadError);
    }

    public static int constructions() { return loaded ? nativeConstructions() : 0; }
    private static native int nativePrepare();
    private static native int nativeConstructions();
}
