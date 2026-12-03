# Chính sách quyền riêng tư — YourRefri

**Cập nhật lần cuối:** 2026-12-01  
**Ứng dụng:** YourRefri (`com.loitu.yourrefri`)  
**Liên hệ:** yamihoshi15@gmail.com

YourRefri là người bạn đồng hành nhỏ trong căn bếp gia đình, giúp bạn theo dõi nguyên liệu trong tủ lạnh, ưu tiên đồ nên dùng trước và gợi ý món ăn hằng ngày. Chúng tôi tôn trọng quyền riêng tư của gia đình bạn và chỉ thu thập dữ liệu tối thiểu cần thiết để ứng dụng hoạt động ổn định.

## 1. Dữ liệu chỉ lưu trên thiết bị của bạn
Các thông tin sau đây được lưu cục bộ trong cơ sở dữ liệu SQLite ngay trên điện thoại của bạn và **không** được tải lên máy chủ tài khoản của chúng tôi:
- Danh sách thực phẩm trong tủ lạnh, số lượng, ngăn bảo quản và hạn ước tính.
- Công thức gia đình tự thêm, món yêu thích, lịch sử đã nấu và thực đơn tuần.
- Các cài đặt cá nhân (chế độ ăn, giờ nhắc nhở, giao diện sáng/tối).
- Tệp sao lưu JSON do bạn chủ động xuất và lưu tại vị trí bạn chọn.

Ứng dụng **không yêu cầu tạo tài khoản** và **không sử dụng mã nhận dạng quảng cáo (`AD_ID`)**.

## 2. Dữ liệu và dịch vụ bên thứ ba khi tính năng tương ứng hoạt động
Trong bản phát hành chính thức có cấu hình Firebase và các tính năng bổ trợ mạng:
- **Ghi âm giọng nói thêm món (`RECORD_AUDIO`):** Khi bạn chủ động chạm nút micro để đọc tên nguyên liệu, ứng dụng ưu tiên nhận dạng giọng nói trực tiếp trên máy (Android 13+). Nếu máy chưa có gói tiếng Việt offline và bản phát hành có bật Firebase AI Logic, đoạn âm thanh ngắn của lần đọc đó sẽ được gửi qua kết nối mã hóa HTTPS tới dịch vụ Google Firebase AI Logic (Gemini API) để chuyển thành văn bản tên món. Việc xử lý và lưu giữ dữ liệu phía nhà cung cấp tuân theo điều khoản dịch vụ Google Firebase / Gemini API tương ứng với gói cấu hình của ứng dụng. Bạn luôn có thể từ chối quyền micro và nhập món bằng lưới chạm hoặc bàn phím.
- **Ảnh hóa đơn / giỏ đồ (tùy chọn):** Chỉ khi bạn bấm "Quét ảnh" và chụp hoặc chọn ảnh từ máy, ảnh được thu nhỏ rồi gửi tạm qua Firebase AI Logic (Gemini) để đọc tên món. Ảnh không được lưu trên máy chủ của chúng tôi; bạn vẫn có thể chọn món bằng lưới chạm.
- **Thời tiết công khai (`INTERNET`):** Ứng dụng có thể gọi API thời tiết công khai Open-Meteo để gợi ý món phù hợp thời tiết. Yêu cầu mạng chuẩn có kèm địa chỉ IP kết nối; ứng dụng không truy cập vị trí GPS chính xác của bạn.
- **Vị trí gần đúng để tìm quán ăn (`ACCESS_COARSE_LOCATION`, tùy chọn):** Chỉ khi bạn bấm "Đi ăn ngoài" và cho phép, ứng dụng đọc vị trí gần đúng gần nhất của thiết bị (không bật GPS) và gửi tọa độ tới dịch vụ trung gian Cloudflare Worker để tìm quán gần đó qua OpenStreetMap và OpenRouter. Vị trí này không được lưu trên thiết bị hay máy chủ của chúng tôi. Nếu bạn từ chối quyền, ứng dụng tìm quán theo thành phố hoặc khu vực bạn đã chọn.
- **Chẩn đoán lỗi, hiệu năng và thống kê cơ bản (Firebase Crashlytics, Firebase Performance, Firebase Analytics, Firebase Remote Config, App Check Play Integrity):** Được dùng để phát hiện sự cố crash, đo tốc độ phản hồi, bảo vệ kết nối AI khỏi lạm dụng và nhận cấu hình tính năng an toàn. Chúng tôi đã tắt thu thập Advertising ID (`google_analytics_adid_collection_enabled = false`) và gỡ quyền `com.google.android.gms.permission.AD_ID`.

## 3. Quyền ứng dụng sử dụng
- **Micro (`RECORD_AUDIO`):** Chỉ kích hoạt khi bạn chủ động bấm nút nói tên nguyên liệu.
- **Thông báo (`POST_NOTIFICATIONS`) và Khởi động cùng máy (`RECEIVE_BOOT_COMPLETED`):** Chỉ dùng để đặt lịch nhắc nhở nhẹ nhàng tối đa 1 lần mỗi ngày về đồ nên dùng trước hoặc lịch đi chợ, và tự đặt lại lịch nhắc sau khi khởi động lại điện thoại.
- **Internet (`INTERNET`):** Dùng cho gợi ý thời tiết, nhận dạng giọng nói dự phòng qua Firebase AI Logic và gửi báo cáo lỗi ẩn danh (khi bản phát hành có cấu hình Firebase).

## 4. Lưu trữ, sao lưu và quyền kiểm soát của bạn
- Bạn có thể chỉnh sửa, xóa từng mục hoặc xóa toàn bộ dữ liệu ứng dụng bất kỳ lúc nào trong phần Cài đặt của Android.
- Ứng dụng tắt sao lưu đám mây tự động của hệ thống (`android:allowBackup="false"`) để tránh rò rỉ dữ liệu ngoài ý muốn; bạn tự chủ động xuất/nhập bản sao lưu JSON khi cần chuyển máy.

## 5. Đối tượng người dùng
YourRefri được thiết kế cho người trưởng thành (phụ huynh, người nội trợ từ 18 tuổi trở lên) và không chủ đích thu thập dữ liệu cá nhân của trẻ em dưới 13 tuổi.

## 6. Thay đổi chính sách
Nếu chính sách quyền riêng tư có cập nhật, chúng tôi sẽ cập nhật ngày "Cập nhật lần cuối" tại trang này và thông báo phù hợp khi phát hành bản cập nhật mới.
