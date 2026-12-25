# Coi Thi — Native Android App (`vn.personal.coithi`)

Ứng dụng native Android (Kotlin + Jetpack Compose + Material Design 3 Expressive) chuyển đổi từ `yeusaigon/coithiNextJS`, đồng bộ thời gian thực qua **Firebase Auth & Cloud Firestore**, hỗ trợ hoạt động offline hoàn toàn và tự kiểm tra cập nhật qua **GitHub Releases**.

> **Tải file cài đặt APK mới nhất:** Xem mục [Releases](https://github.com/yeusaigon/CoithiAPK/releases/latest) để tải file `.apk` đã ký sẵn (`minSdk 26` / Android 8.0+).

## Tính năng chính (`v1.3.1`)
- **Kiểm định 100 kịch bản biên & Cảnh báo hỗ trợ chủ động (`v1.3.1`):** Bộ test `111` ca (`100` kịch bản thực tế `Coithi100ScenariosTest` + `11` test lõi `CoithiCoreTest`) vá triệt để lỗi nhập Excel cột `Phòng thi` / ngày ISO `yyyy-MM-dd`, tách riêng thống kê `Tiết` & `Buổi`, nhận diện tuần giao thừa và nhãn `"Giám thị"` / `"Gác thi"` trong Lịch máy; cảnh báo ngay khi trùng tiết lúc lưu và tự kiểm tra quyền Thông báo / Báo thức chính xác trong *Cài đặt*.
- **Tiện ích thực chiến cho Giảng viên coi thi:** Sửa nhanh phòng thi 1 chạm ngay trên thẻ lịch, tìm kiếm không dấu theo môn/phòng, cảnh báo trùng tiết và đếm ca trong ngày, sao chép nhanh ca thi gửi đồng nghiệp, và hiển thị phòng thi trên Hero + Widget.
- **Lấy phòng thi tự động từ OneUni & Lịch điện thoại:** Nhận chia sẻ ảnh chụp màn hình OneUni (chạy offline Google ML Kit OCR) và đối chiếu phòng thi từ Lịch hệ thống (`READ_CALENDAR` / `CalendarContract`).
- **Nhận diện thương hiệu Coi Thi & Material 3:** Dải màu chữ ký 3 sắc **T·H·i** (`#007EF6` Azure · `#E04038` Crimson · `#F8B000` Solar Amber) dưới `TopAppBar`, thẻ Đếm ngược gradient **Academic Navy → Azure** có chấm nhịp sống động, dải màu phân loại ở cạnh trái từng thẻ lịch thi (*Xanh* thường, *Vàng* ưu tiên, *Đỏ* cuối tuần), và tùy chọn *Màu theo hình nền* trên Android 12+.
- **Nhắc lịch & Kiểm tra thông báo 1 chạm:** Nhắc lịch tự động (`AlarmManager`) kèm ghi chú phòng thi, sửa icon thông báo vector nền trong suốt (`ic_notification_coithi.xml`), và nút **`Gửi thông báo thử ngay`** trong *Cài đặt*.
- **Điều hướng thích ứng (Adaptive Navigation):** `NavigationBar` 4 tab (*Lịch thi*, *Thống kê*, *Thu nhập*, *Cài đặt*) trên điện thoại (`< 600dp`), `NavigationRail` trên tablet dọc (`600–839dp`), và `PermanentNavigationDrawer` kèm bố cục Master–Detail 2 cột trên màn hình rộng (`>= 840dp`).
- **Đồng bộ Cloud hai chiều với Web cũ:** Đăng nhập Google bằng **Credential Manager** để đồng bộ tức thì `users/{uid}/schedules`, `settings/school`, `settings/income` và hỗ trợ Offline Persistence.
- **Lịch coi thi & Đếm ngược:** Thẻ đếm ngược 3 mức cảnh báo (`Bình thường`, `<= 2h`, `Đang diễn ra`), lọc *Tất cả / Tuần này / Tháng này*, thêm/sửa theo **Tiết (`1..16`)** hoặc **Buổi ưu tiên (`Sáng/Chiều/Tối`)**, Undo Snackbar khi xóa, xuất Google Calendar & `.ics`, hỗ trợ Predictive Back & Reduce Motion.
- **Thống kê & Tra cứu TKB IUH:** Lịch sử ca thi theo tháng, Biểu đồ tổng hợp 6 tháng và TKB IUH (*Lý thuyết 16 tiết*, *Thi 60 phút*, *Thi 90 phút*).
- **Quản lý thu nhập & Xuất PDF A4:** Tính tổng tiết/buổi, thu nhập, `%` thuế tạm thu, thực lĩnh; cấu hình đơn giá mặc định & đơn giá ngoại lệ theo môn; xuất báo cáo **PDF A4** đúng theo tháng và tùy chọn hiển thị ngày đang xem.
- **Tiện ích Android thuần túy:** Nhắc lịch tự động trước giờ thi (`AlarmManager`), Nhập/Xuất Excel `.xlsx`, Sao lưu/Khôi phục JSON `version: 1` tương thích Web, Widget màn hình chính, hộp thoại hướng dẫn & lưu ý đối chiếu **OneUni**, và kiểm tra cập nhật qua GitHub Releases.

## Cấu hình Firebase & Build từ mã nguồn

Vì lý do bảo mật, file `app/google-services.json` và keystore phát hành (`*.jks`, `keystore.properties`) **không được đưa lên repository công khai này** (đã loại trừ trong `.gitignore`).

1. Tạo hoặc mở dự án trên [Firebase Console](https://console.firebase.google.com/), bật **Google Sign-In** và **Cloud Firestore**.
2. Thêm ứng dụng Android với package `vn.personal.coithi` và khai báo SHA-1 / SHA-256 của keystore bạn dùng.
3. Đặt file `google-services.json` vào `app/google-services.json` (tham khảo cấu trúc tại [`app/google-services.example.json`](app/google-services.example.json)).
4. Chạy test, lint và build:

```bash
./gradlew testDebugUnitTest lintRelease assembleRelease
```
