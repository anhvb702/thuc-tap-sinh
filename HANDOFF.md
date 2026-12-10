# Bàn giao YourRefri

**Mốc đối chiếu 2026-12-10** · `origin/main` tại `9ef284c` (sau PR #209) · toàn bộ thay đổi UI/Motion, Landing Page Cloudflare và Auto-Fix v2 đã merge sạch vào `main`.

## Trạng thái tại mốc đối chiếu

- **Android** · `compileSdk` và `targetSdk` 36, `minSdk` 24. [Version catalog](gradle/libs.versions.toml)
- **Dữ liệu cục bộ** · SQLDelight Schema v10 (`1.sqm`–`9.sqm`), dữ liệu tủ lạnh lưu offline trên thiết bị, hỗ trợ sao lưu/khôi phục JSON. [Thư mục migration](shared/src/commonMain/sqldelight/com/loitu/yourrefri/shared/db/migrations)
- **Công thức & Nấu ăn** · 52 công thức (thường + món bí mật) chuẩn hóa đơn vị bếp Việt kết hợp, chỉ gợi nhắc nguyên liệu ở bước 1 ([PR #193](https://github.com/anhvb702/thuc-tap-sinh/pull/193), [PR #194](https://github.com/anhvb702/thuc-tap-sinh/pull/194)), 167 mốc đồng hồ tự động, 86 nguyên liệu, 156 ảnh WebP. [Công thức](composeApp/src/main/assets/recipes.json), [Nguyên liệu](composeApp/src/main/assets/shelf_table.json)
- **UI & Motion — Phương án B (`Tactile Living Kitchen`, 100% additive, không xóa tab/nút/tính năng)** · Đã hoàn tất 6 batch và tôn trọng `areSystemAnimatorsEnabled()`:
  - **Batch 1** ([PR #203](https://github.com/anhvb702/thuc-tap-sinh/pull/203)): `AppMotion.kt`, typography `BeVietnamPro`, chuyển màn hình có hướng & frosted bottom bar.
  - **Batch 2** ([PR #204](https://github.com/anhvb702/thuc-tap-sinh/pull/204)): Daylight Hero tint, odometer `+/−` khẩu phần + haptic, spring press thẻ tủ lạnh, tick bounce giỏ đi chợ.
  - **Batch 3** ([PR #205](https://github.com/anhvb702/thuc-tap-sinh/pull/205)): Reward FAB `1/5→5/5` + lắc khi đủ mốc, Gacha haptic + spring, Nấu rảnh tay Deep Sage `#162319` (WCAG AAA `≥ 7:1`).
  - **Batch 4** ([PR #206](https://github.com/anhvb702/thuc-tap-sinh/pull/206)): Khóa vòng quay **Món ngẫu nhiên để nấu** chỉ quay món đủ nguyên liệu (kể cả *Quay lại*); thêm `AnimatedDialogSurface` & `tactileButtonPress` + `tapHapticClick`.
  - **Batch 5** ([PR #207](https://github.com/anhvb702/thuc-tap-sinh/pull/207)): 6 motion ưu tiên cao (nhịp thở đồng hồ hẹn giờ `RUNNING_LOW`/`DONE`, pill *Đang nấu* trượt + pulse khi `anyDone`, đóng/mở hộp Giỏ đi chợ + thanh tiến độ, `AnimatedContent` + xoay Shuffle ở Thực đơn tuần, chuyển màu chip Tủ lạnh/Cài đặt, ô tìm kiếm Cookbook).
  - **Batch 6** ([PR #208](https://github.com/anhvb702/thuc-tap-sinh/pull/208)): 5 motion tinh chỉnh (Tim yêu thích nảy spring, `CookbookRecipeCard` press, alpha & `AnimatedVisibility` thẻ Tủ lạnh, bọc `AnimatedDialogSurface` cho 3 dialog còn lại, progress bước Nấu rảnh tay, thanh Hoàn tác 5s, `animateContentSize` card ngày Thực đơn tuần).
- **Landing Page & Cloudflare Pages** · Thiết kế lại [docs/index.html](docs/index.html) ([PR #195](https://github.com/anhvb702/thuc-tap-sinh/pull/195), [PR #209](https://github.com/anhvb702/thuc-tap-sinh/pull/209)) và deploy **12 file tĩnh sạch** (~480 KB, không lộ tài liệu nội bộ) lên Cloudflare Pages:
  - Trang chủ live: `https://yourrefri.pages.dev/` (`HTTP 200`)
  - Chính sách quyền riêng tư: `https://yourrefri.pages.dev/privacy-policy` (`HTTP 200`)
  - Bản sao GitHub Pages: `https://anhvb702.github.io/thuc-tap-sinh/`
- **Hệ thống Auto-Fix v2 & Team Agent** · Thêm vai trò UI/UX & Motion Designer ([PR #196](https://github.com/anhvb702/thuc-tap-sinh/pull/196)), nâng cấp `scripts/local-agent-fix.ps1` (kill-switch `.agents/PAUSE_AUTOFIX`, quota fallback `Claude ↔ Codex`, pre-push gate, CI retry — [PR #197](https://github.com/anhvb702/thuc-tap-sinh/pull/197), [PR #201](https://github.com/anhvb702/thuc-tap-sinh/pull/201), [PR #202](https://github.com/anhvb702/thuc-tap-sinh/pull/202)), GitHub Checkbox Approval Board ([PR #198](https://github.com/anhvb702/thuc-tap-sinh/pull/198), Board Issue `#199`), đã đăng ký Windows Scheduled Task `YourRefri-AutoFix-Runner` (`23:00` hàng ngày).
- **Video Promo YouTube / Play Store** · Bản final v7 (`38s · 1920×1080 · 30fps · 17.37 MB`) lưu cục bộ tại `docs/store-assets/yourrefri-yt-promo-v7-final.mp4` (bỏ khỏi git để giữ repo nhẹ).
- **Phát hành Android** · Bản trên Internal Testing trước đợt UI/Motion này là `1.0.7` (`version_code = 13`). Chưa build/release bản mới sau PR #203–#208.

## Bằng chứng

| Nguồn | Mốc | Kết quả |
| --- | --- | --- |
| `scripts/jev.ps1 -Verify` ([docs/PROOF_REPORT.md](docs/PROOF_REPORT.md)) | `bf25b81` (PR #208) | **1.716 unit test PASS** (0 lỗi, 0 bỏ qua), `Lint-copy: PASS`, `File Ownership: PASS`. |
| `scripts/test-autofix-system.ps1` | `68c611c` (PR #202) | **36/36 PASS**, **6/6 Mutation KILLED**, live `-ScanOpen -DryRun` chọn đúng issue. |
| Kiểm chứng HTTP trực tiếp Cloudflare Pages | `9ef284c` (PR #209) | `200` trên `https://yourrefri.pages.dev/`, `https://yourrefri.pages.dev/privacy-policy`, `assets/og-cover.jpg`; file nội bộ không tồn tại trên host. |

## Việc đang mở

- **Play Console & YouTube** · Dán `https://yourrefri.pages.dev/` (và `https://yourrefri.pages.dev/privacy-policy`) vào *Store settings → Website / Privacy Policy* và dòng 1–2 mô tả video YouTube.
- **Kiểm tra trực quan & Phát hành bản mới** · Cài APK debug/release lên emulator hoặc máy thật để duyệt 6 batch UI/Motion rồi chạy quy trình phát hành khi sẵn sàng.
- **DOC-07** · Đồng bộ [SPEC.md](SPEC.md) với các hành vi mới (công thức chi tiết, vòng quay món ngẫu nhiên chỉ quay món đủ nguyên liệu, motion tokens).
- **GitHub Worker cào report & tự tạo Issue** · Xây dựng worker định kỳ thu thập báo cáo lỗi (Crashlytics / Play Console / phản hồi người dùng) và tự mở GitHub Issue chuẩn hóa để đưa vào luồng Auto-Fix v2 & Bảng duyệt `#199`.
- **Bot tự viết bài Marketing** · Tạo bot sinh nội dung truyền thông định kỳ (Facebook / TikTok / YouTube, giữ đúng văn phong YourRefri, gắn link `https://yourrefri.pages.dev/`).
- **Pipeline đẩy Firebase App Distribution trước khi lên Google Play** · Cấu hình đẩy bản build kiểm thử lên Firebase App Distribution để test thực tế trước khi promote lên Google Play Internal/Production.
- **Tìm hiểu Dynamic Feature (Android Play Feature Delivery)** · Khảo sát phương án tách tài nguyên/module ít dùng (ảnh món ăn, gói mở rộng) sang Dynamic Feature Module để giảm dung lượng tải ban đầu của `.aab`.
- **Ghi chú máy cục bộ** · `gradle.properties` có chỉnh sửa cục bộ (tuyệt đối không stage/commit).

## Xác minh nhanh và tra lịch sử

```powershell
$docProof = Join-Path $env:TEMP ("yourrefri-docs-" + [guid]::NewGuid() + ".md")
.\scripts\jev.ps1 -Verify -ReportFile $docProof
git log --first-parent --oneline -n 20
```

Tra kiến trúc tại [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), lộ trình tại [PLAN.md](PLAN.md) và các quyết định còn hiệu lực tại [DECISIONS.md](DECISIONS.md).
