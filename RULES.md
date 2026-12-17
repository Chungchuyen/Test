# Quy tắc App Patcher

- Mỗi lần sửa/gửi lại đều **tăng version** (`versionName` + `versionCode` trong
  `app/build.gradle.kts`), không giữ số cũ kể cả khi bản trước chưa build xong.
  Workflow GitHub tự ra Release theo `versionName`; tăng version là có Release mới.
- Thay version có mục tiêu: chỉ sửa đúng dòng `versionName`/`versionCode`,
  không thay chuỗi hàng loạt (tránh đổi nhầm version dependency).
- Giao diện chỉ tiếng Việt, dùng chung bảng màu App Patcher
  (light primary `#2563EB`, nền `#F4F6FB`; dark primary `#8FB4FF`, nền `#0B1220`)
  cho màn hình chính, Facebook, Telegram, Zalo (`zp_*`) và TikTok (`Palette`).
- Một listener XposedService duy nhất qua `XposedServiceHub`;
  module con không tự gọi `XposedServiceHelper.registerListener`.
- Entry của từng module phải tự lọc package đích trước khi cài hook
  (scope chung gồm cả 4 app).
- Giữ nguyên Java package gốc của từng module; `R`/`BuildConfig` trỏ về
  `com.apppatcher.module`. Hằng `MODULE_PACKAGE`/`setPackage` phải là
  `com.apppatcher.module`.
- Build nhanh: không bật lint/minify/R8, chỉ `arm64-v8a`, không ghim
  `ndkVersion`/cmake version (workflow dùng bản có sẵn trên runner).
- Khi giải nén bản mới để đẩy GitHub: xoá sạch thư mục project cũ trước,
  không giải nén đè (file đã bỏ sẽ sót lại và gây lỗi biên dịch).
