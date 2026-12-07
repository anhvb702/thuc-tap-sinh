# Quy Tắc UI/UX & Điều Hướng (YourRefri)

## 1. Tối Giản Chữ UI (Hard Rule)
- Chỉ hiển thị thông tin cốt lõi (tên món, số lượng, icon, chip); bỏ dòng phụ chú, thống kê thừa hoặc note giải thích dưới tiêu đề/dòng mục (ví dụ: không hiện `"x món cần mua, y món có trong tủ"`, `"tham khảo..."`, hay `"cần mấy bữa / có nhiêu thiếu nhiêu"`).
- Đưa mô tả chi tiết cho trình đọc màn hình vào `contentDescription`.
- **Ngoại lệ bắt buộc giữ nguyên chữ:** Thông báo an toàn thực phẩm và chữ `"ước tính"` của hạn dùng.

## 2. Thanh Bar Nổi 100% & Thứ Tự Lớp (Overlay)
- `CircleTabBar` phải nổi hoàn toàn trên nền nội dung (`Scaffold(contentWindowInsets = WindowInsets(0))` + `.statusBarsPadding()` ở container nội dung ngoài + `LocalFloatingBarInset`), tuyệt đối không chiếm dải nền đục phía dưới màn hình.
- Tự động ẩn thanh bar trên các màn chi tiết hoặc chọn toàn màn hình (`RecipeDetailScreen`, `PantryAddFullScreen`).
- Các hiệu ứng bay/overlay toàn màn hình (như `FlyToFridgeOverlay`) phải đặt ở z-order cao nhất, phía trên `CircleTabBar`.

## 3. Điều Hướng Hợp Nhất Qua Deep Link
- Không gán trực tiếp `currentTab =` hay `fullScreenRoute =` trong `MainScaffold.kt` (được khóa cứng bởi `DeepLinkHardRuleTest`).
- Mọi chuyển màn hình/mở hộp nổi phải đi qua `AppNavReducer` / `DeepLinkRequest` (`yourrefri://...`).

## 4. Xác Nhận 2 Bước & Đường Lui An Toàn
- Không thêm hàng loạt hoặc xóa danh sách trong 1 chạm không có xem trước/hoàn tác:
  - Chốt đi chợ / Thêm combo vào tủ lạnh: bắt buộc có bước xem trước hoặc hộp xác nhận 2 bước (`"Bạn đã mua những gì"` → `"Thêm thực phẩm vào tủ"`, `GroceryComboSheet`).
  - Xóa danh sách đang dùng: kèm `Snackbar` hoàn tác (5 giây).
- Ưu tiên cho người dùng tự chỉnh linh hoạt (khẩu phần `1–20` bằng `ServingsInputBar`, bộ lọc checkbox/chip tích sáng cộng dồn) thay vì khóa cứng vài lựa chọn cố định.
- Mọi tên món tự nhập đưa vào `:shared` `CustomFood` phải thay dấu phẩy `,` (ví dụ ` ·`) trước khi lưu để tránh bị từ chối định dạng.
