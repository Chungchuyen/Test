# Quy tắc AppPatcher

- Mỗi lần sửa/gửi lại đều **tăng version** (`versionName` + `versionCode` trong
  `app/build.gradle.kts`), không giữ số cũ kể cả khi bản trước chưa build xong.
  Workflow GitHub tự ra Release theo `versionName`; tăng version là có Release mới.
- Thay version có mục tiêu: chỉ sửa đúng dòng `versionName`/`versionCode`,
  không thay chuỗi hàng loạt (tránh đổi nhầm version dependency).
- Tên app là **AppPatcher** (không dấu cách). Chỉ vá Facebook, TikTok và Zalo;
  phạm vi LSPosed đúng 4 gói: `com.facebook.katana`,
  `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, `com.zing.zalo`.
- Giao diện lấy **app TikTok Patch gốc làm nền**: màn hình chính
  `com.golda.patchertiktok.AppPatcherMainActivity` giữ cấu trúc/phong cách
  `ModSettingsActivity.mainPage()` gốc (tiêu đề lớn thu gọn, dòng trạng thái,
  thẻ bo 16dp, hàng 54dp) và bảng màu đơn sắc `Palette.settings` gốc; màn hình
  Facebook/Zalo dùng cùng bảng màu đó. Không quay lại hub Apple design.
  Giao diện chỉ tiếng Việt.
- Cài đặt TikTok vẫn mở trong TikTok như gốc, prefs nằm trong dữ liệu TikTok
  (giữ cài đặt cũ); không nhúng công tắc TikTok vào màn hình chính.
- Phần chặn quảng cáo Facebook làm đúng app gốc: không sửa lệch discovery/
  DexKit, `AdTargets`/`AdSurfacePolicy`, mặc định công tắc, thứ tự cài hook.
  Cache dò hook (`MethodCache`, banner, FeedGuard, Marketplace) **không khoá
  theo version AppPatcher** — chỉ theo version Facebook + schema; khi ngữ
  nghĩa resolver đổi thì bump `CACHE_SCHEMA`/`BANNER_SCHEMA`. Lệch khoá giữa
  các cache từng làm mất hook banner vĩnh viễn (sửa ở v1.0.6).
- Chẩn đoán Facebook phải trung thực (v1.0.7): trạng thái hook/mục tiêu ghi
  đúng kết quả quét thật (không ghi đè thành công giả), nhật ký lấy từ bộ
  đệm trong tiến trình (`L.snapshot`) qua sanitizer trước logcat. Quét chưa
  hoàn tất (không mục tiêu quảng cáo nào resolve được hoặc có lỗi truy vấn)
  thì **không ghi cache**; anchor quan trọng (bảng tin/nút tải) ghi "absent"
  phải kèm hạn thử lại (`absentRetryAt`, 6 giờ) để quét lại, không khoá
  vĩnh viễn. Lỗi quét/cài của từng guard là "retry", chỉ quét xong rỗng mới
  là "absent".
- Thư viện native của module (`libdexkit.so`, `libzalo_recorder_guard.so`)
  phải đóng gói **không nén** như hai module gốc:
  `packaging.jniLibs.useLegacyPackaging = false` + manifest
  `android:extractNativeLibs="false"`. Bật legacy packaging từng làm
  `System.loadLibrary("dexkit")` ném UnsatisfiedLinkError trong tiến trình
  Facebook (báo cáo v1.0.7) và discovery chết im lặng. Nạp native trong
  tiến trình host đi qua `com.apppatcher.module.ModuleNativeLoader`
  (loadLibrary → findLibrary → nativeLibraryDir/APK module → trích xuất
  codeCache), ghi nhật ký từng cách thử. Workflow phải kiểm tra .so arm64
  có mặt + không nén và verify chữ ký APK trước khi ra Release.
- Một listener XposedService duy nhất qua `XposedServiceHub`;
  module con không tự gọi `XposedServiceHelper.registerListener`.
- Entry của từng module phải tự lọc package đích trước khi cài hook
  (scope chung gồm cả 3 app).
- Giữ nguyên Java package gốc của từng module; `R`/`BuildConfig` trỏ về
  `com.apppatcher.module`. Hằng `MODULE_PACKAGE`/`setPackage` phải là
  `com.apppatcher.module`.
- Build nhanh: không bật lint/minify/R8, chỉ `arm64-v8a`, không ghim
  `ndkVersion`/cmake version (workflow dùng bản có sẵn trên runner).
- Khi giải nén bản mới để đẩy GitHub: xoá sạch thư mục project cũ trước,
  không giải nén đè (file đã bỏ sẽ sót lại và gây lỗi biên dịch).
