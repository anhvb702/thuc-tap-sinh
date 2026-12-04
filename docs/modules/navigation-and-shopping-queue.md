# Điều hướng và hàng chờ đi chợ (`U11-01`–`U14-01`)

> Cập nhật: 2026-12-04 · Xác minh tại 686dd6a

## 1. Hai đường vào điều hướng

- **URI từ bên ngoài hoặc từ thông báo có gắn URI.** `MainActivity` chuyển `Intent.dataString` vào `DeepLinkRequest.requestUri` khi tạo mới Activity hoặc nhận `onNewIntent`. Luồng đi qua `AppDeepLink.parse` → `DeepLinkRequest.routes` → `navigateTo(route)` → `AppNavReducer.reduce`. Route hợp lệ được giao theo thứ tự qua `Channel<AppRoute>(Channel.UNLIMITED)`. URI bị từ chối trả về `null` và bị bỏ qua.
- **Điều hướng nội bộ theo `AppRoute`.** Các điểm vào như Thực đơn tuần, Danh sách đi chợ, nút **Cần mua** và **Đi ăn ngoài** gọi `navigateTo(AppRoute)`, rồi hàm này gọi reducer trực tiếp. `AppDeepLink.toUri` tạo URI từ route khi cần biểu diễn dưới dạng liên kết. Chuỗi `toUri → parse → reduce` trong bản tài liệu trước mô tả sai đường gọi nội bộ tại commit này.
- Thanh tab và một số lối tắt gọi `selectTab` của scaffold, rồi tới `AppNavReducer.selectTab`. Các thao tác quay lại hoặc đóng lớp phủ dùng hàm reducer tương ứng. Một số màn như chi tiết công thức, nấu rảnh tay và Đã nấu còn có trạng thái cục bộ.
- `DeepLinkHardRuleTest` bảo vệ quy tắc tránh gán trực tiếp tab và màn toàn phần trong `MainScaffold.kt`, kể cả ở các callback ngoài `navigateTo`. Test quét phép gán `currentTab =` và `fullScreenRoute =`, đồng thời kiểm tra scaffold đọc `navState.tab` và có lời gọi `AppNavReducer.`. Đây là kiểm tra mã nguồn có phạm vi cụ thể. Các hàm `selectTab`, `popBack` và thao tác đóng lớp phủ có thể gọi reducer ngoài `navigateTo`.
- Thông báo nhắc nấu hiện dùng `ReminderIntents.EXTRA_RECIPE_ID` trong `Intent`. `MainActivity` đưa ID này vào `ReminderOpenRequest` và scaffold dùng ID để mở nấu rảnh tay. Nhánh URI phía trên áp dụng khi intent có `dataString`.

## 2. Bảng route

| `AppRoute` | URI | Xử lý trong scaffold và reducer |
|---|---|---|
| `Home` | `yourrefri://home` | Chọn tab Trang chủ. |
| `Pantry` | `yourrefri://pantry` | Chọn tab Tủ lạnh. |
| `PantryAdd` | `yourrefri://pantry/add` | Chọn tab Tủ lạnh và mở toàn màn **Chọn đồ có sẵn**. |
| `Recipes` | `yourrefri://recipes` | Chọn tab Món ăn. |
| `Settings` | `yourrefri://settings` | Chọn tab Cài đặt. |
| `WeeklyPlan` | `yourrefri://weekly` | Mở toàn màn **Thực đơn cả tuần**, thu hộp **Cần mua**, giữ tab. |
| `Shopping` | `yourrefri://shopping` | Mở toàn màn **Danh sách đi chợ**, ghim nút nổi, thu hộp **Cần mua**, giữ tab. |
| `ShoppingQueue` | `yourrefri://shopping/queue` | Bỏ route toàn màn, đóng hộp Đi ăn ngoài, ghim và mở hộp **Cần mua** nếu đủ điều kiện hiển thị, giữ tab. |
| `Dining` | `yourrefri://dining` | Bỏ route toàn màn, thu hộp **Cần mua** và bật hộp Đi ăn ngoài, giữ tab. |
| `CookHistory` | `yourrefri://history` | Bỏ route toàn màn, thu hộp **Cần mua**, đặt `showHistory`. Màn **Đã nấu** được hiển thị ở tab Trang chủ. |
| `RecipeDetail(recipeId)` | `yourrefri://recipe/<id>` | Chọn tab Món ăn và đặt `openedRecipeId` để mở chi tiết. |
| `HandsFreeCook(recipeId)` | `yourrefri://cook/<id>` | Bỏ route toàn màn, thu hộp **Cần mua**, giữ tab và đặt `handsFreeRecipeId`. Màn nấu mở khi tìm được công thức tương ứng. |

Bốn route chọn tab dùng `AppNavReducer.selectTab`, xóa route toàn màn, thu hộp **Cần mua** và đóng hộp Đi ăn ngoài. Trạng thái ghim được giữ.

Parser so scheme `yourrefri` và host không phân biệt hoa thường, bỏ phần từ `?` trở đi và bỏ dấu `/` cuối. Path còn lại phân biệt hoa thường. Với `recipe` và `cook`, ID phải khớp whitelist `^[A-Za-z0-9_-]{1,64}$` (1–64 ký tự ASCII gồm chữ cái, chữ số, gạch dưới hoặc gạch nối). Path được kiểm tra nguyên dạng, nên ID rỗng, dấu chấm, dấu gạch chéo bên trong, khoảng trắng và chuỗi mã hóa phần trăm đều bị từ chối. Whitelist kiểm tra cú pháp ID khi đọc URI. Việc tìm công thức diễn ra ở UI.

## 3. Trạng thái, nút Quay lại và thanh tab

- `AppNavState` giữ tab, route toàn màn, trạng thái ghim/mở hộp **Cần mua** và trạng thái hộp Đi ăn ngoài. `AppNavStateSaver` lưu tab và các cờ hộp qua xoay màn hình, bỏ route toàn màn khi khôi phục.
- Trong `AppNavReducer.popBack`, thứ tự là đóng hộp Đi ăn ngoài → thu hộp **Cần mua** → đóng màn toàn phần, luôn giữ tab. Scaffold có các `BackHandler` riêng cho Đã nấu, nấu rảnh tay, chi tiết công thức và màn chúc mừng.
- `CircleTabBar` nằm đè ở đáy scaffold. Thanh tab ẩn khi hiện màn nấu rảnh tay, màn chúc mừng, trạng thái Đã nấu, màn toàn phần hoặc chi tiết công thức ở tab Món ăn. Khi thanh tab hiện, đệm đáy cho nội dung dùng `84.dp` cộng inset điều hướng hệ thống.

## 4. Hàng chờ đi chợ

```mermaid
flowchart TD
    Weekly["Thực đơn cả tuần"] -->|"Chốt thực đơn & Đi chợ"| Shopping["Danh sách đi chợ · ghim nút nổi"]
    Shopping -->|Chốt đi chợ| Home["Trang chủ"]
    Home -->|Chạm nút Cần mua khi có món| Queue["Hộp Cần mua · đánh dấu món đã mua"]
    Queue -->|Thu gọn, chạm ngoài hoặc Back| Collapsed["Hộp thu gọn · nút vẫn ghim"]
    Collapsed -->|Chạm nút Cần mua| Queue
    Queue -->|Mở| Shopping
    Queue -->|Đã đi chợ xong khi có món đã chọn| Summary["Hộp Đã mua K món"]
    Summary -->|Quay lại, chạm ngoài hoặc Back| Queue
    Summary -->|Thêm thực phẩm vào tủ| Stock["Cất các món đã chọn và thu hộp"]
    Stock --> Remaining{"Còn món chưa chọn?"}
    Remaining -->|Có, giữ ghim| Collapsed
    Remaining -->|Không| Unpinned["Bỏ ghim nút Cần mua"]
    Queue -->|Xóa danh sách| Hidden["Ẩn nút và xóa dấu chọn"]
    Hidden -->|Hoàn tác, khôi phục dấu chọn| Collapsed
```

- **Danh sách đi chợ** dùng `WeeklyShoppingSection` với mục **Tuần này**, chỉnh khẩu phần và các dòng ảnh, tên, định lượng nếu có. **Chốt đi chợ** hiện khi có món cần mua và gọi `navigateTo(AppRoute.Home)`. Danh sách rỗng hiện **Đủ rồi**. Ghim được bật ngay khi mở route `Shopping`.
- **Nút Cần mua** ở góc trên phải, vùng nút tròn `48.dp` và huy hiệu tối đa `9+`. Nút hiện khi đã ghim, còn món để đếm và hộp chưa mở. Nút và hộp đều ẩn trên màn toàn phần, nấu rảnh tay, màn chúc mừng hoặc khi `showHistory` đang bật.
- Danh sách trong hộp gồm các món chưa có trong tủ hoặc còn thiếu số lượng. Số trên huy hiệu đếm ID khác nhau sau khi loại `weeklyMealPlanState.uncheckedIds`. Hộp dùng danh sách món cần mua trước bước loại ID đó. Khi danh sách món cần mua đã tính xong và rỗng, reducer thu hộp đang mở.
- Hộp căn giữa, nền phủ đen 30%, rộng tối đa `360.dp` và cao tối đa 62% vùng chứa. Hàng tiến độ hiển thị tỷ lệ đã chọn. Người dùng chạm cả dòng để đổi dấu, dùng **Chọn hết** hoặc **Bỏ chọn**, hoặc dùng **Mở** để về màn danh sách. `boughtIds` lưu bằng `rememberSaveable`, nên thu gọn hoặc mở lại màn danh sách vẫn giữ dấu chọn.
- Khi chưa chọn món, nút **Đã đi chợ xong** bị vô hiệu hóa. Khi có món đã chọn, nhãn có thêm `(K/N)` và mở hộp **Đã mua K món**, kèm tên, định lượng và lời nhắn nếu còn món chưa chọn. **Quay lại**, chạm ngoài hoặc Back đóng hộp tóm tắt, trở về hộp **Cần mua** với dấu chọn hiện tại.
- **Thêm thực phẩm vào tủ** gọi `stockIngredients` cho các món đã chọn theo số lượng còn thiếu, mỗi món ít nhất một đơn vị. Scaffold bỏ dấu chọn của các món vừa cất, thu hộp và giữ ghim nếu còn món chưa chọn. Danh sách hiển thị được tính lại theo dữ liệu tủ. Snackbar báo **Đã cất K món vào tủ lạnh**, cùng hiệu ứng bay về tab Tủ lạnh khi hệ thống bật chuyển động.
- **Xóa danh sách** thu hộp, bỏ ghim và xóa dấu chọn. Snackbar **Đã ẩn danh sách đi chợ** cho **Hoàn tác** trong 5 giây. Hoàn tác khôi phục dấu chọn và ghim nút.

## 5. Đi ăn ngoài

Ô **Đi ăn ngoài** ở Trang chủ gọi `navigateTo(AppRoute.Dining)`. Hộp lưu lựa chọn bộ lọc và khu vực vào `dining_filter`. Tìm gần nhà có thể yêu cầu vị trí gần đúng để lấy gợi ý qua `DiningWorkerClient`. Chọn ghim quán mở vị trí trên bản đồ. Khi dùng nhánh tìm qua bản đồ, scaffold gọi `openNearbyDiningMaps` rồi đóng hộp.

## 6. Mã nguồn và phạm vi test

- [MainScaffold.kt](../../composeApp/src/main/kotlin/com/loitu/yourrefri/ui/MainScaffold.kt), [MainActivity.kt](../../composeApp/src/main/kotlin/com/loitu/yourrefri/MainActivity.kt), [AppDeepLink.kt](../../composeApp/src/main/kotlin/com/loitu/yourrefri/navigation/AppDeepLink.kt) và [AppNavState.kt](../../composeApp/src/main/kotlin/com/loitu/yourrefri/navigation/AppNavState.kt) cho đường gọi, bảng route và chuyển trạng thái.
- [AppDeepLinkTest.kt](../../composeApp/src/test/kotlin/com/loitu/yourrefri/navigation/AppDeepLinkTest.kt) kiểm tra chuyển route sang URI rồi parse lại, một số URI sai và thứ tự giao route. [DeepLinkHardRuleTest.kt](../../composeApp/src/test/kotlin/com/loitu/yourrefri/navigation/DeepLinkHardRuleTest.kt) quét các phép gán trực tiếp trong scaffold.
- [ShoppingQueueOverlayTest.kt](../../composeApp/src/test/kotlin/com/loitu/yourrefri/ui/components/ShoppingQueueOverlayTest.kt) kiểm tra các hàm thuần cho huy hiệu, điều kiện hiện nút, dấu chọn, nhãn, số lượng cất và món còn lại. Wiring giao diện nằm trong [MainScaffold.kt](../../composeApp/src/main/kotlin/com/loitu/yourrefri/ui/MainScaffold.kt) và [ShoppingQueueOverlay.kt](../../composeApp/src/main/kotlin/com/loitu/yourrefri/ui/components/ShoppingQueueOverlay.kt).
