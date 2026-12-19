package com.apppatcher.module;

import com.kinginu.pixelmask.PhotosModule;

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
                + "chất lượng gốc không tính dung lượng Google. Đổi xong khởi "
                + "động lại Google Photos.";
    }
    @Override protected String footer() {
        return "Dựa trên PixelMask (kinginu, MIT). Google quyết định quyền lợi "
                + "phía máy chủ nên sao lưu không giới hạn có thể bị chấm dứt "
                + "bất cứ lúc nào. Tick phạm vi Google Photos trong LSPosed rồi "
                + "buộc dừng Google Photos mở lại, vào Cài đặt sao lưu kiểm tra.";
    }
}
