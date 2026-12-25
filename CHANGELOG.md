# Changelog — Coi Thi (Android APK)

## v1.2.0 (`versionCode 3` — 2026-12-25)
- **Tái thiết kế theo chuẩn Google Material Design 3 Expressive:**
  - Đặt lại tên ứng dụng ngắn gọn thành **Coi Thi**.
  - Áp dụng đầy đủ hệ thống màu `MaterialTheme.colorScheme` (hỗ trợ **Material You Dynamic Color** bật/tắt trong Cài đặt + fallback **Academic Navy / Google Blue**), phân tầng bề mặt tonal `surfaceContainer*` và tài liệu hệ thống [`DESIGN.md`](DESIGN.md).
  - Bố cục điều hướng thích ứng chuẩn Android: Bottom `NavigationBar` 4 tab (*Lịch thi*, *Thống kê*, *Thu nhập*, *Cài đặt*) trên `< 600dp`, `NavigationRail` trên `600–839dp`, và `PermanentNavigationDrawer` kèm Master–Detail 2 cột trên `>= 840dp`.
  - Thay thế điều khiển thủ công bằng component M3 chuẩn: `TopAppBar`, `SingleChoiceSegmentedButtonRow`, `PrimaryTabRow`, `ExtendedFloatingActionButton` bo góc `16.dp` tự thu gọn khi cuộn, Empty State có CTA `+ Thêm lịch` & `Nhập Excel`, hộp thoại modal FAQ & lưu ý **OneUni** gắn trực tiếp từ nút `?` trên `TopAppBar` / trong *Cài đặt*.
  - Tối ưu trợ năng & hệ thống: mọi nút đạt chuẩn vùng chạm `>= 48×48 dp`, kích hoạt **Predictive Back** (`BackHandler` + `enableOnBackInvokedCallback="true"`), tôn trọng tùy chọn **Reduce Motion** (`TRANSITION_ANIMATION_SCALE == 0`).
- **Sửa lỗi xuất PDF Thu nhập:** Nút `PDF` trên `TopAppBar` đồng bộ trực tiếp theo tháng và tùy chọn hiển thị ngày thi mà người dùng đang chọn.

## v1.1.0 (`versionCode 2` — 2026-12-25)
- Tái tạo 100% giao diện Web `coithiNextJS`, tích hợp Firebase Auth (Google Credential Manager) & Cloud Firestore 2 chiều (`users/{uid}/schedules`, `settings/school`, `settings/income`) và loại bỏ mục Dự toán Thuế TNCN.

## v1.0.0 (`versionCode 1` — 2026-12-25)
- Phiên bản Native Android (`Kotlin` + `Jetpack Compose` + `Material 3`) đầu tiên với lõi tính toán, `.xlsx`, PDF A4, JSON `version: 1`, nhắc lịch `AlarmManager`, Widget và kiểm tra cập nhật GitHub.
