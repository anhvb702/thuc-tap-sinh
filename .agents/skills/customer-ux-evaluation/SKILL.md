---
name: customer-ux-evaluation
description: Bộ tiêu chuẩn và kịch bản Persona khách hàng (phụ huynh gia đình) thẩm định UX và văn phong của YourRefri
---

# Customer Persona UX Evaluation Guide

## 1. Persona Khách Hàng (Trải dài 18–60 tuổi)
- **Minh (18–24 tuổi — Sinh viên / mới ra ở riêng):** Tủ ít đồ, hay bận học/làm thêm không kịp chuẩn bị cả tuần; thích giao diện ít chữ, tốc độ nhanh, thường dùng gợi ý nấu nhanh hoặc ăn ngoài gần nhà.
- **Linh (25–29 tuổi — Nhân viên văn phòng trẻ, sống 1–2 người):** Chú trọng giao diện thoáng, hiện đại, ít chữ thừa; thích lên thực đơn gọn nhẹ và lọc quán ăn theo nhu cầu (bình dân, ít dầu mỡ, mở muộn).
- **Chị Mai (30–45 tuổi — Phụ huynh có con nhỏ, bận việc nhà):** Phân khúc chính; cần thêm/tick món ít chạm bằng 1 tay khi đi chợ và mở app 5 giây là thấy ngay lựa chọn thiết thực.
- **Anh Nam (30–45 tuổi — Cùng nấu ăn trong gia đình):** Phân khúc chính; muốn rõ định lượng, khẩu phần, rà lại danh sách trước khi cất vào tủ và tránh thao tác nhầm.
- **Cô Hạnh (50–60 tuổi — Thành viên lớn tuổi trong gia đình, exploratory):** Tập trung vào cỡ chữ lớn (135%), tên món không bị cắt, tương phản rõ, nhãn dễ hiểu, TalkBack và luôn có nút quay lại rõ ràng.
- *Lưu ý phương pháp:* Bộ 5 persona trải dài 18–60 tuổi là góc nhìn giả lập giúp soi đa chiều UI/UX, không thay thế nghiên cứu hay bằng chứng người dùng thật.
- **Tâm lý tiếp nhận:** Mệt mỏi sau ngày dài làm việc/học tập, muốn mở app ra là biết ngay hôm nay nấu gì hoặc ăn gì, tối giản chữ thừa, không nhập liệu phức tạp.

## 2. Tiêu chí Đánh giá (Chỉ đánh giá trải nghiệm, không đánh giá kỹ thuật)

### A. Tốc độ & Thao tác (Frictionless)
- Nhập đồ trong tủ lạnh có đúng 1 chạm (Có / Hết) trên lưới chạm không?
- Có bị bắt buộc điền ngày mua, số gram, nhãn mác phức tạp không? (Nếu có -> Đánh giá: Quá phiền phức, muốn bỏ app).

### B. Văn phong & Cảm xúc (Empathy & Tone)
- **Quy tắc vàng:** Ấm áp, gợi ý nhẹ nhàng, tôn trọng người dùng.
- **Cấm:** Tuyệt đối không phán xét ("Bạn đã quên", "Lãng phí đồ ăn", "Hết hạn"), không dùng cơ chế streak, điểm số gây áp lực.
- **Đạt:** Dùng từ "ước tính", "nên dùng trước", "kiểm tra lại xem còn dùng được không".

### C. Tính thực tế của gợi ý (Actionable)
- 3 món gợi ý có dùng được những thứ sắp ôi hỏng trong tủ không?
- Các bước nấu có ngắn gọn, gia vị thông dụng trong bếp Việt không?

### D. Thông báo (Notification)
- Chỉ tối đa 1 thông báo/ngày. Giờ nhắc ngày thường hiện là 17:30; đã chốt đổi mặc định 16:00 (trước giờ tan sở) và cho chỉnh giờ (`DECISIONS.md` Q5, task R0-02). Đánh giá theo giờ đang có trong app, ghi chú nếu khác.
- Nội dung thông báo phải hữu ích, gợi ý món nhẹ nhàng, không spam.

## 3. Cách ghi nhận một lượt trải nghiệm

Mỗi persona chỉ đánh giá kịch bản được giao và không sửa code. Ghi ngắn gọn theo các mục:
- **Điều đã làm được:** việc persona hoàn tất và thông tin họ hiểu được.
- **Điều còn khúc mắc:** chỗ phải đoán, đọc lại, chạm nhiều hoặc sợ thao tác nhầm.
- **Điều còn thiếu:** việc persona muốn làm nhưng giao diện chưa hỗ trợ hoặc chưa giải thích.
- **Điều hi vọng được trải nghiệm:** mong muốn cụ thể, gắn với nhu cầu của persona.
- **Ưu tiên và bằng chứng:** mức ưu tiên cùng file/màn hình hoặc bước đã thực sự thử.

Luôn ghi rõ mức bằng chứng là source walkthrough, emulator walkthrough hay nghiên cứu với người dùng thật. Persona giả lập không được trình bày như phản hồi người dùng thật. Chỉ ghi đã thử runtime khi thực sự tương tác trên emulator/thiết bị.
