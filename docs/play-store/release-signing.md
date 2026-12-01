# Hướng dẫn Upload Keystore, Signing & GitHub Secrets — YourRefri

Tài liệu này hướng dẫn cách tạo khóa ký **Upload Keystore**, cấu hình ký bản Release (`.aab`) ở máy cá nhân và trên GitHub Actions mà **tuyệt đối không commit bí mật lên Git**.

## 1. Tạo Upload Keystore trên máy Windows
Chạy trong PowerShell (thư mục bất kỳ **nằm ngoài** repo, ví dụ `C:\Users\<ban>\secrets\yourrefri\`):

```powershell
mkdir "$HOME\secrets\yourrefri" -Force
keytool -genkeypair -v `
  -keystore "$HOME\secrets\yourrefri\yourrefri-upload.jks" `
  -storetype JKS `
  -keyalg RSA -keysize 2048 -validity 10000 `
  -alias yourrefri-upload
```

> **Sao lưu khóa:** Lưu bản sao `yourrefri-upload.jks` cùng mật khẩu và alias ở nơi an toàn (trình quản lý mật khẩu / ổ mã hóa). Nếu mất Upload Key, bạn vẫn có thể xin Google Play đặt lại Upload Key vì ứng dụng dùng **Play App Signing**.

## 2. Cấu hình build Release trên máy cá nhân
`composeApp/build.gradle.kts` đọc thông tin ký theo thứ tự ưu tiên **Gradle property (`-P...` hoặc `%USERPROFILE%\.gradle\gradle.properties`) → Biến môi trường**, và **không** đọc `local.properties`.

Thêm vào `%USERPROFILE%\.gradle\gradle.properties` (tuyệt đối không ghi vào `gradle.properties` của repo):

```properties
KEYSTORE_FILE=C:/Users/<ban>/secrets/yourrefri/yourrefri-upload.jks
KEYSTORE_PASSWORD=<mat-khau-keystore>
KEY_ALIAS=yourrefri-upload
KEY_PASSWORD=<mat-khau-key>
```

Đặt `composeApp/google-services.json` (tải từ Firebase Console, đã bị `.gitignore` chặn) rồi chạy build `.aab`:

```powershell
.\gradlew.bat :composeApp:bundleRelease -PVERSION_CODE=1 -PVERSION_NAME=1.0.0 --no-configuration-cache --max-workers=1
```

Kiểm tra chữ ký của file `.aab` đầu ra (`composeApp/build/outputs/bundle/release/composeApp-release.aab`):

```powershell
jarsigner -verify -verbose -certs composeApp\build\outputs\bundle\release\composeApp-release.aab
```

File deobfuscation R8 để tải kèm lên Play Console nằm tại:
`composeApp/build/outputs/mapping/release/mapping.txt`

## 3. Cấu hình GitHub Secrets cho workflow `.github/workflows/release.yml`
Chuyển file `.jks` và `google-services.json` sang Base64 trên PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\secrets\yourrefri\yourrefri-upload.jks")) | Set-Clipboard
```

Tạo đủ 5 Repository Secrets trong **GitHub → Settings → Secrets and variables → Actions**:
1. `KEYSTORE_BASE64`: nội dung Base64 của file `.jks`.
2. `KEYSTORE_PASSWORD`: mật khẩu keystore.
3. `KEY_ALIAS`: alias của khóa (ví dụ `yourrefri-upload`).
4. `KEY_PASSWORD`: mật khẩu key.
5. `GOOGLE_SERVICES_JSON_BASE64`: nội dung Base64 của `composeApp/google-services.json`.

Khi cần phát hành bản mới: chạy tay workflow **Android Release AAB** (`workflow_dispatch`, nhập `version_code` tăng dần và `version_name`). Workflow sẽ tự xác minh `jarsigner -verify` (đảm bảo `jar verified.`) và xuất artifact gồm `.aab` + `mapping.txt`.

## 4. Đồng bộ SHA-256 cho Firebase App Check (Play Integrity)
Sau lần tải `.aab` đầu tiên lên Play Console:
1. Vào **Google Play Console → Setup → App signing → App signing key certificate**, sao chép **SHA-256 certificate fingerprint**.
2. Dán vào **Firebase Console → Project Settings → Your apps → YourRefri → Add fingerprint**.
3. Tải lại `google-services.json` mới (nếu thay đổi) và cập nhật secret `GOOGLE_SERVICES_JSON_BASE64`.
