# Changelog — Coi Thi (Android APK)

## v1.3.5 (`versionCode 11` — 2026-12-29)
- **Tinh gọn toàn bộ giao diện & Lược bỏ mô tả trùng lặp:**
  - **Trang chủ & `TopAppBar`:** Bỏ chữ `Coi Thi` lặp cạnh logo ở Trang chủ; gộp 2 khung trạng thái trống thành 1 khối duy nhất khi chưa có lịch (khi đã có lịch, thẻ Đếm ngược **Sắp tới** giữ nguyên ở đầu trang); bỏ `"Tạo lịch thi mới"` khỏi menu `⋮` vì đã có nút nổi `+ Thêm lịch`.
  - **Thu nhập:** Gỡ 2 nút `Đơn giá` và `Xuất PDF A4` trùng với `TopAppBar`, thu gọn công tắc thành 1 dòng *"Kèm ngày thi (bảng & PDF)"*, rút `"Tất cả thời gian"` → `"Tất cả"`, bỏ khung xám lồng nhau và thay chữ `"Ngày thi:"` bằng icon lịch.
  - **Thống kê (`Tổng 6 tháng`):** Gỡ 6 thẻ lặp lại dữ liệu bên dưới biểu đồ và gắn trực tiếp pill `buổi` / `tiết` lên từng dòng biểu đồ.
  - **Form & Hướng dẫn (`?`):** Bỏ nhãn lặp `"Chọn buổi coi thi (ưu tiên)"`, rút gọn `"Phòng thi / Ghi chú"`, cập nhật hướng dẫn súc tích 2 phần đủ tính năng OneUni / Lịch máy / sửa phòng 1 chạm; bỏ nhãn `"Màu"` thừa trong *Cài đặt*.

## v1.3.4 (`versionCode 10` — 2026-12-26)
- **Thẻ Tác giả & Cập nhật tinh gọn (`SettingsScreen`):**
  - Thiết kế chuyên nghiệp, tối giản chỉ gồm: logo & tên phần mềm (**Coi Thi**), tên tác giả (**Phan Minh Trí**), số phiên bản (`BuildConfig.VERSION_NAME`), ngày cập nhật (`BuildConfig.BUILD_DATE`) và nút **Cập nhật**.
  - Tự động kiểm tra phiên bản mới từ GitHub Releases ngay khi mở màn hình *Cài đặt*; khi có bản mới, nút tự chuyển thành **`Cập nhật <tag>`** và mở hộp thoại tải về trực tiếp.

## v1.3.3 (`versionCode 9` — 2026-12-26)
- **Trang chủ thông thoáng & Ưu tiên biểu tượng trực quan:**
  - Gỡ bỏ thanh tìm kiếm và khối thống kê tháng khỏi trang chủ *Lịch thi* (giữ nguyên dữ liệu chi tiết ở tab *Thống kê*) để tối đa hóa không gian hiển thị lịch thi.
  - Bỏ biểu tượng Cloud trên thanh tiêu đề trên cùng (trạng thái đồng bộ Cloud giữ gọn trong *Cài đặt*).
  - Thay nhiều nhãn chữ dư thừa bằng icon minh họa: icon `Timer` thay chữ `ĐẾM NGƯỢC`, icon `MeetingRoom` thay ghim bản đồ cho phòng thi, icon `Star` cho lịch ưu tiên, icon `Layers` + số ca, icon `EditCalendar` thay chữ `G.Cal`, và 3 thẻ hành động nhanh dùng icon ở màn hình trống.
- **Thiết kế lại hoàn toàn khu vực Cài đặt:**
  - Tổ chức gọn thành dải trạng thái Cloud + 3 nhóm chuẩn Material 3 (*Giao diện*, *Nhắc lịch*, *Dữ liệu & Hệ thống*), bỏ 6 thẻ dày và bỏ thanh tab chuyển đổi trên đầu.
  - Đưa *Khung giờ chuẩn* vào Bottom Sheet chỉnh sửa nhanh khi chạm; gom *Sao lưu / Phục hồi*, *Hướng dẫn*, *Kiểm tra cập nhật* và *Dọn dữ liệu* thành các hàng ngang gọn gàng, icon rõ nghĩa.

## v1.3.2 (`versionCode 8` — 2026-12-25)
- **Tinh gọn Giao diện & Kiểm tra cập nhật (`Cài đặt`):**
  - Thiết kế lại thẻ **Giao diện** gọn và trực quan hơn: 3 thẻ chọn chế độ kèm biểu tượng (`Hệ thống` · `Sáng` · `Tối`) và 2 thẻ chọn màu (`Coi Thi` với 3 chấm màu thương hiệu **T·H·i** · `Hình nền` trên Android 12+).
  - Tinh gọn mục **Trợ giúp & Cập nhật**: gom nút **Kiểm tra** nằm ngang cạnh số phiên bản hiện tại, loại bỏ nút *Trang tải bản mới* thừa và khung lồng không cần thiết.

## v1.3.1 (`versionCode 7` — 2026-12-25)
- **Kiểm thử 100 kịch bản biên & Thông báo hỗ trợ chủ động:**
  - Vá 5 lỗi biên phát hiện qua bộ test 100 kịch bản (`111` unit test tổng): hỗ trợ cột Excel `Phòng thi` và định dạng ngày ISO `yyyy-MM-dd` trong cả Excel lẫn JSON Backup; tách thống kê `Tiết` và `Buổi` khi cùng một môn xuất hiện ở cả 2 chế độ; xử lý tuần giao thừa (`28/12 - 03/01/2027`) khi quét ảnh OneUni OCR; nhận diện từ khóa `"Giám thị"` / `"Gác thi"` khi đồng bộ Lịch điện thoại; và báo chi tiết nguyên nhân nếu ảnh chụp OneUni bị cắt mất tiêu đề ngày hoặc chỉ có *Lịch giảng dạy*.
  - Cảnh báo ngay khi lưu ca thi bị **trùng tiết** và hiển thị hướng dẫn mở **Cài đặt thông báo / Báo thức đúng giờ** ngay trong *Cài đặt* nếu máy đang tắt quyền.

## v1.3.0 (`versionCode 6` — 2026-12-25)
- **Bộ tính năng thực chiến cho Giảng viên coi thi:**
  - **Sửa nhanh phòng thi 1 chạm & Gợi ý phòng:** Chạm trực tiếp vào pill phòng thi (hoặc `+ Thêm phòng thi`) ngay trên từng thẻ lịch để điền/đổi phòng tức thì kèm gợi ý các phòng gần đây.
  - **Sao chép gửi Zalo 1 chạm:** Thêm nút sao chép trên thẻ lịch xuất nhanh `Coi thi: Môn | Ngày | Tiết | Phòng`.
  - **Tìm kiếm nhanh không dấu:** Lọc tức thì theo tên môn, phòng thi, buổi hoặc ngày thi.
  - **Cảnh báo trùng tiết & Tóm tắt ca trong ngày:** Tự động phát hiện 2 ca trùng giờ trong ngày (*Trùng tiết*) hoặc đánh số thứ tự ca (*Ca 1/2*, *Ca 2/2*).
  - **Tự động lấy phòng thi từ OneUni & Lịch máy:**
    - Chia sẻ ảnh chụp màn hình *Lịch giảng dạy/ coi thi* từ OneUni sang **Coi Thi** (hoặc chọn trong menu *Quét ảnh OneUni*) dùng Google ML Kit OCR offline để tự động đối chiếu và cập nhật phòng thi (`X11.04`, hình thức thi, nhóm) hoặc thêm ca mới.
    - Đồng bộ phòng thi từ Lịch điện thoại (`READ_CALENDAR` / `CalendarContract`).
  - **Nâng cấp hệ thống & Widget:** Dùng `setExactAndAllowWhileIdle` trên Android 12+ khi có quyền báo thức chính xác và hiển thị luôn phòng thi lên Hero + Widget màn hình chính.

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
