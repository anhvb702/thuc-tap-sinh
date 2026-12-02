# Module Spec: Navigation Deep Link & Floating Shopping Queue (`U11-01`)

## 1. Hard Rule: 100% Deep Link Navigation
- Mọi chuyển màn hình trong ứng dụng (bottom bar, Home, Tủ lạnh, Món ăn, Thực đơn tuần, nút nổi, Floating Box, dialog, thông báo) **bắt buộc** đi qua một cửa duy nhất: `AppDeepLink.toUri(route)` → `AppDeepLink.parse(uri)` → `AppNavReducer.reduce(state, route)`.
- Không gán tay `currentTab =` hay `fullScreenRoute =` trong `MainScaffold.kt` (được bảo vệ bởi unit test quét source `DeepLinkHardRuleTest`).
- `DeepLinkRequest` dùng `Channel<AppRoute>(Channel.UNLIMITED)` để không rơi sự kiện khi hai deep link đến liên tiếp.

### Danh sách Deep Link (`yourrefri://...`)
| Route | URI | Ghi chú |
|---|---|---|
| `AppRoute.Home` | `yourrefri://home` | Tab Trang chủ |
| `AppRoute.Pantry` | `yourrefri://pantry` | Tab Tủ lạnh |
| `AppRoute.Recipes` | `yourrefri://recipes` | Tab Món ăn |
| `AppRoute.Settings` | `yourrefri://settings` | Tab Cài đặt |
| `AppRoute.WeeklyPlan` | `yourrefri://weekly` | Toàn màn Thực đơn tuần |
| `AppRoute.Shopping` | `yourrefri://shopping` | Toàn màn Đi chợ (tự bật `shoppingQueuePinned`) |
| `AppRoute.ShoppingQueue` | `yourrefri://shopping/queue` | Mở Floating Box đi chợ nhanh (tự bật `shoppingQueuePinned`) |
| `AppRoute.CookHistory` | `yourrefri://history` | Màn Đã nấu |
| `AppRoute.RecipeDetail(id)` | `yourrefri://recipe/<id>` | Chi tiết công thức |
| `AppRoute.HandsFreeCook(id)` | `yourrefri://cook/<id>` | Nấu rảnh tay |

## 2. Trạng thái Điều hướng (`AppNavState` & `AppNavReducer`)
- Tập trung tại `composeApp/src/main/kotlin/com/loitu/yourrefri/navigation/AppNavState.kt`.
- Giữ một `AppNavState` immutable duy nhất (`tab`, `fullScreenRoute`, `openedRecipeId`, `handsFreeRecipeId`, `showHistory`, `shoppingQueueExpanded`, `shoppingQueuePinned`, `backStack`).
- Một `BackHandler` duy nhất xử lý theo thứ tự ưu tiên: đóng Floating Box (`shoppingQueueExpanded`) → đóng màn toàn phần / chi tiết / nấu rảnh tay / lịch sử → về tab gốc.

## 3. Nút nổi & Floating Box Đi chợ 1 tay (`ShoppingQueueOverlay.kt`)
- **Vị trí thống nhất:** Cố định góc dưới ở mọi tab chính (mặc định `BottomEnd`, ngay trên thanh bar), có nút nhỏ đổi nhanh trái/phải (`QueueSide.END` ↔ `QueueSide.START`, lưu `SharedPreferences`).
- **Tự bật / Tự ẩn:** Tự ghim (`shoppingQueuePinned = true`, lưu `SharedPreferences`) khi chốt Thực đơn tuần hoặc mở `yourrefri://shopping` / `yourrefri://shopping/queue`. Tự ẩn khi đang nấu rảnh tay, màn chúc mừng, hết món cần mua, hoặc người dùng chủ động ẩn.
- **Floating Box (`AnimatedContent`: Pill ↔ Card):**
  - Chiều cao tối đa `55%` màn hình (`LazyColumn`), bo góc `24.dp`, ẩn các FAB nền khi mở để không đè nhau, chừa khoảng trống cho Snackbar `"Hoàn tác"`.
  - **Header:** `"Đi chợ nhanh · còn N món"`, nút đổi bên trái/phải, nút `"Mở toàn bộ"` (`yourrefri://shopping`), nút thu gọn.
  - **Danh sách tick 1 chạm (mỗi dòng ≥ `48.dp`):** Tên món + định lượng gọn từ PR #138 (`formatQueueMeasures(totalMeasures)`, tối đa 2 đơn vị). Tick món dùng tập `boughtIds` tách riêng với `uncheckedIds`: gạch ngang & giữ lại tại chỗ.
  - **Sticky CTA:** `"Cất N món vào tủ lạnh"` → gọi `stockIngredients(boughtIds)` (nếu chưa tick món nào thì cất toàn bộ danh sách đang hiển thị hoặc khóa nút cho rõ — ưu tiên: khi có món đã tick thì nút `"Cất K món đã chọn vào tủ"`, chưa tick thì `"Cất tất cả N món vào tủ"`), chạy `FlyToFridgeOverlay`, hiện snackbar `"Đã cất X món vào tủ lạnh"`, xóa `boughtIds` đã cất.
