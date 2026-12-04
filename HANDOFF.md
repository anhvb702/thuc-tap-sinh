# Bàn giao YourRefri

**Mốc đối chiếu 2026-12-04** · `origin/main` tại `686dd6a` · bản phát hành `v1.0.7`. Commit này đưa U21-06 vào `main` qua PR #177.

## Trạng thái tại mốc đối chiếu

- **Android** · `compileSdk` và `targetSdk` 36, `minSdk` 24. [Version catalog](gradle/libs.versions.toml)
- **Dữ liệu cục bộ** · SQLDelight Schema v10, với migration `1.sqm`–`9.sqm`. Dữ liệu tủ lạnh lưu trên thiết bị và có thể sao lưu, khôi phục bằng JSON. [Thư mục migration](shared/src/commonMain/sqldelight/com/loitu/yourrefri/shared/db/migrations)
- **Danh mục trong app** · 52 công thức có 6–7 bước chi tiết và 167 mốc đồng hồ tự động theo bước. Danh mục có 86 nguyên liệu và app đóng gói 156 ảnh WebP. [Công thức](composeApp/src/main/assets/recipes.json), [Nguyên liệu](composeApp/src/main/assets/shelf_table.json)
- **Đi ăn ngoài** · App gửi token Firebase App Check qua header `X-Firebase-AppCheck` khi có token. Việc xác minh token và chính sách lưu dữ liệu phía Dining Worker cần đối chiếu trong Đợt 2. [PR #169](https://github.com/anhvb702/thuc-tap-sinh/pull/169)
- **Phát hành Android** · Theo thông tin bàn giao, `1.0.7` có `version_code = 13` trên Internal Testing ở trạng thái `draft`. Trạng thái trên Play Console và tham số của lượt chạy chưa được xác minh trực tiếp trong phiên tài liệu. [GitHub Actions Run 47299436532](https://github.com/anhvb702/thuc-tap-sinh/actions/runs/47299436532)

## Bằng chứng

| Nguồn | Mốc | Kết quả |
| --- | --- | --- |
| `git log -1 --oneline 686dd6a` và `git rev-parse HEAD origin/main` | `686dd6a` | Hai ref cục bộ cùng trỏ tới U21-06, PR #177. |
| Version catalog, migration, assertion `Schema.version` và dữ liệu đóng gói đọc bằng `git show` / `git ls-tree` | `686dd6a` | SDK 36, schema v10, 52 công thức, 167 mốc đồng hồ, 86 nguyên liệu, 156 ảnh WebP. |
| XML `build/test-results/testDebugUnitTest` cục bộ, đối chiếu báo cáo U21-06 | Đối chiếu tại `686dd6a`. Báo cáo ghi `0f14bfc` trên nhánh tính năng. | **1.689 unit test PASS** (687 `:shared`, 1.002 `:composeApp`), 0 lỗi, 0 bỏ qua. Chưa chạy Gradle lại trên `686dd6a` trong phiên tài liệu. |

## Việc đang mở

- **DOC-06** · Tạo `docs/ARCHITECTURE.md`, bao quát module, dữ liệu, ranh giới mạng và đối chiếu Dining Worker với [Data Safety](docs/play-store/data-safety.md).
- **DOC-07** · Cập nhật [SPEC.md](SPEC.md) theo hành vi quan sát được ở v1.0.7, gồm công thức chi tiết và đồng hồ tự động theo bước.
- Theo dõi việc phát hành và các phụ thuộc tại [PLAN.md](PLAN.md).

## Xác minh nhanh và tra lịch sử

Từ thư mục gốc, chạy Jev với báo cáo đặt trong thư mục tạm. Xem [CLAUDE.md](CLAUDE.md) để thiết lập môi trường Gradle.

```powershell
$docProof = Join-Path $env:TEMP ("yourrefri-docs-" + [guid]::NewGuid() + ".md")
.\scripts\jev.ps1 -Verify -ReportFile $docProof
git log --first-parent --oneline 686dd6a
git log --oneline ea9b74a..686dd6a
```

Lịch sử tới PR #88 nằm trong `git log --oneline ea9b74a`. Tra lý do và các quyết định còn hiệu lực tại [DECISIONS.md](DECISIONS.md).
