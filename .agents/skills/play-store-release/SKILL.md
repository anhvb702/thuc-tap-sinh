---
name: play-store-release
description: Quy trình tự động hóa phát hành bản build Android Release (.aab + mapping.txt + Release Notes tiếng Việt) qua GitHub Actions và đẩy thẳng lên Google Play Internal/Alpha Testing sau Cổng 4 (PR đã merge vào main). Dùng khi người dùng nói "release bản mới", "đẩy internal testing", "build aab release", hoặc "play-store-release".
---

# Skill: Play Store Release Automation (Gate 5 — Sau khi PR đã merge vào `main`)

Skill này nối tiếp **Cổng 4** (`feature-delivery-gates.md`): chỉ chạy khi mọi thay đổi cần phát hành đã qua đủ 4 cổng và **đã merge vào `origin/main`**.

## Nguyên tắc an toàn bắt buộc
1. **Không bao giờ tự đẩy thẳng lên `production` từ CI:** Workflow chỉ cho phép `internal` (mặc định) hoặc `alpha` (Closed Testing). Việc promote sang `production` luôn do người dùng chủ động bấm trên Google Play Console.
2. **Luôn xin xác nhận 1 lần trước khi trigger (PB2):** Hiển thị rõ commit SHA của `origin/main`, `version_code`, `version_name`, `track`, `release_status`, và nội dung `release_notes_vi` trước khi gọi `gh workflow run`.
3. **Không tăng trùng `version_code`:** Luôn kiểm tra lịch sử `gh run list --workflow=release.yml` để biết số gần nhất đã build/upload.
4. **Không lộ bí mật:** Tuyệt đối không đọc/in nội dung `KEYSTORE_BASE64`, `PLAY_SERVICE_ACCOUNT_JSON`, hay mật khẩu keystore.

## Quy trình 5 bước

### Bước 1 — Xác minh `origin/main` & CI xanh
Chạy kiểm tra:
```powershell
git fetch origin main
gh run list --workflow=android-ci.yml --branch main --limit 3
gh run list --workflow=release.yml --limit 5
```
- Nếu `android-ci.yml` gần nhất trên `origin/main` đang **FAIL** → dừng lại, báo người dùng sửa CI trước khi release.
- Lấy `headSha` của lần chạy `release.yml` thành công gần nhất (`last_release_sha`). Nếu `origin/main` chưa có commit mới hơn `last_release_sha`, báo người dùng để tránh build trùng vô ích.
- Nếu đợt thay đổi có chạm quyền Android (`AndroidManifest.xml`), SDK/Firebase, Privacy Policy, Data Safety hoặc metadata cửa hàng → chạy kiểm tra trước bằng skill `app-store-compliance` và xử lý hết finding mức Critical trước khi phát hành.

### Bước 2 — Xác định `version_code`, `version_name` và `release_status`
- Đọc `version_code` đã dùng gần nhất từ tên artifact (`yourrefri-release-aab-<version_name>-<version_code>`) hoặc hỏi người dùng nếu lần đầu upload:
  - Chưa từng upload lên Play Console → `version_code = 1`, `version_name = 1.0.0`, `release_status = draft`.
  - Đã upload bản trước lên Play Console → tăng `version_code` thêm `+1`; tăng `version_name` theo quy ước (`1.0.x` cho fix nhỏ, `1.x.0` cho feat mới).
  - Nếu app trên Play Console vẫn đang ở trạng thái **Draft** → bắt buộc giữ `release_status = draft` (Google Play API từ chối `completed` trên Draft app). Sau khi bản đầu tiên được publish xong thì chuyển sang `completed`.

### Bước 3 — Soạn Release Notes tiếng Việt (≤ 500 ký tự)
- Lấy danh sách thay đổi kể từ bản release trước:
  ```powershell
  git log --oneline <last_release_sha>..origin/main
  ```
- Viết gọn 3–5 gạch đầu dòng tiếng Việt ấm áp, dễ hiểu cho phụ huynh gia đình (tổng độ dài **≤ 500 ký tự** — giới hạn của Google Play).
- **Kiểm tra văn phong:** Tuân thủ quy tắc văn phong ấm áp của skill `customer-ux-evaluation` (tránh mọi từ ngữ mang tính phán xét hoặc gây áp lực).

### Bước 4 — Xin xác nhận nhanh & Trigger GitHub Actions
Trình bày bảng tóm tắt ngắn gọn (commit `origin/main`, `version_code`, `version_name`, `track`, `release_status`, `release_notes_vi`) cho người dùng gõ **`OK`**.

Sau khi người dùng đồng ý, chạy:
```powershell
gh workflow run release.yml --ref main `
  -f version_code=<CODE> `
  -f version_name=<NAME> `
  -f upload_to_play=true `
  -f track=internal `
  -f release_status=<draft|completed> `
  -f release_notes_vi="<NOTES>"
```
Theo dõi trực tiếp đến khi hoàn tất:
```powershell
Start-Sleep -Seconds 5
$runId = (gh run list --workflow=release.yml --limit 1 --json databaseId --jq '.[0].databaseId')
gh run watch $runId --exit-status
```

### Bước 5 — Báo cáo nghiệm thu (Proof)
- Gửi link run GitHub Actions, commit SHA, `version_code` / `version_name`.
- Kiểm tra log bước `Upload signed AAB and mapping to Google Play`:
  - **Nếu đã có secret `PLAY_SERVICE_ACCOUNT_JSON`:** Xác nhận `.aab` + `mapping.txt` + `whatsnew-vi-VN` đã lên thẳng Play Console (`internal`/`alpha`), nhắc người dùng mở Play Console để kiểm tra/publish (nếu `draft`).
  - **Nếu chưa cấu hình `PLAY_SERVICE_ACCOUNT_JSON`:** Workflow vẫn build xanh và xuất artifact; hướng dẫn tải artifact hoặc hoàn tất mục 5 trong `docs/play-store/release-signing.md` để bật auto-upload.
