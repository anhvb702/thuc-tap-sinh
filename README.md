# YourRefri

YourRefri là người trợ lý nhỏ trong căn bếp gia đình. Ứng dụng Android giúp bạn xem nhanh tủ lạnh, ưu tiên đồ nên dùng trước và chọn một trong ba món gợi ý cho bữa hôm nay.

Ứng dụng dùng Kotlin Multiplatform và Jetpack Compose. Các tính năng cốt lõi chạy offline, dữ liệu tủ lạnh lưu trên thiết bị bằng SQLDelight và có thể sao lưu, khôi phục bằng tệp JSON cục bộ.

## Mở và chạy

Mở thư mục gốc trong Android Studio, đồng bộ Gradle, chọn cấu hình `composeApp` rồi chạy trên máy Android hoặc máy ảo. Môi trường Windows, JDK và Android SDK được mô tả trong [CLAUDE.md](CLAUDE.md).

```powershell
.\gradlew.bat :composeApp:assembleDebug
.\gradlew.bat :shared:testDebugUnitTest
.\gradlew.bat :composeApp:testDebugUnitTest
```

Để xác minh cả hai bộ unit test và văn phong từ PowerShell, dùng `.\scripts\jev.ps1 -Verify`. Xem [scripts/jev.ps1](scripts/jev.ps1) để biết các tùy chọn báo cáo.

## Tài liệu

| Nhu cầu | Tài liệu |
| --- | --- |
| Hiểu mục tiêu và người dùng | [PRODUCT.md](PRODUCT.md) |
| Xem nguyên tắc giao diện và văn phong | [DESIGN.md](DESIGN.md) |
| Tra hành vi của tính năng | [SPEC.md](SPEC.md) |
| Hiểu kiến trúc, dữ liệu và ranh giới mạng | `docs/ARCHITECTURE.md` (tạo ở Đợt 2) |
| Xem việc còn mở | [PLAN.md](PLAN.md) |
| Tiếp tục từ mốc gần nhất | [HANDOFF.md](HANDOFF.md) |
| Tra quyết định và lý do | [DECISIONS.md](DECISIONS.md) |
| Hiểu điều hướng và hàng chờ mua | [Điều hướng và hàng chờ mua](docs/modules/navigation-and-shopping-queue.md) |
| Tra khai báo dữ liệu trên Google Play | [Data Safety](docs/play-store/data-safety.md) |
| Chuẩn bị ký và phát hành Android | [Ký bản phát hành](docs/play-store/release-signing.md) |
