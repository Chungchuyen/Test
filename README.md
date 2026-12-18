# AppPatcher

Một module LSPosed duy nhất để vá **Facebook, TikTok và Zalo**: chặn quảng
cáo, tải media, quyền riêng tư và nhiều tuỳ chọn khác. Chỉ tiếng Việt.

Giao diện lấy **app TikTok Patch gốc làm nền**: mở AppPatcher là vào màn hình
chính đúng cấu trúc/phong cách giao diện cài đặt gốc của TikTok Patch (tiêu đề
lớn thu gọn, dòng trạng thái, thẻ bo 16dp, bảng màu đơn sắc), từ đó vào cài
đặt Facebook, TikTok và Zalo. Cài đặt TikTok vẫn mở ngay trong TikTok như bản
gốc và giữ nguyên cài đặt cũ; màn hình Facebook/Zalo dùng cùng bảng màu đơn
sắc đó.

## Nguồn gộp

| App | Module gốc | Phiên bản gộp | Giấy phép |
|---|---|---|---|
| Facebook | [Loukious/FacebookAppAdsRemover](https://github.com/Loukious/FacebookAppAdsRemover) | 1.27 | Không có file LICENSE trong repo gốc |
| TikTok | [hik0w/TiktokPatchXposed](https://github.com/hik0w/TiktokPatchXposed) | 4.5.0 | MIT (`LICENSE-TIKTOK.txt`) |
| Zalo | [amarinne/zalo-patch](https://github.com/amarinne/zalo-patch) | 0.6.1 | MIT (`LICENSE-ZALO.txt`) |

DexKit (LGPL-3.0) đóng gói nguyên bản, xem `app/src/main/assets/dexkit-notices.txt`.
File `LICENSE` (GPL-3.0) giữ nguyên từ bản gộp trước.

Phần chặn quảng cáo Facebook giữ đúng cơ chế của app gốc (discovery/DexKit,
cache, mặc định công tắc từng bề mặt Feed/Stories/Reels/Marketplace/game).
Cache dò hook không bị xoá khi tăng phiên bản AppPatcher; chỉ quét lại khi
Facebook cập nhật hoặc khi `CACHE_SCHEMA`/`BANNER_SCHEMA` đổi.

## Cài đặt

1. Cài APK AppPatcher.
2. **Gỡ hoặc tắt các module riêng cũ** (Facebook App Ads Remover,
   TiktokPatchXposed, Zalo Patch) để tránh hai bản cùng vá một app.
3. Mở LSPosed, bật **AppPatcher**, tick phạm vi:
   - Facebook (`com.facebook.katana`)
   - TikTok (`com.zhiliaoapp.musically`, và/hoặc `com.ss.android.ugc.trill`)
   - Zalo (`com.zing.zalo`)
4. Khởi động lại máy (hoặc buộc dừng từng app đích rồi mở lại).
5. Mở AppPatcher, bấm vào từng app để chỉnh cài đặt.
   Riêng TikTok, cài đặt mở ngay trong TikTok.

Yêu cầu: Android 10 trở lên, root, LSPosed/Vector hỗ trợ libxposed API 102, máy arm64.

Lưu ý:

- Cài đặt TikTok cũ được giữ nguyên vì nằm trong dữ liệu của TikTok.
  Cài đặt Facebook/Zalo của module riêng cũ không tự chuyển sang.
- Lần đầu mở Facebook sau khi cài (hoặc sau khi Facebook cập nhật), module
  cần vài phút quét DexKit để tìm điểm chặn quảng cáo; trong lúc quét quảng
  cáo có thể vẫn hiện và chưa có nút tải video. Hãy để Facebook mở yên
  3–5 phút, không buộc dừng giữa chừng, rồi kiểm tra lại.
- Sau mỗi lần cập nhật AppPatcher, mở app một lần rồi khởi động lại Zalo
  để cấu hình Zalo được phát lại.
- Tính năng lọc thông báo quảng cáo Zalo cần cấp quyền truy cập thông báo
  cho AppPatcher trong Cài đặt hệ thống.
- Báo cáo chẩn đoán Zalo (mục Developer) gửi lên máy chủ của tác giả gốc
  khi người dùng bấm gửi, như bản gốc. Tự cập nhật của Zalo Patch gốc không
  còn: cập nhật AppPatcher qua Release của repo này.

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
