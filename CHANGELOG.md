# Changelog — Coi Thi (Android APK)

## v1.2.2 (`versionCode 5` — 2026-12-25)
- **Kiểm tra thông báo nhắc lịch:**
  - Bổ sung nút **"Gửi thông báo thử ngay"** trong *Cài đặt → Nhắc lịch trước giờ thi*, tự kiểm tra quyền thông báo Android 13+, hiển thị sẵn lịch thi kế tiếp (hoặc ca mẫu) và sửa icon thông báo vector đơn sắc chuẩn Android (`ic_notification_coithi.xml`).
  - Thông báo nhắc lịch hiển thị kèm ghi chú phòng thi trên màn hình khóa và tránh trùng `PendingIntent`.
- **Tăng cường hiệu ứng & màu sắc nhận diện thương hiệu:**
  - Thêm dải màu nhận diện **T·H·i** (`#007EF6` · `#E04038` · `#F8B000`) dưới thanh tiêu đề, hiệu ứng mở rộng trên Splash Screen, chấm nhấp nháy trực tiếp trên thẻ *Lịch thi sắp tới*, và dải màu phân loại ở cạnh trái từng thẻ lịch thi (*Xanh* thường, *Vàng hổ phách* ưu tiên, *Đỏ* cuối tuần).

## v1.2.1 (`versionCode 4` — 2026-12-25)
- **Nhận diện thương hiệu Coi Thi & Tối ưu đa màn hình:**
  - Nghiên cứu và đồng bộ bảng màu thương hiệu trực tiếp từ logo **THi** (`#007EF6` Azure · `#E04038` Crimson · `#F8B000` Solar Amber) kết hợp nền **Academic Navy (`#002147`)**, đặt làm giao diện mặc định (tùy chọn *Màu theo hình nền* vẫn bật được trong *Cài đặt*).
  - Cắt gọn khoảng trắng thừa của logo gốc thành `coithi_mark.png`, phóng to cân đối ở thanh tiêu đề trang chính (`56×38 dp`), Splash Screen, Đăng nhập, Drawer và Navigation Rail.
  - Tối ưu bố cục đa màn hình Google Android cho mọi tab (*Lịch thi*, *Thống kê & 6 tháng*, *Thu nhập*, *Cài đặt 2 cột trên Tablet/Máy gập*, `sheetMaxWidth = 560dp` + `imePadding()` cho Bottom Sheet, co giãn an toàn với cỡ chữ lớn).
  - Loại bỏ toàn bộ nhãn mô tả kỹ thuật/dài dòng khỏi giao diện người dùng cuối.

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
