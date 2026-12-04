> Cập nhật: 2026-12-04 · Xác minh tại 163a28a (v1.0.7)

# Đặc tả hành vi YourRefri

## 1. Nguyên tắc sản phẩm và phạm vi hành vi

YourRefri giúp gia đình nhìn nhanh những gì đang có trong tủ, ưu tiên dùng đồ sẵn có và chọn món cho bữa tới. Các thao tác thường dùng có lối vào trực tiếp và nút cộng, trừ số lượng. [Định vị và chân dung gia đình](PRODUCT.md), [Thiết kế](DESIGN.md).

- **Offline-first.** Xem và sửa tủ, xem công thức, nấu, mở khóa món, lập thực đơn và đi chợ đều dùng dữ liệu trên máy. App không yêu cầu tài khoản. Dữ liệu tủ lưu trong SQLDelight và người dùng tự chọn nơi lưu bản sao JSON.
- **Hạn dùng là ước tính.** Mốc ngày giúp chọn món nên dùng trước. Khi đã qua mốc, lời nhắc là **Kiểm tra lại xem còn dùng được không**. Hạn ước tính không xác nhận thực phẩm an toàn.
- **Văn phong ấm và tôn trọng.** Lời nhắc ngắn, tránh gây áp lực và có đường lui. Danh sách từ và quy tắc văn phong nằm trong [CLAUDE.md](CLAUDE.md).
- **Mạng theo tính năng.** Thời tiết, tìm quán, nhận dạng ảnh và một số chế độ nhận dạng giọng nói có thể dùng mạng. Firebase cần cấu hình hợp lệ. Xem [Kiến trúc](docs/ARCHITECTURE.md) và [Data Safety](docs/play-store/data-safety.md).

Mốc xác minh trong tài liệu là cây mã nguồn và dữ liệu đóng gói tại `163a28a`. Tên màn và điểm vào theo cách chúng được nối trong app tại mốc này.

## 2. Ma trận tính năng v1.0.7

| Nhóm tính năng | Điểm vào | Hành vi quan sát được | Dữ liệu đọc–ghi | Mạng & đường lui offline | File nguồn / Test |
| --- | --- | --- | --- | --- | --- |
| Trang chủ | Tab Trang chủ | Tổng quan tủ, nhóm đồ cần dùng sớm, tối đa 3 gợi ý với một món hiện mỗi lần, ô **Đi ăn ngoài** và **Đã nấu**. Chạm món để mở chi tiết. | Đọc tủ, công thức đã mở và khẩu vị. | Gợi ý món chạy trên máy. Dòng thời tiết dùng Open-Meteo và có thể vắng. | [HomeScreen.kt][HomeScreen.kt], [RecipeRecommendationTest.kt][RecipeRecommendationTest.kt] |
| Đã nấu | Trang chủ → Đã nấu | Xem các lần nấu theo tuần. Hoàn thành món từ luồng nấu cập nhật lịch sử. | Đọc nhật ký nấu và thông tin bữa. | Cục bộ. | [CookHistoryScreen.kt][CookHistoryScreen.kt], [CookHistoryViewModelTest.kt][CookHistoryViewModelTest.kt] |
| Tủ lạnh | Tab Tủ lạnh | Lưới 2 cột ở cỡ chữ thường, tìm và lọc, chỉnh lượng, đơn vị và hạn ước tính. | Đọc danh mục và ghi trạng thái, lượng, đơn vị, hạn riêng theo món. | Cục bộ. | [PantryGridScreen.kt][PantryGridScreen.kt], [PantryGridColumnsTest.kt][PantryGridColumnsTest.kt] |
| Thêm tay và cất đồ thừa | Tủ lạnh → `+` → Chọn đồ / Tự tạo / Đồ thừa | Chọn nhiều món trong danh mục hoặc lưu một mục tự tạo. Có nhánh riêng để cất đồ đã nấu. | Đọc danh mục, ghi món đã chọn vào tủ hoặc thêm mục tự tạo. | Cục bộ. | [PantryGridDialogs.kt][PantryGridDialogs.kt], [PantryGridViewModelTest.kt][PantryGridViewModelTest.kt] |
| Quét hóa đơn | Tủ lạnh → `+` → Chọn đồ → Quét ảnh | Chụp ảnh hoặc chọn từ máy, xem món nhận ra, sửa lượng và xác nhận. | Đọc ảnh và danh mục, ghi tủ khi xác nhận. | Gemini qua Firebase AI Logic. Thiếu cấu hình, lỗi mạng hoặc không nhận ra món thì vẫn chọn tay tại màn này. | [ReceiptVisionScanner.kt][ReceiptVisionScanner.kt], [ReceiptVisionScannerTest.kt][ReceiptVisionScannerTest.kt] |
| Trợ lý giọng nói | Tủ lạnh → `+` → Trợ lý, khi khả dụng | Nói tên đồ, kiểm tra món đã nhận ra và chỉnh lượng trước khi thêm. | Dùng micro và danh mục, ghi tủ khi xác nhận. | Ưu tiên nhận dạng trên máy khi hỗ trợ. Dịch vụ hệ thống hoặc Gemini có thể dùng mạng. Có lối chọn tay. | [VoiceInput.kt][VoiceInput.kt], [VoiceInputRoutingTest.kt][VoiceInputRoutingTest.kt] |
| Kho món và yêu thích | Tab Món ăn | 52 món, gồm 30 món mở sẵn và 22 món bí ẩn. Lưới 2/3/4 cột theo chiều rộng. Có bộ lọc và thao tác yêu thích. | Đọc JSON đóng gói, tủ và ID mở khóa. Ghi ID món yêu thích. | Cục bộ. | [RecipeCookbook.kt][RecipeCookbook.kt], [ResponsiveLayoutTest.kt][ResponsiveLayoutTest.kt], [ShippedRecipeBundleTest.kt][ShippedRecipeBundleTest.kt] |
| Chi tiết món | Thẻ Trang chủ hoặc thẻ món đã mở | Xem nguyên liệu, thời gian, gia vị và cách nấu. Đổi khẩu phần để cập nhật định lượng hiển thị. | Đọc công thức và tủ. Khẩu phần đang xem thuộc trạng thái chi tiết. | Cục bộ. | [RecipeDetailScreen.kt][RecipeDetailScreen.kt], [ServingsDifficultyLabelTest.kt][ServingsDifficultyLabelTest.kt] |
| Nấu rảnh tay | Chi tiết món → Nấu rảnh tay | Xem từng bước, thời lượng có sẵn theo bước, gia vị và hàng đợi nhiều món. Hoàn tất để cập nhật tủ và nhật ký. | Đọc công thức và tủ. Giữ tiến độ phiên nấu, ghi nhật ký và lượng đã dùng. | Cục bộ. | [HandsFreeCookScreen.kt][HandsFreeCookScreen.kt], [HandsFreeStepsTest.kt][HandsFreeStepsTest.kt], [CookingQueueTest.kt][CookingQueueTest.kt] |
| Vòng quay món mới | Nút nổi trong Kho món | Nút hiện từ `0/5` khi còn món khóa. Mỗi 5 bữa ghi vào lịch sử cho một lượt mở món. | Đọc lịch sử, ghi ID và ngày mở khóa. | Cục bộ. | [CookbookRewardFabLogic.kt][CookbookRewardFabLogic.kt], [MysteryUnlockLogicTest.kt][MysteryUnlockLogicTest.kt] |
| Thực đơn tuần | Lối tắt Thực đơn tuần | Xem tuần, đổi thực đơn theo ngày và chuyển sang danh sách mua. | Đọc công thức đã mở, tủ, khẩu vị và tùy chọn tuần. Ghi lựa chọn thực đơn. | Cục bộ. | [WeeklyMealPlanContent.kt][WeeklyMealPlanContent.kt], [WeeklyMealPlanViewModelTest.kt][WeeklyMealPlanViewModelTest.kt] |
| Danh sách và hàng chờ đi chợ | Thực đơn → Chốt thực đơn & Đi chợ → Cần mua | Xem lượng thiếu, đánh dấu món đã mua, xác nhận cất đồ và giữ các món còn lại trong hàng chờ. | Đọc thực đơn, khẩu phần và lượng trong tủ. Ghi lượng thực phẩm vừa cất. | Cục bộ. | [ShoppingQueueOverlay.kt][ShoppingQueueOverlay.kt], [ShoppingQueueOverlayTest.kt][ShoppingQueueOverlayTest.kt] |
| Đi ăn ngoài | Trang chủ → Đi ăn ngoài | Chọn bộ lọc, tìm gợi ý gần nhà và mở ghim quán hoặc truy vấn trên bản đồ. | Đọc vị trí gần đúng hoặc thành phố dự phòng. Lưu bộ lọc và khu vực đã chọn. | Dining Worker cần mạng. Khi tìm lỗi hoặc không có kết quả, có lối **Mở Google Maps**. | [DiningWorkerClient.kt][DiningWorkerClient.kt], [NearbyDiningFallbackTest.kt][NearbyDiningFallbackTest.kt] |
| Nhắc nhở | Cài đặt → tùy chọn nhắc | Đặt lịch ngày thường, cuối tuần và lịch riêng cho Trưa/Tối. Mỗi bữa có **Nhắc nấu món** hoặc **Nhắc tìm quán**. | Ghi cấu hình cục bộ, đọc dữ liệu để tạo nội dung nhắc. | Đặt lịch trên máy. Quyền thông báo do Android quản lý. | [ReminderScheduler.kt][ReminderScheduler.kt], [ReminderReceiver.kt][ReminderReceiver.kt], [MealReminderPreferenceTest.kt][MealReminderPreferenceTest.kt] |
| Cài đặt | Tab Cài đặt | Chỉnh khẩu vị, giao diện và tùy chọn nhắc. | Đọc và ghi hồ sơ khẩu vị cùng tùy chọn thiết bị. | Cục bộ. | [SettingsScreen.kt][SettingsScreen.kt], [SettingsViewModelTest.kt][SettingsViewModelTest.kt] |
| Sao lưu và khôi phục | Cài đặt → dữ liệu | Xuất JSON qua trình chọn tệp. Khi nhập, app đọc và kiểm tra tệp rồi hỏi xác nhận khôi phục. | Bản xuất JSON v2. Đọc được v1. Ghi khôi phục trong transaction. | Dùng được với tệp lưu trên máy. | [BackupCodec.kt][BackupCodec.kt], [PantryBackupRepositoryTest.kt][PantryBackupRepositoryTest.kt] |

## 3. Bốn luồng cốt lõi

### 3.1. Tủ lạnh và hạn dùng ước tính

**Xem và sửa đồ đang có**

- Tab Tủ lạnh mở ở **Tất cả**. Số trên chip đếm món đang có. Các chip còn lại gồm **Dùng sớm**, **Ngăn mát**, **Ngăn đông**, **Đồ thừa** và **Gia vị**.
- **Dùng sớm** gom món có mốc ước tính trong 0–2 ngày và món đã qua mốc. Tìm kiếm lọc các thẻ theo tên.
- Lưới 2 cột ở cỡ chữ thường chuyển thành 1 cột từ `fontScale = 1.3`. Dòng hạn trên thẻ dùng `14sp`, màn có dòng **Hạn dùng là ước tính**.
- Chỉnh lượng bằng `−` và `+`, sửa số lượng hoặc đổi đơn vị ngay từ món trong tủ. Khi bỏ món hoặc giảm về 0, app có thể cho hoàn tác.
- Mốc ước tính dựa vào ngày đánh dấu có và số ngày áp dụng cho món. Hạn riêng đã lưu được ưu tiên trước hạn mặc định từ danh mục. Sửa hạn áp dụng cho món được chọn.

**Nhập tay**

1. Chạm `+` để mở cụm thao tác. **Chọn đồ** mở màn **Chọn đồ có sẵn** với các món hay mua, tìm kiếm và lọc theo nhóm.
2. Chọn nhiều món, chỉnh lượng ngay trên thẻ và chọn hạn ước tính theo gợi ý hoặc số ngày áp dụng. Xác nhận để cất các món vào tủ.
3. Dùng **Tự tạo** cho thực phẩm ngoài danh mục, hoặc **Đồ thừa** để lưu đồ đã nấu với hạn ước tính 1–3 ngày.

**Giọng nói**

1. Chọn **Trợ lý** khi mục này xuất hiện. App giải thích quyền micro trước khi xin quyền nếu cần. Từ chối quyền vẫn có thể dùng **Chọn đồ**.
2. App ưu tiên bộ nhận dạng tiếng Việt trên máy khi tương thích, sau đó có thể dùng dịch vụ giọng nói của Android hoặc ghi âm để nhận dạng bằng Gemini khi đủ điều kiện. Gemini cần Firebase hoạt động và mạng.
3. App khớp văn bản đọc được với danh mục, bỏ các món đang có khỏi danh sách thêm bằng giọng nói và cho chỉnh lượng với các món khớp. Chỉ ghi tủ sau khi xác nhận.
4. Khi chưa nghe rõ, thiếu gói ngôn ngữ, chạm giới hạn sử dụng hoặc lỗi xử lý, app hiện phản hồi tương ứng. Người dùng có thể quay về chọn tay.

**Quét hóa đơn hoặc giỏ đồ**

1. Mở **Chọn đồ có sẵn** → **Quét ảnh**, rồi dùng **Chụp ảnh** hoặc **Chọn ảnh từ máy**.
2. App thu nhỏ và nén ảnh trước khi gửi tới Gemini qua Firebase AI Logic. Món khớp danh mục được thêm vào lựa chọn đang sửa, cộng dồn tối đa 20 đơn vị mỗi món.
3. Xem lại lượng nhận ra, điều chỉnh và xác nhận như nhập tay. Hủy chọn ảnh giữ nguyên lựa chọn. Thiếu mạng, thiếu Firebase hoặc không khớp món đưa người dùng về đường chọn nhanh ngay trên màn.

### 3.2. Công thức và Nấu rảnh tay

**Chọn món và khẩu phần**

- Kho món dùng lưới 2 cột dưới `600dp`, 3 cột từ `600dp` và 4 cột từ `840dp`. Công thức gốc đọc từ [recipes.json](composeApp/src/main/assets/recipes.json).
- Chi tiết cho đổi số khẩu phần. Định lượng có sẵn được tính lại theo khẩu phần đang xem, gồm nguyên liệu và gia vị có ghi định lượng. App hiển thị tình trạng có hoặc thiếu dựa trên tủ.
- Bundle có 46 món 6 bước và 6 món 7 bước. Các bước nêu thao tác cụ thể từ sơ chế đến hoàn thành, theo nội dung từng món.

**Thao tác trong phiên nấu**

1. Mở **Nấu rảnh tay** để xem từng bước, tiến trình và nút **Tiếp** hoặc **Quay lại**. Bước cuối có nút **Xong, mình nấu xong rồi**.
2. Thẻ **Gia vị món này** tóm tắt gia vị của công thức khi có dữ liệu tương ứng.
3. Bước có mốc giờ tự hiện đồng hồ theo `stepMinutes` cùng chỉ số bước, với giá trị dương quy đổi từ phút sang giây. Cả 167 mốc trong bundle lấy từ trường này.
4. Thời lượng được điền sẵn. Người dùng chạm để bắt đầu, tạm dừng, tiếp tục hoặc đặt lại về thời lượng ban đầu. Màn nấu không có bộ chọn phút thủ công. Công thức định dạng cũ có thể lấy số phút từ câu mô tả khi thiếu mốc có cấu trúc.
5. Khi đang canh giờ, có thể rời màn để mở thêm món. Hàng đợi trong phiên giữ món, bước hiện tại và mốc kết thúc đồng hồ. Khi có nhiều món, chạm tên để chuyển qua lại. Nút **Đang nấu** đưa người dùng về phiên.
6. Xác nhận nấu xong trừ nguyên liệu đang có thuộc lần nấu, ghi một dòng **Đã nấu** và gỡ món khỏi hàng đợi. Màn hoàn thành cho hoàn tác và có lối cất đồ thừa.

### 3.3. Vòng quay mở món bí ẩn

- Kho có 30 món mở sẵn và 22 món bí ẩn lúc bắt đầu. Món bí ẩn chỉ vào danh sách gợi ý và thực đơn sau khi mở.
- Mỗi 5 bản ghi nấu tại nhà cho một lượt. Số lượt hiện có tính từ số bữa đã ghi và lượt đã dùng, giới hạn theo số món còn khóa.
- Khi trạng thái mở khóa đã tải và vẫn còn món bí ẩn, nút nổi trong Kho món luôn hiện, kể cả ở `0/5`. Khi chưa đủ lượt, chạm nút xem tiến độ. Khi có lượt, nút hiện `5/5` và dấu báo để vào vòng quay.
- Mỗi lượt chọn một món trong số các món chưa mở. Khi lưu thành công, có thể mở công thức vừa nhận. ID và ngày mở được lưu trên máy. Nút nổi ẩn khi đã mở đủ 22 món.
- Có thể kiểm tra các mốc 0 bữa, 4 bữa, 5 bữa, sau lần mở đầu tiên và khi đã mở hết bằng [CookbookRewardFabLogicTest.kt][CookbookRewardFabLogicTest.kt] và [MysteryUnlockLogicTest.kt][MysteryUnlockLogicTest.kt].

### 3.4. Thực đơn tuần và hàng chờ đi chợ

1. Mở **Thực đơn cả tuần** để xem bữa cơm chính từng ngày. Gợi ý dùng công thức đã mở, thực phẩm trong tủ, mục tiêu và khẩu vị đã chọn.
2. Đổi thực đơn từng ngày nếu cần. Khi chốt, danh sách đi chợ tổng hợp nguyên liệu, trừ lượng đang có và cập nhật khi thay đổi khẩu phần.
3. Mở danh sách sẽ ghim nút **Cần mua**. **Chốt đi chợ** quay về Trang chủ. Khi không thiếu món, màn danh sách hiện **Đủ rồi**.
4. Từ **Cần mua**, đánh dấu các món đã lấy. Thu gọn hoặc mở lại danh sách vẫn giữ dấu chọn. Khi đã chọn ít nhất một món, **Đã đi chợ xong** mở bản tóm tắt cho lần mua.
5. Chạm **Thêm thực phẩm vào tủ** để cất phần đã xác nhận theo lượng còn thiếu, ít nhất một đơn vị mỗi món. Nếu còn mục chưa mua, nút tiếp tục được ghim.
6. **Xóa danh sách** ẩn nút và dọn dấu chọn. **Hoàn tác** trong 5 giây khôi phục trạng thái ghim và các dấu chọn.

Xem điều kiện hiển thị nút, hành vi Back và hai đường vào điều hướng tại [Điều hướng và hàng chờ đi chợ](docs/modules/navigation-and-shopping-queue.md).

## 4. Nhánh bổ trợ và trường hợp biên

### Trang chủ khi đổi gợi ý hoặc tủ trống

- Khối gợi ý hiển thị món đầu tiên trong các đề xuất còn lại. Bỏ qua món đang xem sẽ hiện đề xuất kế tiếp nếu có. Có thể đặt lại các món vừa bỏ qua.
- Khi thiếu dữ liệu để đề xuất, Trang chủ có lối sang Tủ lạnh hoặc Kho món. Số lượng gợi ý phụ thuộc vào công thức phù hợp với bữa và dữ liệu hiện có.
- Các ô tổng quan mở danh sách theo ngăn mát, ngăn đông hoặc đồ cần dùng sớm. Chạm nguyên liệu để tìm công thức có dùng món đó, ưu tiên trong các đề xuất hiện tại.

### Đi ăn ngoài

- **Đi ăn ngoài** mở hộp chọn bộ lọc và khu vực. Tìm gần nhà ưu tiên vị trí gần đúng mới, rồi vị trí gần nhất. Khi từ chối quyền hoặc không lấy được vị trí, app dùng thành phố dự phòng và hiển thị khu vực đang tìm.
- Dining Worker trả gợi ý hoặc trạng thái lỗi/rỗng. App gửi header `X-Firebase-AppCheck` khi có token. Chạm ghim để mở vị trí quán.
- **Mở Google Maps** chuyển truy vấn cho ứng dụng bản đồ hoặc trình xử lý liên kết của Android. Tìm quán qua bản đồ còn tùy kết nối và ứng dụng xử lý liên kết. Tủ và gợi ý món ở nhà vẫn dùng được offline.

### Nhắc nhở và dữ liệu

- Nhắc ngày thường mặc định **16:00** và có thể chỉnh giờ. Nhắc đi chợ cuối tuần có ngày và giờ riêng. Lịch nhắc chung dùng mốc đã gửi để tránh gửi lại trong ngày.
- Lịch **Bữa trưa** và **Bữa tối** được bật và đặt giờ riêng. Hai chế độ đặt nội dung theo bữa. Cả hai nhánh thông báo bữa ăn tại mốc này cùng gắn ID công thức, nên khi mở có thể vào Nấu rảnh tay.
- Android đặt nhắc theo lịch không chính xác và có cơ chế đặt lại sau khởi động hoặc đổi múi giờ. Nếu tắt quyền thông báo, người dùng vẫn có thể mở app để xem tủ và gợi ý.
- Bản sao JSON bao gồm trạng thái tủ, hạn riêng, lượng và đơn vị, lịch sử nấu, dữ liệu thực đơn được hỗ trợ, món yêu thích và khẩu vị. Với tệp lỗi hoặc sai phiên bản, app báo lỗi trước khi yêu cầu xác nhận. Khi xác nhận, bản sao thay thế dữ liệu thuộc các bảng được hỗ trợ.
- Cây mã ở mốc này có bảng migration cho công thức tự tạo. Giao diện **Tự tạo** hiện dành cho thực phẩm trong tủ. Luồng tạo công thức gia đình và các trường sao lưu cho công thức tự tạo hoặc tiến độ mở khóa chưa hiện diện trong bản này.

[HomeScreen.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/home/ui/HomeScreen.kt
[RecipeRecommendationTest.kt]: shared/src/commonTest/kotlin/com/loitu/yourrefri/feature/recipe/logic/RecipeRecommendationTest.kt
[CookHistoryScreen.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/cooklog/ui/CookHistoryScreen.kt
[CookHistoryViewModelTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/cooklog/ui/CookHistoryViewModelTest.kt
[PantryGridScreen.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/pantry/ui/PantryGridScreen.kt
[PantryGridColumnsTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/pantry/ui/PantryGridColumnsTest.kt
[PantryGridDialogs.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/pantry/ui/components/PantryGridDialogs.kt
[PantryGridViewModelTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/pantry/ui/PantryGridViewModelTest.kt
[ReceiptVisionScanner.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/pantry/data/ReceiptVisionScanner.kt
[ReceiptVisionScannerTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/pantry/ui/ReceiptVisionScannerTest.kt
[VoiceInput.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/pantry/ui/VoiceInput.kt
[VoiceInputRoutingTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/pantry/ui/VoiceInputRoutingTest.kt
[RecipeCookbook.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/recipe/ui/components/RecipeCookbook.kt
[ResponsiveLayoutTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/ui/components/ResponsiveLayoutTest.kt
[ShippedRecipeBundleTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/recipe/data/ShippedRecipeBundleTest.kt
[RecipeDetailScreen.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/recipe/ui/RecipeDetailScreen.kt
[ServingsDifficultyLabelTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/recipe/ui/ServingsDifficultyLabelTest.kt
[HandsFreeCookScreen.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/recipe/ui/HandsFreeCookScreen.kt
[HandsFreeStepsTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/recipe/ui/HandsFreeStepsTest.kt
[CookingQueueTest.kt]: shared/src/commonTest/kotlin/com/loitu/yourrefri/feature/recipe/logic/CookingQueueTest.kt
[CookbookRewardFabLogic.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/recipe/ui/CookbookRewardFabLogic.kt
[CookbookRewardFabLogicTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/recipe/ui/CookbookRewardFabLogicTest.kt
[MysteryUnlockLogicTest.kt]: shared/src/commonTest/kotlin/com/loitu/yourrefri/feature/recipe/logic/MysteryUnlockLogicTest.kt
[WeeklyMealPlanContent.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/recipe/ui/WeeklyMealPlanContent.kt
[WeeklyMealPlanViewModelTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/recipe/ui/WeeklyMealPlanViewModelTest.kt
[ShoppingQueueOverlay.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/ui/components/ShoppingQueueOverlay.kt
[ShoppingQueueOverlayTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/ui/components/ShoppingQueueOverlayTest.kt
[DiningWorkerClient.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/home/data/DiningWorkerClient.kt
[NearbyDiningFallbackTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/home/ui/NearbyDiningFallbackTest.kt
[ReminderScheduler.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/reminder/ReminderScheduler.kt
[ReminderReceiver.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/reminder/ReminderReceiver.kt
[MealReminderPreferenceTest.kt]: shared/src/commonTest/kotlin/com/loitu/yourrefri/feature/notice/logic/MealReminderPreferenceTest.kt
[SettingsScreen.kt]: composeApp/src/main/kotlin/com/loitu/yourrefri/feature/settings/ui/SettingsScreen.kt
[SettingsViewModelTest.kt]: composeApp/src/test/kotlin/com/loitu/yourrefri/feature/settings/presentation/SettingsViewModelTest.kt
[BackupCodec.kt]: shared/src/commonMain/kotlin/com/loitu/yourrefri/feature/backup/data/BackupCodec.kt
[PantryBackupRepositoryTest.kt]: shared/src/androidUnitTest/kotlin/com/loitu/yourrefri/feature/backup/data/PantryBackupRepositoryTest.kt
