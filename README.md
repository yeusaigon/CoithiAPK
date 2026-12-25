# Sổ Tay Coi Thi — Native Android App (`vn.personal.coithi`)

Ứng dụng native Android (Kotlin + Jetpack Compose + Material 3) chuyển đổi từ phiên bản Web `yeusaigon/coithiNextJS`, đồng bộ thời gian thực qua **Firebase Auth & Cloud Firestore**, hỗ trợ hoạt động offline hoàn toàn và tự kiểm tra cập nhật qua **GitHub Releases**.

> **Tải file cài đặt APK mới nhất:** Xem mục [Releases](https://github.com/yeusaigon/CoithiAPK/releases/latest) để tải file `.apk` đã ký sẵn (`minSdk 26` / Android 8.0+).

## Tính năng chính (`v1.1.0`)
- **Đồng bộ Cloud hai chiều với Web cũ:** Đăng nhập Google bằng **Credential Manager** để đồng bộ tức thì `users/{uid}/schedules`, `settings/school`, `settings/income` và hỗ trợ Offline Persistence.
- **Lịch coi thi & Đếm ngược:** Thẻ đếm ngược 3 mức cảnh báo (`Bình thường`, `<= 2h`, `Đang diễn ra`), lọc *Tất cả / Tuần này / Tháng này*, thêm/sửa theo **Tiết (`1..16`)** hoặc **Buổi ưu tiên (`Sáng/Chiều/Tối`)**, Undo Snackbar khi xóa, xuất Google Calendar & `.ics`.
- **Thống kê & Tra cứu TKB IUH:** Lịch sử ca thi theo tháng, Bảng tổng hợp 6 tháng và TKB IUH (*Lý thuyết 16 tiết*, *Thi 60 phút*, *Thi 90 phút*).
- **Quản lý thu nhập & Xuất PDF A4:** Tính tổng tiết/buổi, thu nhập, `%` thuế tạm thu, thực lĩnh; cấu hình đơn giá mặc định & đơn giá ngoại lệ theo môn; xuất báo cáo **PDF A4**.
- **Tiện ích Android thuần túy:** Nhắc lịch tự động trước `30p` / `60p` / `20:00` hôm trước (`AlarmManager`), Nhập/Xuất Excel `.xlsx`, Sao lưu/Khôi phục JSON `version: 1` tương thích Web, Widget màn hình chính và kiểm tra cập nhật 2 tầng qua GitHub Releases.

## Cấu hình Firebase & Build từ mã nguồn

Vì lý do bảo mật, file `app/google-services.json` và keystore phát hành (`*.jks`, `keystore.properties`) **không được đưa lên repository công khai này** (đã loại trừ trong `.gitignore`).

1. Tạo hoặc mở dự án trên [Firebase Console](https://console.firebase.google.com/), bật **Google Sign-In** và **Cloud Firestore**.
2. Thêm ứng dụng Android với package `vn.personal.coithi` và khai báo SHA-1 / SHA-256 của keystore bạn dùng.
3. Đặt file `google-services.json` vào `app/google-services.json` (tham khảo cấu trúc tại [`app/google-services.example.json`](app/google-services.example.json)).
4. Chạy test và build:

```bash
./gradlew testDebugUnitTest
./gradlew lintRelease
./gradlew assembleRelease
```
