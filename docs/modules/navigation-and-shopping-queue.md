# Module Spec: Navigation Deep Link & Floating Shopping Queue (`U11-01`, cập nhật `U12-01`, `U13-01`)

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
| `AppRoute.Dining` | `yourrefri://dining` | Hộp "Hôm nay ăn ngoài?" (`diningDialogOpen`), giữ tab hiện tại |
| `AppRoute.CookHistory` | `yourrefri://history` | Màn Đã nấu |
| `AppRoute.RecipeDetail(id)` | `yourrefri://recipe/<id>` | Chi tiết công thức |
| `AppRoute.HandsFreeCook(id)` | `yourrefri://cook/<id>` | Nấu rảnh tay |

## 2. Trạng thái Điều hướng (`AppNavState` & `AppNavReducer`)
- Tập trung tại `composeApp/src/main/kotlin/com/loitu/yourrefri/navigation/AppNavState.kt`.
- Giữ một `AppNavState` immutable duy nhất (`tab`, `fullScreenRoute`, `shoppingQueueExpanded`, `shoppingQueuePinned`, `diningDialogOpen`).
- Một `BackHandler` duy nhất xử lý theo thứ tự ưu tiên: đóng hộp Ăn ngoài (`diningDialogOpen`) → đóng Floating Box (`shoppingQueueExpanded`) → đóng màn toàn phần → về tab gốc.

## 3. Thanh 4 tab nổi (`CircleTabBar`)
- `CircleTabBar` là overlay thật đặt ở `Alignment.BottomCenter` trong `Box` chính của `MainScaffold` (không còn nằm trong `Scaffold(bottomBar = ...)`), chỉ hiện khi `showBottomBar` (không nấu rảnh tay, không màn chúc mừng, không lịch sử, không màn toàn phần).
- Gọn hơn: `BarTop = 20.dp`, padding dọc `4.dp`. Nội dung bên dưới được chừa đệm đáy `FLOATING_TAB_BAR_INSET` (84.dp) + thanh điều hướng hệ thống, chỉ khi `showBottomBar`; nhờ vậy chữ cuối danh sách, các nút nổi Trang chủ, nút tròn `Cần mua` và Snackbar đều nằm ngay phía trên thanh, không chồng nhau.

## 4. Luồng Setup đi chợ → Nút nổi → Tóm tắt (`U12-01`)
1. **Setup đi chợ** (`WeeklyShoppingSection`, deep link `yourrefri://shopping`): chỉ còn danh sách món cần mua (ảnh, tên, định lượng/số bữa, badge định lượng) và nút **`Chốt đi chợ`** (`WEEKLY_SHOPPING_CONFIRM_BUTTON_LABEL`). Không còn box tóm tắt "X món cần mua…", không còn dòng "Đã đủ cho cả tuần", không còn Checkbox/gạch ngang từng dòng.
2. Bấm `Chốt đi chợ` → `navigateTo(AppRoute.Home)` (`yourrefri://home`). Route Shopping đã tự ghim nút nổi, nên về Trang chủ là thấy nút tròn `Cần mua` ở góc trên-phải.
3. Bấm nút nổi → `yourrefri://shopping/queue` mở **Floating Box**.
4. Trong Floating Box, tick 1 chạm; `boughtIds` giữ ở `MainScaffold` (`rememberSaveable`) nên thu gọn rồi mở lại vẫn còn dấu tick. `boughtIds` chỉ bị xóa với các món đã cất vào tủ, hoặc khi bấm `Xóa danh sách`.
5. Bấm `Đã đi chợ xong (K/N)` (mờ khi K = 0, kèm gợi ý `Chạm tick món bạn đã mua nhé`) → hộp **`Đã mua K món`** (`ShoppingPurchaseSummaryDialog`): liệt kê món đã tick + định lượng, dòng `Còn M món, mình giữ lại cho lần sau nhé.` nếu còn món, nút **`Thêm thực phẩm vào tủ`**. Chạm ngoài hoặc Back thì quay lại Floating Box để chỉnh.
6. `Thêm thực phẩm vào tủ` → `stockIngredients` cho đúng các món đã tick, bỏ các ID đó khỏi `boughtIds`, `AppNavReducer.afterStock(anythingLeft = M > 0)` (còn món thì giữ ghim), hiệu ứng `FlyToFridgeOverlay`, snackbar `Đã cất K món vào tủ lạnh`.
7. `Xóa danh sách` → xóa `boughtIds`, bỏ ghim nút nổi, đóng Floating Box.

## 5. Nút tròn "Cần mua" & Floating Box căn giữa (`ShoppingQueueOverlay.kt`, `U13-01`)
- **Nút tròn:** `ShoppingQueueFloatingCircleButton` 48.dp ở `Alignment.TopEnd` (`statusBarsPadding`, top 10.dp, end 16.dp); huy hiệu `Terracotta` hiện `shoppingQueueBadgeText(n)` (`""` khi 0, `"9+"` khi > 9). Không còn đổi trái/phải (`QueueSide`, `toggleQueueSide` chỉ còn là hàm thuần có test).
- **Tự bật / Tự ẩn:** tự ghim khi mở `yourrefri://shopping` / `yourrefri://shopping/queue`. Tự ẩn khi đang nấu rảnh tay, màn chúc mừng, hết món cần mua, hoặc bấm `Xóa danh sách`.
- **Floating Box:** luôn căn giữa, scrim đen 30% phủ kín (chạm ngoài thu gọn), card bo `24.dp`, cao tối đa `62%`. Header nền `primarySoft`: vòng tròn giỏ, `Cần mua`, chip `K/N`, `Mở` (mở `yourrefri://shopping`), đóng; thanh tiến độ 4.dp ngay dưới.
- **Dòng món:** ≥ `48.dp`, bo `14.dp`, nền `primarySoft` 45% khi đã tick, 1 chạm cả dòng, Checkbox + `FoodThumb` 32.dp + tên + chip định lượng (`formatQueueMeasures`, tối đa 2 đơn vị).
- **Footer:** nút `shoppingQueueDoneLabel` full-width (mờ khi K = 0), `Xóa danh sách` (bỏ ghim, xóa tick).
- **Hộp `Đã mua K món`** (`ShoppingPurchaseSummaryDialog`): vòng tròn tích, danh sách ảnh + tên + chip định lượng, dòng `Còn M món…` nếu còn, nút `Thêm thực phẩm vào tủ` và `Quay lại`.
- **Hàm thuần có test** (`ShoppingQueueOverlayTest`): `shoppingQueueBadgeText`, `isShoppingDoneEnabled`, `shoppingQueueDoneLabel`, `shoppingQueueSummaryRemainingNote`, `shoppingQueueBoughtItems`, `shoppingQueueRemainingAfterStock`.

## 6. Ăn ngoài (`yourrefri://dining`, `U13-01`)
- Trang chủ luôn có hàng gọn `Ăn ngoài` (icon + chữ + mũi tên, ≥ 48.dp) dưới thẻ `Đã nấu`; thẻ gợi ý `NearbyDiningFallbackCard` hiện thêm khi `shouldShowNearbyDiningEntry` (tủ trống hoặc chưa nấu được món nào). Cả hai gọi `navigateTo(AppRoute.Dining)`.
- `NearbyDiningFilterDialog`: 8 chip `DiningFilterTag` chọn chồng (chip sáng: nền `primarySoft`, viền `primary` 1.5.dp, dấu `✓`); chế độ ăn chay chọn sẵn `Đồ chay`. Nút `Tìm quán gần nhà` → `composeNearbyDiningQuery(selected)` → `openNearbyDiningMaps` (geo, lùi về web) rồi `AppNavReducer.closeDining`.

## 7. Polish theo persona (`U14-01`)
- Floating Box: hàng phụ dưới thanh tiến độ có `Chọn hết` / `Bỏ chọn` (`toggleAllBoughtIds`, `selectAllQueueLabel`) và `Mở`; header chỉ còn tiêu đề, chip `K/N`, `×` để thoáng ở cỡ chữ 135%.
- `Xóa danh sách` hiện snackbar `Đã ẩn danh sách đi chợ` + `Hoàn tác` (5 giây): khôi phục `boughtIds` và `shoppingQueuePinned = true`.
- Hộp `Hôm nay ăn ngoài?`: bộ chip được lưu ngay khi bật/tắt (SharedPreferences `dining_filter`, `serializeDiningTags` / `parseDiningTags`); chip `maxLines = 2`.
- Nút tròn `Cần mua` dời lên `top = 6.dp, end = 12.dp` để không đè thẻ `nguyên liệu` ở Trang chủ.
