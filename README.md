# OnePlus Control Center — PJF110 Edition

Version 0.1.0 Android project. Package: `com.oneplus.controlcenter`.

[![Android APK](../../actions/workflows/android.yml/badge.svg)](../../actions/workflows/android.yml)

## Build APK bằng GitHub Actions

1. Tạo một repository GitHub mới và tải toàn bộ nội dung thư mục dự án này lên repository (giữ nguyên thư mục `.github/workflows`).
2. Đặt tên nhánh chính là `main` (hoặc `master`).
3. Mở tab **Actions** của repository. Nếu GitHub hỏi xác nhận, chọn **I understand my workflows, go ahead and enable them**.
4. Mỗi lần push lên `main`/`master`, GitHub sẽ tự build APK. Bạn cũng có thể vào **Actions → Android APK → Run workflow** để build thủ công.
5. Mở lần chạy mới nhất ở tab **Actions**, kéo xuống **Artifacts**, tải `OnePlusControlCenter-debug` và giải nén để lấy `app-debug.apk`.
6. Nếu tạo tag dạng `v0.1.0` rồi push tag đó, workflow sẽ build và đính kèm APK vào GitHub Release.

Workflow dùng Ubuntu, JDK 17, Gradle 8.13 và Android SDK 36. Không cần lưu signing key hay GitHub secret vì đây là APK debug.

## Thiết bị mục tiêu theo thông tin chẩn đoán đã cung cấp
- OnePlus Ace 3V, model PJF110 / device OP5CFBL1
- ColorOS build `PJF110_11.H.08_3080`
- Android 17 / API 37
- Kernel 6.1.157 (ARM64)
- SystemUI 17.99.02.1020
- KernelSU root (UID 0 đã được xác nhận trong log được cung cấp)

## Đã triển khai trong mã nguồn
- Giao diện OLED đen, chuyển cảnh nhẹ và thanh điều hướng dưới
- Chuyển ngôn ngữ Việt / Anh
- Đọc thông tin thiết bị từ Android Build properties
- Chẩn đoán `su` do người dùng chủ động bấm: UID, kernel, ROM build, phiên bản SystemUI, trạng thái overlay và đường dẫn package
- Màn hình kiểm tra tương thích SystemUI, đánh dấu rõ các điều khiển chưa được xác minh

## Chưa bật có chủ đích
Bản này **không** sửa tài nguyên SystemUI, gói RRO, secure settings, chính sách nhiệt hoặc SELinux. Tài liệu chẩn đoán hiện có chưa cung cấp phân tích tương thích resource/key hoàn chỉnh và cơ chế khôi phục đã kiểm thử để bật chức năng Apply an toàn. Không có nút chỉnh status bar nào được giả định là hoạt động.

## Build cục bộ
Mở dự án bằng Android Studio với JDK 17, đồng bộ Gradle, cài Android SDK Platform 36 rồi chạy `:app:assembleDebug`. APK đầu ra: `app/build/outputs/apk/debug/app-debug.apk`.

## Root behavior
Ứng dụng chỉ gọi `su -c` sau khi người dùng bấm nút kiểm tra. Script chẩn đoán được định nghĩa sẵn trong ứng dụng, không chèn lệnh tùy ý từ người dùng. KernelSU sẽ hiển thị yêu cầu cấp quyền theo cơ chế thông thường nếu chưa được cấp.
