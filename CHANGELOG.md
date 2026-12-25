# Changelog — Sổ Tay Coi Thi (Android APK)

## v1.1.0 (`versionCode 2` — 2026-12-25)
- **Tái tạo 100% giao diện Web cũ (`coithiNextJS`):**
  - Bổ sung màn hình **Đăng nhập Google** chuẩn giao diện Web (thẻ trắng, viền `#DADCE0`, thanh dải 4 màu Google, tùy chọn dùng thử Offline).
  - Chuyển sang điều hướng **Menu 3 gạch (`Sidebar`)** đủ 6 mục giống hệt Web: *Bảng điều khiển*, *Phân tích & Thống kê*, *Quản lý thu nhập*, *Thời khóa biểu - IUH*, *Cài đặt hệ thống*, *Hướng dẫn & FAQ* kèm thẻ tài khoản & bản quyền ở đáy menu.
  - Giữ nguyên bảng màu Web (`#F2F2F7`, `#FFFFFF`, `#002147` Navy, `#1A73E8` Google Blue, `#B45309` Amber), nút *Tạm ẩn / Hiện lại* thống kê, timeline chấm tròn ngày thi, bảng 6 tháng sort được, cấu hình 16 tiết theo ca Sáng/Chiều/Tối và trang FAQ nhắc đối chiếu **OneUni**.
- **Kết nối Firebase Auth & Cloud Firestore (`coithi-appsviet-com`):** Tích hợp `google-services.json`, kích hoạt đăng nhập Google Credential Manager và đồng bộ thời gian thực 2 chiều `users/{uid}/schedules`, `settings/school`, `settings/income`.
- **Loại bỏ mục Dự toán Thuế TNCN** trong phần Thu nhập theo yêu cầu.

## v1.0.0 (`versionCode 1` — 2026-12-25)
- Phiên bản Native Android (`Kotlin` + `Jetpack Compose` + `Material 3`) đầu tiên với đầy đủ lõi tính toán, nhập/xuất `.xlsx`, xuất báo cáo PDF A4, sao lưu/khôi phục JSON `version: 1`, nhắc lịch `AlarmManager`, Widget và kiểm tra cập nhật GitHub `yeusaigon/CoithiAPK`.
