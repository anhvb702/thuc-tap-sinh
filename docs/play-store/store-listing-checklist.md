# Checklist Store Listing & Phát hành Google Play — YourRefri

Dùng danh sách này khi tạo ứng dụng mới `com.loitu.yourrefri` trên **Google Play Console**.

## 1. Tài nguyên hình ảnh bắt buộc
- [ ] **App Icon:** `512 x 512 px`, PNG 32-bit, không có alpha thừa, khớp với `@mipmap/ic_launcher` (`warm_ivory` `#F7F5EF` + `ic_yourrefri_foreground`).
- [ ] **Feature Graphic:** `1024 x 500 px` (PNG hoặc JPEG, không viền bo tròn, chữ/logo nằm trong vùng an toàn giữa ảnh).
- [ ] **Phone Screenshots:** Tối thiểu **2 ảnh** (khuyến nghị 4–6 ảnh, tỉ lệ 9:16 hoặc 9:19.5, chiều dài ≥ 320 px, ≤ 3840 px):
  1. Trang chủ ("Hôm nay nấu gì" + 3 gợi ý món + dải đồ nên dùng trước).
  2. Tủ lạnh (lưới chạm nguyên liệu + ngăn mát/ngăn đông).
  3. Chi tiết công thức / Chế độ nấu rảnh tay.
  4. Thực đơn tuần & danh sách đi chợ.

## 2. Nội dung mô tả (Store Listing Copy)
- **App Name (≤ 30 ký tự):** `YourRefri` (9 ký tự) hoặc `YourRefri - Tủ lạnh & Bữa cơm` (29 ký tự).
- **Short Description (≤ 80 ký tự):**
  > Mở app 5 giây biết tủ lạnh có gì, ưu tiên đồ nên dùng trước và gợi ý 3 món nấu. *(80 ký tự)*
- **Full Description (gợi ý tiếng Việt, đúng văn phong ấm áp):**
  > YourRefri là người trợ lý nhỏ trong căn bếp gia đình, giúp bạn trả lời câu hỏi "Hôm nay nấu gì?" nhẹ nhàng hơn mỗi ngày.
  >
  > - **Nhìn thấy trong 5 giây:** Thêm nguyên liệu bằng lưới chạm hoặc giọng nói, xem nhanh đồ ở ngăn mát và ngăn đông.
  > - **Ưu tiên đồ nên dùng trước:** Nhắc nhẹ những món có hạn ước tính gần nhất để bạn kịp nấu trước khi cần kiểm tra lại.
  > - **Đúng 3 gợi ý món thiết thực:** Dựa trên những gì sẵn có trong tủ lạnh và chế độ ăn của gia đình, kèm hướng dẫn nấu từng bước và chế độ rảnh tay.
  > - **Thực đơn tuần & đi chợ gọn gàng:** Xếp sẵn bữa Trưa – Tối cho cả tuần và tự tổng hợp danh sách nguyên liệu cần mua thêm.
  > - **Riêng tư & chủ động:** Dữ liệu tủ lạnh lưu ngay trên điện thoại của bạn, không cần tạo tài khoản, hỗ trợ xuất và nhập bản sao lưu JSON bất kỳ lúc nào.
  >
  > *Lưu ý: Mọi mốc thời hạn bảo quản trong ứng dụng đều là ước tính tham khảo.*

## 3. App Content & Chính sách bắt buộc
- [ ] **Privacy Policy URL:** Xuất bản `docs/play-store/privacy-policy.vi.md` (hoặc bản song ngữ) thành trang web công khai HTTPS (GitHub Pages / trang cá nhân) và dán URL vào Play Console.
- [ ] **Data Safety:** Điền theo `docs/play-store/data-safety.md`.
- [ ] **Ads:** Chọn **No, my app does not contain ads**.
- [ ] **App Access:** Chọn **All functionality is available without special access** (không yêu cầu đăng nhập).
- [ ] **Content Rating (IARC):** Hoàn thành bảng khảo sát (dự kiến **Everyone / 3+**).
- [ ] **Target Audience and Content:** Chọn **18 and over** (phụ huynh / người nội trợ) — **không chọn nhóm trẻ em dưới 13 tuổi** để tránh vướng Families Policy với Firebase Analytics.
- [ ] **Government Apps / Financial Features / Health:** Chọn **No**.

## 4. Lộ trình phát hành (Closed Testing → Production)
- [ ] Bật **Play App Signing** (mặc định với ứng dụng mới).
- [ ] Tải bản `composeApp-release.aab` (đã ký bằng Upload Keystore) lên kênh **Closed Testing** cùng file `mapping.txt` (ProGuard/R8 deobfuscation file).
- [ ] Sau khi Play Console tạo **App Signing Key Certificate**, sao chép mã **SHA-256** vào **Firebase Console → Project Settings → YourRefri Android App** và bật **Play Integrity** trong **Firebase App Check** (để nhận dạng giọng nói cloud hoạt động trên bản tải từ Play Store).
- [ ] Nếu dùng tài khoản Developer cá nhân tạo sau 11/2023: mời tối thiểu **12 tester** tham gia và sử dụng liên tục trong **14 ngày** trước khi bấm **Apply for Production access**.
