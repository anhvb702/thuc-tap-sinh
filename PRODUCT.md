# PRODUCT.md — Triết Lý & Chân Dung Sản Phẩm YourRefri

> Cập nhật: 2026-12-04 · Xác minh tại 686dd6a

> **Định vị:** YourRefri là **"Người trợ lý nhỏ trong căn bếp gia đình"** — giúp gia đình biết đang có những thực phẩm gì, cần ưu tiên dùng món nào và hôm nay nấu gì mà không phải suy nghĩ.
>
> **Tuyên ngôn cốt lõi:** *"Chúng tôi không xây dựng một phần mềm quản lý kho hàng thu nhỏ. Chúng tôi tạo ra một người bạn đồng hành ấm áp, không khiến người dùng phải mất thêm thời gian chăm sóc ứng dụng."*

---

## 1. Bốn Giá Trị Cốt Lõi

| Giá trị | Trải nghiệm mong muốn |
| :--- | :--- |
| **Nhìn thấy** | Mở app trong 5 giây biết ngay trong tủ lạnh đang có những gì. |
| **Ghi nhớ** | Nhẹ nhàng nhắc những thực phẩm cần ưu tiên sử dụng trước, không bị quên ở góc tủ. |
| **Gợi ý** | Trả lời câu hỏi nhức đầu mỗi ngày: *"Hôm nay ăn gì?"* bằng đúng 3 gợi ý thực tế từ đồ có sẵn. |
| **Tiết kiệm** | Hạn chế mua trùng, dùng hết đồ tươi ngon trong tủ và tiết kiệm tiền đi chợ cuối tháng. |

---

## 2. Năm Kỳ Vọng Lớn Từ Phụ Huynh / Người Nội Trợ

1. **Tiết kiệm tiền thực tế:** Cuối tháng không còn thấy rau héo, thịt bỏ quên hay đồ mua trùng.
2. **Giảm áp lực suy nghĩ:** Không còn đứng 10 phút trước tủ lạnh thở dài. App đưa ra 3 gợi ý món ăn thường ngày nấu nhanh, dễ làm, gia vị thông dụng trong bếp Việt.
3. **Không trở thành một công việc mới:** 
   - Thao tác nhanh trong 1–2 chạm (lấy hộp sữa ra chỉ chạm 1 lần).
   - Không bắt gõ bàn phím nhập lắt nhắt; có danh mục chọn sẵn.
   - Có nút trừ (-) / cộng (+) để giảm số lượng khi chỉ nấu một phần thịt, không bắt xóa hẳn.
4. **Đáng tin cậy & Tôn trọng:**
   - Hạn dùng luôn ghi là **"ước tính"**, không cam kết thay thế giác quan con người về an toàn thực phẩm.
   - Không phán xét, không trách móc khi người dùng bận rộn quên mở app vài ngày.
5. **Đồng hành cùng cả gia đình:** Hướng tới tương lai cả bố, mẹ và con cái cùng tham gia quản lý tủ lạnh.

---

## 3. Chân Dung Người Dùng (Target Persona)

Chị Mai và Anh Nam là chân dung định hướng sản phẩm. Các tình huống bên dưới là giả định thiết kế và chưa được kiểm chứng qua nghiên cứu thực địa.

- **Đại diện:** Chị Mai / Anh Nam (30–50 tuổi).
- **Hoàn cảnh:** Có gia đình, con nhỏ, công việc bận rộn; hàng ngày đi chợ, nấu ăn.
- **Tâm lý:** Sau giờ làm muốn nấu nhanh với đồ sẵn có, thao tác đơn giản và chỉ nhận lời nhắc vừa đủ.
- **Hành trình một ngày cùng YourRefri:**
  1. *Buổi sáng:* Mở app 5 giây xem tủ còn gì trước khi đi chợ.
  2. *Sau khi đi chợ:* Chọn nhanh các món vừa mua vào tủ lạnh.
  3. *Buổi chiều:* Nếu bật nhắc nhở, nhận một lời nhắc ngắn vào giờ phù hợp với gia đình.
  4. *Buổi tối:* Chọn trong 3 món gợi ý và mở công thức để nấu theo từng bước.
  5. *Sau khi nấu:* Xác nhận nấu xong để cập nhật lượng nguyên liệu trong tủ. Khi còn thức ăn, có thể ghi lại để nhớ dùng sau.

Chi tiết về công thức, cập nhật tủ sau khi nấu và cài đặt nhắc nhở nằm trong [SPEC.md](SPEC.md).

---

## 4. Năm Nguyên Tắc Thiết Kế Bất Biến

**Warm Minimalism** giữ giao diện mộc mạc, tĩnh lặng và dễ đọc như một cuốn sổ tay căn bếp gia đình. Màu sắc và thành phần giao diện theo [DESIGN.md](DESIGN.md).

1. **Không bắt nhập liệu nhiều:** Thêm món từ danh mục có sẵn; điều chỉnh số lượng bằng `+`/`-`.
2. **Thao tác thường xuyên trong 1–2 chạm:** Lấy đồ, đánh dấu hết, sửa hạn trong tích tắc.
3. **5 giây nắm bắt:** Thông tin quan trọng (tủ có gì, món cần dùng gấp, gợi ý hôm nay) hiện ngay màn hình đầu tiên.
4. **Không thúc ép, không phán xét:** Tối đa 1 thông báo/ngày; câu từ ấm áp, tôn trọng, luôn có đường lui.
5. **Bình dân & Dễ dùng:** Bố mẹ, người lớn tuổi đều dùng được mà không cần học cách dùng.
