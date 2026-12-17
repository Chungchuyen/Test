# App Patcher

Một module LSPosed duy nhất để vá **Facebook, TikTok, Zalo và Telegram**:
chặn quảng cáo, tải media, quyền riêng tư và nhiều tuỳ chọn khác.
Giao diện thống nhất, chỉ tiếng Việt.

## Nguồn gộp

| App | Module gốc | Phiên bản gộp | Giấy phép |
|---|---|---|---|
| Facebook | [Loukious/FacebookAppAdsRemover](https://github.com/Loukious/FacebookAppAdsRemover) | 1.27 | Không có file LICENSE trong repo gốc |
| TikTok | [hik0w/TiktokPatchXposed](https://github.com/hik0w/TiktokPatchXposed) | 4.5.0 | MIT (`LICENSE-TIKTOK.txt`) |
| Zalo | [amarinne/zalo-patch](https://github.com/amarinne/zalo-patch) | 0.6.1 | MIT (`LICENSE-ZALO.txt`) |
| Telegram | [bardelyne/TelegramTweaks](https://github.com/bardelyne/TelegramTweaks) | 0.9.0 | GPL-3.0 (`LICENSE`) |

Vì phần Telegram dùng GPL-3.0, toàn bộ App Patcher phát hành theo GPL-3.0.
DexKit (LGPL-3.0) đóng gói nguyên bản, xem `app/src/main/assets/dexkit-notices.txt`.

## Cài đặt

1. Cài APK App Patcher.
2. **Gỡ hoặc tắt các module riêng cũ** (Facebook App Ads Remover, TiktokPatchXposed,
   Zalo Patch, Telegram Tweaks) để tránh hai bản cùng vá một app.
3. Mở LSPosed, bật **App Patcher**, tick phạm vi:
   - Facebook (`com.facebook.katana`)
   - TikTok (`com.zhiliaoapp.musically`, và/hoặc `com.ss.android.ugc.trill`)
   - Zalo (`com.zing.zalo`)
   - Telegram (`org.telegram.messenger`, và/hoặc bản web/beta)
4. Khởi động lại máy (hoặc buộc dừng từng app đích rồi mở lại).
5. Mở App Patcher, bấm vào từng app để chỉnh cài đặt.
   Riêng TikTok, cài đặt mở ngay trong TikTok.

Yêu cầu: Android 10 trở lên, root, LSPosed/Vector hỗ trợ libxposed API 102, máy arm64.

Lưu ý:

- Cài đặt TikTok cũ được giữ nguyên vì nằm trong dữ liệu của TikTok.
  Cài đặt Facebook/Zalo/Telegram của module riêng cũ không tự chuyển sang.
- Sau mỗi lần cập nhật App Patcher, mở app một lần rồi khởi động lại Zalo
  để cấu hình Zalo được phát lại.
- Tính năng lọc thông báo quảng cáo Zalo cần cấp quyền truy cập thông báo
  cho App Patcher trong Cài đặt hệ thống.

## Build

Đẩy code lên nhánh `main` trên GitHub là tự build và tự ra Release
theo `versionName` trong `app/build.gradle.kts` (xem `.github/workflows/build.yml`).

Build được tối ưu cho nhanh: không lint, không minify/R8, chỉ arm64,
cache Gradle giữa các lần build, dùng SDK/NDK/CMake có sẵn trên runner.

Build thủ công:

```shell
./gradlew assembleRelease
```

APK nằm ở `app/build/outputs/apk/release/`.
