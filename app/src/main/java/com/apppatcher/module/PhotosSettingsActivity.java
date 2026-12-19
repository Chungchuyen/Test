package com.apppatcher.module;

import android.content.SharedPreferences;

import com.kinginu.pixelmask.PhotosModule;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Cài đặt Google Photos (PixelMask của kinginu, MIT). */
public final class PhotosSettingsActivity extends SimpleToggleSettingsActivity {
    @Override protected String title() { return "Google Photos"; }
    @Override protected String targetPackage() { return PhotosModule.TARGET; }
    @Override protected String targetName() { return "Google Photos"; }
    @Override protected String prefsGroup() { return PhotosModule.GROUP; }
    @Override protected String prefsKey() { return PhotosModule.KEY_ENABLED; }
    @Override protected String toggleName() {
        return "Sao lưu chất lượng gốc không giới hạn";
    }
    @Override protected String toggleDesc() {
        return "Giả lập Pixel đời đầu trong Google Photos để sao lưu ảnh/video "
                + "chất lượng gốc không tính dung lượng Google. Chỉ áp dụng "
                + "ảnh sao lưu MỚI; ảnh cũ đã tính dung lượng vẫn giữ nguyên. "
                + "Đổi xong khởi động lại Google Photos.";
    }
    @Override protected String footer() {
        return "Dựa trên PixelMask (kinginu, MIT). Google quyết định quyền lợi "
                + "phía máy chủ nên sao lưu không giới hạn có thể bị chấm dứt "
                + "bất cứ lúc nào. Tick phạm vi Google Photos trong LSPosed, "
                + "bấm Khởi động lại Google Photos, rồi vào ảnh đại diện → "
                + "Cài đặt Photos → Sao lưu: phải hiện dòng Pixel này sao lưu "
                + "không giới hạn miễn phí. Chưa hiện thì vào Cài đặt máy → "
                + "Ứng dụng → Google Photos → Bộ nhớ → Xóa bộ nhớ đệm, mở lại "
                + "Photos. Kiểm tra bằng một ảnh MỚI chụp/sao lưu sau đó: chi "
                + "tiết ảnh phải ghi mục này không chiếm dung lượng tài khoản."
                + diagnostics();
    }

    /** Chẩn đoán lần chạy Photos gần nhất do hook báo về. */
    private String diagnostics() {
        try {
            SharedPreferences prefs =
                    getSharedPreferences(PhotosDiagnosticsProvider.PREFS, 0);
            long updated = prefs.getLong("updated", 0);
            if (updated == 0) {
                return "\n\nChẩn đoán: chưa nhận được báo cáo từ Google Photos "
                        + "— tick phạm vi rồi khởi động lại Google Photos.";
            }
            String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    .format(new Date(updated));
            return "\n\nChẩn đoán hook (cập nhật " + time + "):"
                    + "\nTiến trình: " + prefs.getString("process", "?")
                    + "\nGiả lập Build: " + prefs.getInt("buildOk", 0) + "/"
                    + prefs.getInt("buildTotal", 0) + " trường"
                    + (prefs.getString("buildDetail", "").isEmpty() ? ""
                            : "\nLớp ghi Build: " + prefs.getString("buildDetail", ""))
                    + "\nPhotos thấy máy là: " + prefs.getString("manufacturer", "?")
                    + " " + prefs.getString("model", "?")
                    + "\nHook cờ tính năng: "
                    + (prefs.getBoolean("featureHook", false) ? "đã cài" : "CHƯA cài")
                    + " · cờ Pixel 2016 được hỏi: " + prefs.getInt("featureTrue", 0)
                    + " · cờ đời sau bị chặn: " + prefs.getInt("featureFalse", 0);
        } catch (Throwable failure) {
            return "";
        }
    }
}
