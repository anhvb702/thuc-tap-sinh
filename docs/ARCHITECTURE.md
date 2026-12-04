# Kiến trúc YourRefri

> Cập nhật: 2026-12-04 · Xác minh tại 163a28a (v1.0.7)

Tài liệu này giải thích cấu trúc module, dữ liệu cục bộ, ranh giới mạng và bảo mật ở mức kỹ thuật. Hành vi người dùng xem [SPEC.md](../SPEC.md); điều hướng và hàng chờ đi chợ xem [navigation-and-shopping-queue.md](modules/navigation-and-shopping-queue.md); quyết định đã chốt xem [DECISIONS.md](../DECISIONS.md).

## Tech Stack

| Nhóm | Công nghệ và vai trò |
| --- | --- |
| Ngôn ngữ & nền tảng | Kotlin `2.2.20`, Kotlin Multiplatform (`:shared`, đích Android), JDK Temurin `21` trong CI và release, Gradle Wrapper `8.13`, Android Gradle Plugin (AGP) `8.11.1`. Android `minSdk 24`, `compileSdk 36`, `targetSdk 36`. |
| Giao diện (UI) | Compose Multiplatform `1.7.3` (Runtime, Foundation, Material 3, UI), AndroidX Activity Compose `1.9.3`, Lifecycle ViewModel Compose và Runtime Compose `2.8.4`, SplashScreen `1.0.1`. `FoodThumb` giải mã ảnh WebP không trong suốt bằng `RGB_565` và lưu ảnh đã giải mã trong `LruCache`. |
| Bất đồng bộ, thời gian & dữ liệu | `kotlinx-coroutines-core` `1.10.2`, `kotlinx-datetime` `0.7.1`, `kotlinx-serialization-json` `1.9.0`. |
| Cơ sở dữ liệu cục bộ | SQLDelight `2.1.0`, schema v10. Dùng `android-driver` trên thiết bị và `sqlite-driver` với `JdbcSqliteDriver` in-memory cho unit test trên JVM. |
| Mạng, AI & bảo mật | `java.net.HttpURLConnection` được bọc tại `core/network/HttpJsonClient.kt`. Firebase BOM `33.16.0` quản lý Firebase AI Logic (Gemini cho giọng nói và quét hóa đơn), App Check (Play Integrity cho release, Debug provider cho debug), Crashlytics, Analytics, Performance và Remote Config. Open-Meteo cung cấp thời tiết, Cloudflare Worker `yourrefri-dining` làm proxy cho Đi ăn ngoài. |
| Kiểm thử | `kotlin-test` `2.2.20`, JUnit `4.13.2`, `kotlinx-coroutines-test` `1.10.2`, AndroidX Test Runner `1.5.2`, AndroidX Test Ext JUnit `1.2.1` và Espresso `3.5.1`. Kiểm tra bổ trợ gồm `CleanArchitectureGuardTest`, `scripts/lint-copy.ps1` và `scripts/jev.ps1`. |
| CI/CD & phát hành | GitHub Actions chạy unit test hai module, build APK debug và AAB release chưa ký để kiểm R8 trong `android-ci.yml`. Workflow `release.yml` khởi chạy thủ công, tạo `.aab` đã ký, kiểm chữ ký bằng `jarsigner` và xuất `mapping.txt` của R8 theo định dạng ProGuard. Workflow tự tải AAB và mapping lên Google Play khi bật `upload_to_play` và có thông tin xác thực. Kênh mặc định là Internal Testing (`internal`), có thể chọn `alpha`. |

Nguồn cấu hình gồm [Gradle version catalog](../gradle/libs.versions.toml), [Gradle Wrapper](../gradle/wrapper/gradle-wrapper.properties), [Android CI](../.github/workflows/android-ci.yml) và [Android Release](../.github/workflows/release.yml).

## 1. Hai module và luồng phụ thuộc

```mermaid
flowchart TD
    subgraph APP[":composeApp · Android"]
        UI["ui/ · MainScaffold, màn Compose<br/>MVI: State / Action / Effect"]
        VM["ViewModel + StateFlow<br/>ViewModelProvider.Factory"]
        NAV["navigation/ · AppDeepLink, AppNavState"]
        DI["di/AppContainer · AppGraph (một bản mỗi tiến trình)"]
        GW["Platform gateways<br/>Voice · Receipt Vision · Thông báo · App Check · Vị trí"]
    end
    subgraph SHARED[":shared · KMM, không phụ thuộc Android UI"]
        DOM["domain/model · kiểu dữ liệu dùng chung"]
        LOGIC["feature/*/logic · hàm thuần, reducer, planner"]
        REPO["feature/*/data · repository SQLDelight"]
        DB[("SQLDelight · schema v10")]
    end
    UI --> VM
    NAV --> UI
    DI --> VM
    DI --> REPO
    VM -->|"đọc, gọi reducer"| LOGIC
    VM --> REPO
    GW --> VM
    REPO --> DB
    LOGIC --- DOM
```

- **`:shared`** chứa logic thuần và truy cập dữ liệu. `logic` chỉ là hàm thuần, không import SQLDelight. `data` là repository SQLDelight và sao lưu. Test `commonTest` cho logic; `androidUnitTest` cho SQLDelight bằng `JdbcSqliteDriver` in-memory.
- **`:composeApp`** chứa UI, ViewModel, navigation và các cổng nền tảng: giọng nói, quét hóa đơn, thông báo (`reminder/`), App Check, vị trí, thời tiết và Đi ăn ngoài. Telemetry nằm trong `telemetry/`.
- **Thời gian** luôn tiêm `kotlin.time.Clock` và `kotlinx.datetime.TimeZone`. `DefaultAppContainer` tạo `Clock.System` và `TimeZone.currentSystemDefault()` một lần rồi truyền vào repository và ViewModel (`di/AppContainer.kt`). Code nghiệp vụ không gọi giờ hệ thống trực tiếp.

### 1.1 DI và MVI

- `AppGraph.get(context)` là singleton theo tiến trình. Xoay màn hình không tạo driver SQLDelight mới.
- ViewModel nhận repository qua `ViewModelProvider.Factory`. Các factory dựng bằng `singleViewModelFactory { ... }`.
- Ví dụ Home: `homeViewModelFactory()` tạo `HomeViewModel(weatherRepository = ...)`. Trạng thái đi qua `StateFlow`; thao tác người dùng là Action; hiệu ứng một lần là Effect.
- Ngoại lệ đã biết: `PantryGridViewModel` được tạo bằng `remember` trong `MainScaffold`, chưa đi qua factory. Xem `HANDOFF.md`.
- Chữ hiển thị và quy tắc trình bày tách ra hàm thuần cạnh màn hình (`*Presentation.kt`, `*Copy.kt`) để test JVM.

### 1.2 Ranh giới được kiểm bằng test

`composeApp/src/test/.../architecture/CleanArchitectureGuardTest.kt` quét mã nguồn và fail nếu:

- `shared/src/commonMain/kotlin` import `android.`, `androidx.` hoặc `java.`.
- Package `domain` import `.data.`, `.ui.`, `.presentation.`, `android.`, `androidx.` hoặc `app.cash.sqldelight.`.
- Package `ui` import `com.google.firebase.`, `app.cash.sqldelight.`, `java.net.HttpURLConnection` hoặc `io.ktor.`.
- `java.net.HttpURLConnection` được import ngoài `core/network/`. Mọi HTTP của app đi qua `core/network/HttpJsonClient.kt`.

### 1.3 Điều hướng

Điều hướng dùng state trong `MainScaffold`, chưa dùng Navigation Compose. Có hai đường vào:

- **URI bên ngoài** (`yourrefri://...`): `AppDeepLink.parse` → `DeepLinkRequest.routes` → `navigateTo(route)` → `AppNavReducer.reduce`.
- **Điều hướng nội bộ**: nút và điểm vào gọi `navigateTo(AppRoute)` → `AppNavReducer.reduce`, không đi qua URI.

Bảng route, quy tắc whitelist ID, nút Quay lại và sơ đồ hàng chờ đi chợ nằm ở [docs/modules/navigation-and-shopping-queue.md](modules/navigation-and-shopping-queue.md).

### 1.4 Quy ước khi thêm feature

- Logic thuần vào `shared/.../feature/<tên>/logic`; repository SQLDelight vào `feature/<tên>/data`; model dùng chung vào `domain/model`.
- UI, ViewModel và cổng nền tảng vào `composeApp/.../feature/<tên>/ui` hoặc `data` tương ứng. Không import Firebase, SQLDelight hay `HttpURLConnection` vào `ui/`.
- Đăng ký repository và factory trong `AppContainer` để dùng chung một driver.
- Chữ hiển thị đặt trong hàm thuần `*Copy.kt` hoặc `*Presentation.kt` để test được trên JVM.

## 2. Dữ liệu cục bộ

### 2.1 SQLDelight, schema v10

Schema gồm bảng nền (`.sq`) và chín migration `1.sqm` → `9.sqm` (`shared/src/commonMain/sqldelight/.../db/migrations/`). Mỗi migration có test mở DB cũ.

| Nhóm | Bảng | Vai trò | Migration |
|---|---|---|---|
| Tủ lạnh | `PantryEntity` | Mục có/không trong tủ, ngày ghi nhận | nền |
| | `PantryQuantityEntity` | Số lượng khi lớn hơn 1 | 1 |
| | `PantryUnitEntity` | Đơn vị đếm | 2 |
| | `UserShelfEntity` | Hạn ước tính do người dùng chỉnh (`userShelfDays`) | nền |
| Nấu | `CookLogEntity` | Lịch sử đã nấu, ảnh tùy chọn (`photoUri`) | nền |
| | `CookLogMealEntity` | Bữa của lần nấu (trưa/tối) | 6 |
| | `FavoriteRecipeEntity` | Công thức yêu thích | 5 |
| | `UnlockedRecipeEntity` | Món đã mở khóa (gacha) | 9 |
| Thực đơn | `WeeklyMealPlanEntity` | Món theo ngày và bữa, khẩu phần | 3 |
| | `WeeklyMealPlanSettingsEntity` | Cài đặt tuần: mục tiêu, ưu tiên, đã bỏ chọn | 3, 7 |
| | `MealSlotToggleEntity` | Bật/tắt từng bữa theo ngày | 4 |
| Hồ sơ | `taste_profile` | Khẩu vị, kiểu món, nguyên liệu tránh, có trẻ nhỏ | 8 |
| Chưa dùng | `PantryCompartmentEntity`, `CustomRecipeEntity`, `ExtraShoppingItemEntity`, `LeftoverEntity` | Tạo trong `7.sqm`, không có file `.sq`, không thấy code đọc ghi. Đồ thừa hiện lưu thành mục tủ có `kind = leftover` (`PantryGridReducer`). `CustomRecipeEntity` có lẽ phục vụ món gia đình (R5), suy đoán từ tên | 7 |

- **Danh sách đi chợ không lưu bảng.** `buildWeeklyShoppingList` (`feature/recipe/logic/WeeklyMealPlanner.kt`) tính từ thực đơn và tủ mỗi lần dựng.
- **Cài đặt** gồm `taste_profile` và `WeeklyMealPlanSettingsEntity`. Phần cài đặt còn lại đi qua `DefaultSettingsPreferencesPort`.
- Thêm bảng người dùng phải đưa vào sao lưu (mục 2.3). Đổi schema phải có migration số kế tiếp: file mới là `10.sqm`, không sửa `1.sqm`–`9.sqm`.
- Mỗi migration có test mở DB cũ (`androidUnitTest`, `JdbcSqliteDriver` in-memory). Test này là bằng chứng nâng cấp không mất dữ liệu.

### 2.2 Bundle chỉ đọc

| Tài nguyên | Nội dung | Vị trí |
|---|---|---|
| `recipes.json` | 52 món; mỗi món có 6–7 bước; 167 mốc `stepMinutes` có phút, còn lại `null` (không có timer) | `composeApp/src/main/assets/` |
| `shelf_table.json` | 86 nguyên liệu (danh mục tủ) | `composeApp/src/main/assets/` và bản test `shared/src/commonMain/resources/` (sửa cả hai) |
| Ảnh món | 156 file WebP | `composeApp/src/main/assets/` |

- Công thức gia đình tự thêm chưa vào bundle và chưa có trong DB (R5). Bundle không ghi.
- `FoodThumb` (`ui/components/FoodThumb.kt`) đọc ảnh WebP/JPG bằng `RGB_565` để giảm một nửa RAM. Icon và PNG giữ `ARGB_8888`. Cache là `LruCache` với ngân sách tính theo `Runtime.maxMemory()`, và `inSampleSize` theo kích thước màn hình.

### 2.3 Sao lưu và khôi phục

- **Định dạng**: JSON `format = "yourrefri-backup"`. Bản hiện tại là `version = 2`; `version = 1` vẫn đọc được và không được chứa các trường mới (`BackupCodec`).
- **Giới hạn**: file import tối đa 2 MB, kiểm khi đọc stream (`MainActivity.kt`, hằng `MAX_BACKUP_BYTES`). `BackupCodec` giới hạn số phần tử: 2.000 mục tủ, 10.000 nhật ký, 1.000 bữa thực đơn; mỗi id tối đa 128 ký tự.
- **Kiểm dữ liệu**: `BackupCodec.validate` kiểm ngày ISO, bữa hợp lệ, khóa duy nhất, đơn vị thuộc `PANTRY_UNITS`. Trường không có trong `version = 1` bị từ chối khi bản cũ mang theo.
- **Khôi phục** (`PantryBackupRepository`): thay toàn bộ dữ liệu trong một `db.transaction`. Lỗi giữa chừng không để DB ở trạng thái nửa cũ nửa mới.
- Sao lưu tự động của Android đã tắt (`android:allowBackup="false"`, mục 4). Sao lưu JSON là đường đưa dữ liệu sang máy khác có trong app.

## 3. Mạng và ranh giới dữ liệu

### 3.1 Sơ đồ luồng

```mermaid
flowchart LR
    APP["YourRefri<br/>DefaultHttpJsonClient"]
    OM["Open-Meteo<br/>api.open-meteo.com"]
    WK["Cloudflare Worker yourrefri-dining<br/>v6 · ngoài repo Android"]
    OSM["OSM / Photon<br/>tìm quán quanh tọa độ"]
    OR["OpenRouter<br/>nhận tên quán"]
    FB["Firebase AI Logic<br/>Gemini gemini-2.5-flash-lite"]
    FBS["Firebase Analytics · Crashlytics<br/>Performance · Remote Config"]
    APP -->|"GET thời tiết · tọa độ thành phố"| OM
    APP -->|"POST · header X-Firebase-AppCheck"| WK
    WK --> OSM
    WK --> OR
    APP -->|"giọng nói · ảnh hóa đơn ≤ 2 MB"| FB
    APP -->|"sự kiện · crash · hiệu năng"| FBS
```

### 3.2 Ma trận ranh giới mạng

| Luồng | Dữ liệu gửi | Điều kiện kích hoạt | Đường lui offline/lỗi | Nguồn code | Ghi chú đối chiếu Data Safety |
|---|---|---|---|---|---|
| Thời tiết Open-Meteo | Tọa độ thành phố cài sẵn; không dùng vị trí máy | Trang chủ tải thời tiết | `runCatching` trả null, Trang chủ không hiện thời tiết | `feature/home/data/OpenMeteoWeatherRepository.kt` | Khớp dòng *Approximate location (Firebase/IP)*. Không đi qua Worker, không gắn App Check. |
| Đi ăn ngoài · vị trí | Tọa độ gần đúng của máy, hoặc tọa độ thành phố nếu không có vị trí | Bấm Đi ăn ngoài, có quyền `ACCESS_COARSE_LOCATION` | Thứ tự: vị trí mới (≤ 3 s) → vị trí gần nhất đã biết → thành phố đã chọn | `DiningWorkerClient.kt` (`resolveDiningLocation`, `fetchFreshCoarseLocation`) | Dòng *Approximate location: Yes / Shared: Yes* khớp. **Lệch:** Data Safety nói "last known, không bật GPS", nhưng code gọi `getCurrentLocation` trên FUSED, NETWORK rồi GPS khi provider bật. Xem mục 6. |
| Đi ăn ngoài · Worker | JSON `{lat, lng, filters}` (`buildDiningWorkerRequestBody`, không làm tròn) | Sau khi có tọa độ | Lỗi mạng → `Result.failure`; HTTP 429 → `NearbyDiningFallback` hiện thông báo thân thiện, đọc `Retry-After` | `DiningWorkerClient.kt`, `MainScaffold.kt` (dựng với `createAuthenticatedHttpJsonClient()`) | Worker chuyển tọa độ tới OSM/Photon; OpenRouter chỉ nhận tên quán. Data Safety ghi đúng hướng này. Xem mục 6 về nhà cung cấp tìm kiếm và thời hạn lưu phía Worker. |
| Gemini · giọng nói | Âm thanh ghi âm | Bấm micro và máy không dùng được nhận dạng offline; Firebase đã khởi tạo (`isCloudAiReady`) | Không có Firebase → chỉ dùng nhận dạng máy hoặc chạm lưới nguyên liệu | `feature/pantry/data/CloudSpeechVoiceEngine.kt` | Dòng *Voice recordings*: Collected Yes, Shared No. Mục *Ephemeral* phụ thuộc gói Gemini API, chưa chốt. |
| Gemini · quét hóa đơn | Ảnh JPEG đã giảm mẫu (cạnh dài ≤ 1280 px, nén, trần 2 MB) | Bấm *Quét ảnh* và chọn ảnh | Ảnh lớn hơn 2 MB → không gửi; Firebase chưa có → nhập tay | `feature/pantry/data/ReceiptVisionScanner.kt` (`FirebaseReceiptVisionScanner`) | Dòng *Photos*: Collected Yes, Shared No. Câu "không lưu trên máy chủ" là tuyên bố phía dịch vụ, cần bằng chứng riêng. |
| Firebase telemetry | Sự kiện màn hình và tương tác, crash, hiệu năng, Installation ID | Chỉ khi có `google-services.json` (`FirebaseApp.getApps` khác rỗng) | `NoOpTelemetryPort`; app vẫn chạy đầy đủ | `telemetry/FirebaseTelemetryPort.kt`, `telemetry/AppRemoteConfig.kt` | Khớp các dòng *Crash logs*, *Diagnostics*, *App interactions*. `AD_ID` đã gỡ. |
| Firebase App Check | Token App Check qua header `X-Firebase-AppCheck` gửi kèm request tới Worker | Firebase đã khởi tạo; lấy token trong 2,5 s | Không có token → gửi không header; không chặn request | `core/network/AppCheckTokenProvider.kt`, `MainActivity.kt` (`installAppCheck`) | Dòng *Device or other IDs* (fraud prevention). Bản debug dùng debug provider; bản phát hành dùng Play Integrity. Worker có xác minh token hay không là việc phía Worker, không có bằng chứng trong repo. |
| Dữ liệu tủ, công thức, lịch sử | Không gửi | Luôn cục bộ | Không cần mạng | `shared/.../sqldelight`, `PantryBackupRepository` | Mục *Local-only*, *No* ở cả Collected và Shared. |

**Thứ tự vị trí Đi ăn ngoài** (đã đối chiếu code): vị trí gần đúng mới → vị trí gần nhất đã biết → thành phố dự phòng. Khi dùng thành phố, `fallbackCityHint` tạo nhãn minh bạch "Đang tìm quanh trung tâm ...".

**Phía app gắn App Check:** chỉ `createAuthenticatedHttpJsonClient()` gắn `X-Firebase-AppCheck`, và chỉ `MainScaffold` dùng client này cho Worker. `DiningWorkerClient()` với tham số mặc định **không** gắn App Check. Khi tạo client mới, phải dùng factory có App Check.

**Cấu hình Worker** (ngoài repo Android) được vận hành ở Cloudflare Worker v6. Repo chỉ giữ URL `DINING_WORKER_URL`.

### 3.3 Cứng hóa HTTP

- Cap 64 KB (65.536 ký tự) cho mỗi response; vượt quá thì báo lỗi, không cắt im lặng (`HttpJsonClient.kt`).
- `instanceFollowRedirects = false`: không tự theo redirect.
- Timeout: kết nối 5 s, đọc 8 s mặc định; Open-Meteo 6 s/6 s.
- HTTP 429 → `HttpRateLimitedException` kèm `Retry-After`; `NearbyDiningFallback` xử lý riêng loại lỗi này.
- User-Agent cố định `YourRefri/1.0`, không gửi tài khoản hay định danh người dùng.

### 3.4 Khi thêm một luồng mạng mới

1. Gọi qua `HttpJsonClient`, không mở `HttpURLConnection` trực tiếp.
2. Chọn client có hoặc không gắn App Check, và ghi lựa chọn đó vào ma trận 3.2.
3. Định nghĩa đường lui offline và thông báo lỗi người dùng thấy. Mạng không phải điều kiện để dùng app.
4. Khai báo dữ liệu gửi đi trong `data-safety.md` trước khi phát hành.
5. Nếu dữ liệu có liên quan an toàn thực phẩm hoặc hạn dùng, giữ chữ "ước tính" và không khẳng định an toàn.

## 4. Quyền Android và cấu hình manifest

Nguồn: `composeApp/src/main/AndroidManifest.xml`.

| Quyền / cấu hình | Mục đích | Đường lui khi từ chối |
|---|---|---|
| `INTERNET` | Thời tiết, Worker, Firebase | Các tính năng bổ trợ mạng ẩn hoặc báo lỗi nhẹ |
| `RECORD_AUDIO` | Nghe tên nguyên liệu | Chạm lưới hoặc gõ tay |
| `POST_NOTIFICATIONS` (Android 13+) | Tối đa 1 thông báo cục bộ mỗi ngày | Trang chủ vẫn hiện đầy đủ |
| `RECEIVE_BOOT_COMPLETED` | Lên lịch lại `AlarmManager` sau khởi động | Lịch được lên lại khi mở app |
| `ACCESS_COARSE_LOCATION` | Chỉ cho Đi ăn ngoài | Dùng thành phố đã chọn |
| `AD_ID`, `ACCESS_ADSERVICES_*` | **Gỡ** bằng `tools:node="remove"` | — |
| `android:allowBackup="false"` | Không sao lưu tự động lên đám mây | Dùng sao lưu JSON trong app |
| `google_analytics_adid_collection_enabled = false` | Tắt thu AD_ID cho Analytics | — |
| `<queries>` `RecognitionService` | Nhận diện dịch vụ giọng nói hệ thống | — |
| Intent filter `yourrefri://` | Deep link (mục 1.3) | — |
| `ReminderRescheduleReceiver` | BOOT, TIME_SET, TIMEZONE_CHANGED, MY_PACKAGE_REPLACED | — |

### 4.1 Thông báo cục bộ

- Code ở `composeApp/.../reminder/` (`ReminderScheduler`, `ReminderReceiver`, `ReminderRescheduleReceiver`). Nội dung và giờ tính nằm trong `:shared` `feature/notice/logic` (`planDailyNotice`, `nextReminderTrigger`, `reminderTimeFor`).
- Tối đa một thông báo mỗi ngày. Giờ đang là 17:30 ngày thường; đổi mặc định 16:00 và cho chỉnh giờ là quyết định đã chốt (Q5, R0-02).
- Không phụ thuộc thông báo: Trang chủ luôn hiện nội dung khi mở app, dù OS chặn thông báo.
- Lên lịch lại sau khởi động máy, đổi giờ hệ thống và đổi múi giờ.

**Lớp cứng hóa khác:**

- Deep link: scheme và host không phân biệt hoa thường; ID công thức phải khớp `^[A-Za-z0-9_-]{1,64}$`; ID có `?`, dấu `/`, khoảng trắng hoặc `%` bị từ chối (`AppDeepLink.kt`).
- Thông báo dùng `AlarmManager.setAndAllowWhileIdle`, không dùng exact alarm và không xin `SCHEDULE_EXACT_ALARM`. Giờ tính trong `:shared` (`planDailyNotice`, `nextReminderTrigger`).
- Không lưu khóa API trong mã. Firebase đọc cấu hình từ `google-services.json` (không commit).
- App Check cài trong `installAppCheck`; thiếu cấu hình thì bỏ qua và không crash.

## 5. Build, CI và phát hành

- Lệnh build, test và quy trình mỗi task: [CLAUDE.md](../CLAUDE.md). Toolchain theo `DECISIONS.md` (Q29).
- Phân tầng test: `:shared:testDebugUnitTest` cho logic và SQLDelight; `:composeApp:testDebugUnitTest` cho presentation, ViewModel, theme và các test kiến trúc. Spec từng task ở `docs/tests/`.
- CI: [.github/workflows/android-ci.yml](../.github/workflows/android-ci.yml) chạy trên push vào `main` và `feat/**`, PR vào `main`, và thủ công. Chạy test `:shared` và `:composeApp`, `assembleDebug`, `bundleRelease`.
- Phát hành: [.github/workflows/release.yml](../.github/workflows/release.yml) (*Android Release AAB*, `workflow_dispatch`). Workflow kiểm `jarsigner -verify`, xuất `.aab` và `mapping.txt`, và tự đẩy lên kênh `internal`/`alpha` khi có secret `PLAY_SERVICE_ACCOUNT_JSON`. Không đẩy thẳng `production`.
- Ký, secret và đồng bộ SHA-256 cho App Check: [docs/play-store/release-signing.md](play-store/release-signing.md).
- Khai báo Data Safety và quyền: [docs/play-store/data-safety.md](play-store/data-safety.md).

## 6. Điểm lệch và việc còn mở

Các điểm này chưa được sửa trong tài liệu này. Lead quyết định xử lý riêng.

1. **Vị trí cho Đi ăn ngoài.** Data Safety và phần mô tả quyền ghi "last known, không bật GPS". Code gọi `getCurrentLocation` trên FUSED/NETWORK/GPS (Android 11+) trước khi đọc vị trí đã biết. Cần sửa mô tả hoặc sửa code.
2. **Nhà cung cấp tìm quán phía Worker.** Data Safety ghi OSM/Photon. Yêu cầu soạn tài liệu nhắc Serper; repo không có bằng chứng về Serper. Cần xác minh trên Worker v6.
3. **Thời hạn lưu và xác minh App Check phía Worker.** Repo không chứa bằng chứng. Cần ghi vào Data Safety khi có.
4. **Gói Gemini API** (zero-retention hay không) quyết định ô *Ephemeral* của giọng nói và ảnh hóa đơn. Chưa chốt.
5. **Bốn bảng từ `7.sqm`** (`PantryCompartmentEntity`, `CustomRecipeEntity`, `ExtraShoppingItemEntity`, `LeftoverEntity`) không có file `.sq` và chưa có code đọc ghi. Cần quyết định giữ, dùng hay bỏ trước R5.
6. **Client Đi ăn ngoài mặc định** không gắn App Check (mục 3.2). Chỉ `MainScaffold` đang dùng đúng cách.
7. **Số liệu bundle** (52 món, 86 nguyên liệu, 156 ảnh, 167 mốc phút) đã đếm lại tại 163a28a. Khi bundle đổi, cập nhật bảng mục 2.2.

## 7. Phạm vi không xác minh trong tài liệu này

- Tài liệu này không đổi mã, test hay script. Đối chiếu bằng đọc mã tại 163a28a, chưa chạy lại test hay build trong lượt viết này.
- Hành vi thật của Worker v6, gồm xác minh App Check, nhà cung cấp tìm kiếm và thời hạn lưu.
- Chính sách lưu trữ của Firebase AI Logic và Gemini với gói đang dùng.
- Số bản phát hành trên Play Console; `VERSION_NAME` mặc định trong Gradle là `1.0` nếu không truyền tham số. Nhãn v1.0.7 là phạm vi tài liệu, cần artifact hoặc log CI để xác nhận.
