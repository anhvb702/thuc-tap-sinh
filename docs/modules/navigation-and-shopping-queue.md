# Module Spec: Navigation Deep Link & Floating Shopping Queue (`U11-01`, cập nhật `U12-01`)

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
| `AppRoute.Shopping` | `yourrefri://shopping` | Toàn màn Setup đi chợ (tự bật `shoppingQueuePinned`) |
| `AppRoute.ShoppingQueue` | `yourrefri://shopping/queue` | Mở Floating Box đi chợ nhanh (tự bật `shoppingQueuePinned`) |
| `AppRoute.CookHistory` | `yourrefri://history` | Màn Đã nấu |
| `AppRoute.RecipeDetail(id)` | `yourrefri://recipe/<id>` | Chi tiết công thức |
| `AppRoute.HandsFreeCook(id)` | `yourrefri://cook/<id>` | Nấu rảnh tay |

## 2. Trạng thái Điều hướng (`AppNavState` & `AppNavReducer`)
- Tập trung tại `composeApp/src/main/kotlin/com/loitu/yourrefri/navigation/AppNavState.kt`.
- Giữ một `AppNavState` immutable duy nhất (`tab`, `fullScreenRoute`, `shoppingQueueExpanded`, `shoppingQueuePinned`).
- Một `BackHandler` duy nhất xử lý theo thứ tự ưu tiên: đóng Floating Box (`shoppingQueueExpanded`) → đóng màn toàn phần → về tab gốc.

## 3. Thanh 4 tab nổi (`CircleTabBar`)
- `CircleTabBar` là overlay thật đặt ở `Alignment.BottomCenter` trong `Box` chính của `MainScaffold` (không còn nằm trong `Scaffold(bottomBar = ...)`), chỉ hiện khi `showBottomBar` (không nấu rảnh tay, không màn chúc mừng, không lịch sử, không màn toàn phần).
- Gọn hơn: `BarTop = 20.dp`, padding dọc `4.dp`. Nội dung bên dưới được chừa đệm đáy `FLOATING_TAB_BAR_INSET` (84.dp) + thanh điều hướng hệ thống, chỉ khi `showBottomBar`; nhờ vậy chữ cuối danh sách, các nút nổi Trang chủ, nút `Cần mua · N` và Snackbar đều nằm ngay phía trên thanh, không chồng nhau.

## 4. Luồng Setup đi chợ → Nút nổi → Tóm tắt (`U12-01`)
1. **Setup đi chợ** (`WeeklyShoppingSection`, deep link `yourrefri://shopping`): chỉ còn danh sách món cần mua (ảnh, tên, định lượng/số bữa, badge định lượng) và nút **`Chốt đi chợ`** (`WEEKLY_SHOPPING_CONFIRM_BUTTON_LABEL`). Không còn box tóm tắt "X món cần mua…", không còn dòng "Đã đủ cho cả tuần", không còn Checkbox/gạch ngang từng dòng.
2. Bấm `Chốt đi chợ` → `navigateTo(AppRoute.Home)` (`yourrefri://home`). Route Shopping đã tự ghim nút nổi, nên về Trang chủ là thấy `Cần mua · N`.
3. Bấm nút nổi → `yourrefri://shopping/queue` mở **Floating Box**.
4. Trong Floating Box, tick 1 chạm; `boughtIds` giữ ở `MainScaffold` (`rememberSaveable`) nên thu gọn rồi mở lại vẫn còn dấu tick. `boughtIds` chỉ bị xóa với các món đã cất vào tủ, hoặc khi bấm `Không mua thêm nữa`.
5. Bấm `Đã đi chợ xong (K/N)` (mờ khi K = 0, kèm gợi ý `Chạm tick món bạn đã mua nhé`) → hộp **`Bạn đã mua những gì`** (`ShoppingPurchaseSummaryDialog`): liệt kê món đã tick + định lượng, dòng `Còn M món, mình giữ lại cho lần sau nhé.` nếu còn món, nút **`Thêm thực phẩm vào tủ`**. Chạm ngoài hoặc Back thì quay lại Floating Box để chỉnh.
6. `Thêm thực phẩm vào tủ` → `stockIngredients` cho đúng các món đã tick, bỏ các ID đó khỏi `boughtIds`, `AppNavReducer.afterStock(anythingLeft = M > 0)` (còn món thì giữ ghim), hiệu ứng `FlyToFridgeOverlay`, snackbar `Đã cất K món vào tủ lạnh`.
7. `Không mua thêm nữa` → xóa `boughtIds`, bỏ ghim nút nổi, đóng Floating Box.

## 5. Floating Box Đi chợ 1 tay (`ShoppingQueueOverlay.kt`)
- **Vị trí:** góc dưới ở mọi tab chính (mặc định `BottomEnd`, ngay trên thanh bar), nút nhỏ đổi trái/phải (`QueueSide`, lưu `rememberSaveable`).
- **Tự bật / Tự ẩn:** tự ghim khi mở `yourrefri://shopping` / `yourrefri://shopping/queue`. Tự ẩn khi đang nấu rảnh tay, màn chúc mừng, hết món cần mua, hoặc bấm `Không mua thêm nữa`.
- **Floating Box:** cao tối đa `55%` màn hình, bo góc `20.dp`. Header: `Cần mua · N`, đổi bên, thu gọn; hàng phụ: `Mở toàn bộ`, `Không mua thêm nữa`; tiến độ `Đã chọn K/N`.
- **Dòng món:** ≥ `48.dp`, 1 chạm cả dòng, Checkbox, `spacedBy(8.dp)`, định lượng `formatQueueMeasures` (tối đa 2 đơn vị).
- **Hàm thuần có test** (`ShoppingQueueOverlayTest`): `isShoppingDoneEnabled`, `shoppingQueueDoneLabel`, `shoppingQueueSummaryRemainingNote`, `shoppingQueueBoughtItems`, `shoppingQueueRemainingAfterStock`.
