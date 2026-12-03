# Biểu mẫu Data Safety & Giải trình quyền — YourRefri (`com.loitu.yourrefri`)

Tài liệu này đối chiếu trực tiếp từng mục cần khai báo trong **Google Play Console → App content → Data safety** và **Permissions** với mã nguồn thực tế (theo quyết định Q29 — giữ hành vi Firebase hiện tại khi có `google-services.json`, dữ liệu tủ lạnh luôn ở máy).

## 1. Trả lời tổng quan Data Safety
- **Does your app collect or share any of the required user data types?** → **Yes** (vì bản phát hành tích hợp Firebase Analytics, Crashlytics, Performance, App Check Play Integrity và fallback giọng nói qua Firebase AI Logic).
- **Is all of the user data collected by your app encrypted in transit?** → **Yes** (mọi kết nối Firebase / Open-Meteo đều dùng HTTPS/TLS).
- **Do you provide a way for users to request that their data is deleted?** → Ứng dụng không tạo tài khoản người dùng (`No account creation`); dữ liệu tủ lạnh lưu cục bộ trên máy (người dùng tự xóa trực tiếp trong app hoặc Cài đặt Android), còn dữ liệu chẩn đoán Firebase tự động được xóa theo chu kỳ lưu trữ chuẩn của Google Firebase.
- **Advertising ID (`AD_ID`):** Chọn **No** — đã gỡ `com.google.android.gms.permission.AD_ID` (`tools:node="remove"`) và tắt `google_analytics_adid_collection_enabled = false` trong `composeApp/src/main/AndroidManifest.xml`.

## 2. Bảng đối chiếu từng loại dữ liệu với mã nguồn

| Loại dữ liệu trên Play Console | Thu thập (Collected) | Chia sẻ (Shared) | Mục đích | Xử lý tạm thời (Ephemeral) | Bằng chứng trong mã nguồn |
|---|---|---|---|---|---|
| **App info and performance → Crash logs** | Yes | No | App functionality, Analytics | No | `composeApp/src/main/kotlin/com/loitu/yourrefri/telemetry/FirebaseTelemetryPort.kt` (`FirebaseCrashlytics`) |
| **App info and performance → Diagnostics** | Yes | No | Analytics | No | `composeApp/src/main/kotlin/com/loitu/yourrefri/telemetry/AppRemoteConfig.kt` (`FirebasePerformance`) |
| **App activity → App interactions** | Yes | No | Analytics | No | `composeApp/src/main/kotlin/com/loitu/yourrefri/telemetry/FirebaseTelemetryPort.kt` (`FirebaseAnalytics`, sự kiện `screen_view` gồm màn `app_launch` và tương tác) |
| **Location → Approximate location** | Yes (tùy chọn: chỉ khi bạn bấm "Đi ăn ngoài" và cho phép vị trí gần đúng; không lưu trên máy hay máy chủ) | **Yes** (Worker gửi tạm tọa độ gần đúng tới OpenStreetMap/Photon để lấy quán thật; OpenRouter chỉ nhận tên quán, không nhận tọa độ) | App functionality | Yes | `composeApp/src/main/kotlin/com/loitu/yourrefri/feature/home/data/DiningWorkerClient.kt` (`readLastKnownCoarseLocation`, `ACCESS_COARSE_LOCATION`); nếu từ chối quyền thì dùng thành phố đã chọn |
| **Location → Approximate location (Firebase/IP)** | Yes (qua Firebase Analytics/Crashlytics chuẩn) | No | Analytics, App functionality | No | Firebase SDK mặc định + `OpenMeteoWeatherRepository.kt` (chỉ gửi HTTP với tọa độ thành phố cài sẵn) |
| **Device or other IDs** | Yes | No | App functionality, Fraud prevention & security | No | `composeApp/src/main/kotlin/com/loitu/yourrefri/MainActivity.kt` (`PlayIntegrityAppCheckProviderFactory`), Firebase Installation ID |
| **Audio → Voice or sound recordings** | Yes (chỉ khi người dùng bấm nút micro & máy dùng fallback cloud) | No | App functionality | **Kiểm tra gói Gemini API** *(chỉ chọn Yes nếu dùng gói paid/zero-retention của Google AI / Vertex; mặc định nên chọn No nếu dùng free tier)* | `composeApp/src/main/kotlin/com/loitu/yourrefri/feature/pantry/ui/CloudSpeechVoiceEngine.kt` (`FirebaseGeminiTranscriber`, `GenerativeBackend.googleAI()`) |
| **Photos and videos → Photos** | Yes (tùy chọn: chỉ khi bạn bấm "Quét ảnh" và chụp/chọn ảnh hóa đơn hoặc giỏ đồ; ảnh được thu nhỏ, gửi tạm qua Firebase AI Logic, không lưu trên máy chủ) | No | App functionality | **Kiểm tra gói Gemini API** *(giống dòng ghi âm)* | `composeApp/src/main/kotlin/com/loitu/yourrefri/feature/pantry/ui/ReceiptVisionScanner.kt` (`FirebaseReceiptVisionScanner`, `gemini-2.5-flash-lite`); không xin quyền ảnh/camera mới trong `AndroidManifest.xml` |
| **Dữ liệu tủ lạnh, công thức, lịch sử nấu** | **No** (chỉ lưu cục bộ SQLDelight) | **No** | Local-only | N/A | `shared/src/commonMain/sqldelight/...`, `android:allowBackup="false"` |

## 3. Giải trình 4 quyền trong `AndroidManifest.xml`

1. `android.permission.RECORD_AUDIO` *(quyền runtime nhạy cảm)*:
   - **Lý do:** Giúp phụ huynh/người nội trợ đang bận tay trong bếp đọc nhanh tên nguyên liệu cần thêm vào tủ lạnh.
   - **Đường lui khi từ chối:** Ứng dụng không chặn sử dụng; người dùng vẫn chạm lưới nguyên liệu hoặc gõ bàn phím bình thường.
2. `android.permission.POST_NOTIFICATIONS` *(runtime từ Android 13+)*:
   - **Lý do:** Gửi tối đa 1 thông báo cục bộ mỗi ngày về đồ nên dùng trước, nhắc rã đông hoặc nhắc đi chợ cuối tuần.
   - **Đường lui khi từ chối:** Thông tin vẫn hiện đầy đủ trên Trang chủ mỗi khi mở ứng dụng.
3. `android.permission.RECEIVE_BOOT_COMPLETED`:
   - **Lý do:** Khôi phục lịch `AlarmManager` cục bộ (`ReminderRescheduleReceiver`) sau khi khởi động lại điện thoại hoặc đổi múi giờ.
4. `android.permission.INTERNET`:
   - **Lý do:** Lấy thời tiết công khai từ Open-Meteo, chuyển giọng nói thành chữ qua Firebase AI Logic khi máy thiếu gói tiếng Việt offline, và gửi báo cáo crash/hiệu năng ẩn danh qua Firebase.
5. `android.permission.ACCESS_COARSE_LOCATION` *(quyền runtime, tùy chọn)*:
   - **Lý do:** Chỉ đọc vị trí gần đúng (last known, không bật GPS) khi bạn bấm "Đi ăn ngoài" để tìm quán gần đó qua Cloudflare Worker (OpenStreetMap + OpenRouter). Vị trí không được lưu trên máy hoặc máy chủ.
   - **Đường lui khi từ chối:** Ứng dụng tìm quán theo thành phố/khu vực bạn đã chọn.
