# 01 Idea Brief — YourRefri Google Play Store Readiness

## Objective
Đưa repository **YourRefri** (`com.loitu.yourrefri`, KMM / Compose Multiplatform Android app) từ trạng thái Debug CI lên trạng thái **sẵn sàng phát hành Google Play Store** (đủ điều kiện kỹ thuật build `.aab` ký số chuẩn API 36 + đầy đủ bộ tài liệu chuẩn bị trên Play Console).

## Audit Findings (Hiện trạng sau khi clone `anhvb702/thuc-tap-sinh`)
- **Đã đạt:** `applicationId = "com.loitu.yourrefri"`, gỡ `AD_ID` (`tools:node="remove"`), `google_analytics_adid_collection_enabled = false`, `allowBackup="false"`, `backup_rules` & `data_extraction_rules`, adaptive icon `@mipmap/ic_launcher`, `.gitignore` chặn keystore/secrets/google-services.json, CI debug APK.
- **Còn thiếu / cần sửa về kỹ thuật:**
  1. **SDK & AGP:** `gradle/libs.versions.toml` đang để `agp = "8.3.2"`, `android-compileSdk = "34"`, `android-targetSdk = "34"`, `gradle-wrapper.properties` đang dùng Gradle `8.5`, `kotlin = "2.2.20"`. Cần nâng `compileSdk = 36`, `targetSdk = 36`, và nâng AGP + Gradle wrapper lên phiên bản tương thích API 36 & Kotlin 2.2.20 (ví dụ AGP `8.9.1` hoặc `8.10.x` + Gradle `8.11.1` / `8.13`).
  2. **Release Signing & Versioning:** `composeApp/build.gradle.kts` chưa có `signingConfigs.release` đọc từ `local.properties` / biến môi trường (`KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) với fallback an toàn khi chưa có keystore (không làm vỡ debug build / CI không có secret). `versionCode = 1` và `versionName = "1.0"` đang hardcode — cần hỗ trợ override qua Gradle property / env (`VERSION_CODE`, `VERSION_NAME`) đồng thời giữ mặc định rõ ràng.
  3. **R8 / ProGuard & Resource Shrinking:** `buildTypes.release` đang để `isMinifyEnabled = false`, chưa có `isShrinkResources = true`, và chưa có file `composeApp/proguard-rules.pro` (cần rule bảo vệ `kotlinx.serialization`, SQLDelight, Firebase / Crashlytics / App Check / Remote Config / AI Logic, Compose, và reflection `DebugAppCheckProviderFactory` nếu cần).
  4. **SplashScreen API (Android 12+) & Edge-to-Edge (Android 15/16):**
     - `AndroidManifest.xml` dùng `@android:style/Theme.Material.Light.NoActionBar`, chưa có `androidx.core:core-splashscreen` + theme `Theme.YourRefri.Splash` / `Theme.YourRefri` trong `res/values/themes.xml`.
     - `MainActivity.kt` chưa gọi `installSplashScreen()` và `enableEdgeToEdge()` (và đồng bộ `SystemBarStyle` theo `darkTheme`). `MainScaffold` đã dùng `Scaffold` + `CircleTabBar` có `navigationBarsPadding()`, `HandsFreeCookScreen` có `statusBarsPadding()` + `navigationBarsPadding()`; cần kiểm tra màn hình nào thiếu status bar / nav bar insets (ví dụ `DatabaseTooNewNotice`).
  5. **Build `.aab` & CI Release Workflow:** `.github/workflows/android-ci.yml` chỉ chạy debug APK. Cần thêm job / workflow hỗ trợ build `bundleRelease` (`.aab`) có điều kiện giải mã keystore + `google-services.json` từ GitHub Secrets (hoặc kiểm tra unsigned/signed bundleRelease an toàn), đồng thời bảo đảm CI `test-and-build` vẫn luôn xanh trên PR không có secrets.
  6. **Tài liệu Google Play Console (`docs/play-store/`):** Bổ sung sẵn bộ mẫu/hướng dẫn chuẩn để chủ dự án nộp lên Play Console:
     - Privacy Policy tiếng Việt + tiếng Anh (phản ánh đúng quyền `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `INTERNET`, dữ liệu local-first, Firebase Crashlytics/Analytics/AI Logic).
     - Hướng dẫn khai báo Data Safety & giải trình quyền nhạy cảm.
     - Checklist Store Listing (Icon 512x512, Feature Graphic 1024x500, screenshots, short/full description, Content Rating, Closed Testing 12 tester / 14 ngày).
     - Hướng dẫn tạo Upload Keystore local & cấu hình GitHub Secrets + `google-services.json`.

## Environment Constraints
- OS: Windows PowerShell 5.1.
- JDK 21: `C:\Users\loitu\.gradle\jdks\azul_systems__inc_-21-amd64-windows.2`
- Android SDK: `C:\Users\loitu\AppData\Local\Android\Sdk` (đã cài sẵn `platforms/android-36`, `platforms/android-37.0`, `build-tools/35.0.0`, `build-tools/36.0.0`).
- Luôn chạy Gradle với `--no-configuration-cache --max-workers=1`, không commit `local.properties` hay keystore/secrets.
- Flow làm việc: `multi-agent-orchestrator` (`.agents/pipeline/`, `verify_ledger.tsv`, `state.json`, `dispatch.ps1`).
