# Backlog YourRefri

**Mốc rà soát 2026-12-04** · `origin/main` tại `686dd6a` · bản phát hành `v1.0.7`. Xem trạng thái và bằng chứng của mốc này trong [HANDOFF.md](HANDOFF.md).

## Backlog còn hiệu lực

| Mục | Trạng thái | Phụ thuộc | Nguồn quyết định |
| --- | --- | --- | --- |
| **DOC-06** · Tạo `docs/ARCHITECTURE.md` | Mở · Đợt 2 | Kết quả đối chiếu điều hướng của DOC-05 để chốt phần mô tả route. | Kế hoạch bộ tài liệu v1.0.7, mục DOC-06. |
| **DOC-07** · Cập nhật `SPEC.md` theo hành vi app | Mở · Đợt 2 | Đối chiếu code và test tại `686dd6a`, rà thuật ngữ mạng và đường lui cùng DOC-06. | Kế hoạch bộ tài liệu v1.0.7, mục DOC-07. [Đặc tả hiện tại](SPEC.md) |
| Đối chiếu Dining Worker và khai báo Data Safety | Mở · cần bằng chứng phía Worker | Mã hoặc cấu hình Worker, luồng chuyển tiếp dữ liệu và chính sách lưu giữ. | DOC-06, U20-04. [Khai báo Data Safety](docs/play-store/data-safety.md) |
| Publish bản `1.0.7` từ bản nháp trên Internal Testing | Chờ thao tác trên Play Console | Xác nhận bản `1.0.7 (13)`, trạng thái `draft` và các mục thiết lập Play Console. | [Run 47299436532](https://github.com/anhvb702/thuc-tap-sinh/actions/runs/47299436532), [Checklist Google Play](docs/play-store/store-listing-checklist.md) |
| Promote từ Internal sang Closed Testing hoặc Production | Chờ quyết định kênh và điều kiện phát hành | Xác nhận Internal đã publish, xác minh bản cài và đối chiếu yêu cầu của kênh đích trên Play Console. | [Hướng dẫn ký và phát hành](docs/play-store/release-signing.md), [quyết định sản phẩm và kỹ thuật](DECISIONS.md) |

## Đợt 2 · Hồ sơ cần bàn giao

### DOC-06 · Kiến trúc và dữ liệu

- Mô tả hai module `:composeApp` và `:shared`, Manual DI, MVI, điều hướng và cách tiêm `Clock` / `TimeZone`.
- Ghi schema v10, dữ liệu đóng gói chỉ đọc, sao lưu JSON và khôi phục trong transaction.
- Rà từng luồng mạng theo dữ liệu gửi, điều kiện gửi, đường lui khi lỗi và nguồn đối chiếu.
- Chốt sơ đồ điều hướng với kết quả từ [module điều hướng và hàng chờ mua](docs/modules/navigation-and-shopping-queue.md).

### DOC-07 · Đặc tả hành vi

- Ghi điểm vào, hành vi quan sát được, dữ liệu đọc hoặc ghi, đường lui và test liên quan cho từng tính năng.
- Bao quát Tủ lạnh, gợi ý món, Kho món, nấu rảnh tay, quay món, thực đơn tuần, hàng chờ mua, Đi ăn ngoài, nhắc nhở và sao lưu.
- Ghi hành vi khi mất mạng, thiếu quyền hoặc cấu hình dịch vụ. Giữ cách gọi hạn dùng **ước tính**.
- Ghi số bước công thức đóng gói và cách tự động chạy đồng hồ theo bước của U21-06.

## Dining Worker và Data Safety

- Đối chiếu thứ tự chọn vị trí gần đúng mới, vị trí gần nhất và thành phố dự phòng với mô tả hiện tại trong Data Safety.
- Xác minh điều kiện app gửi header `X-Firebase-AppCheck` và cách Worker xử lý khi token thiếu hoặc không hợp lệ.
- Xác minh dữ liệu Worker chuyển tiếp tới Photon và OpenRouter, thời hạn lưu và căn cứ cho từng khai báo.
- Ghi điểm chênh lệch trong DOC-06 để Lead quyết định thay đổi khai báo hoặc triển khai.

## Phát hành trên Play Console

1. Mở lượt chạy theo bảng trên để đối chiếu phiên bản, mã bản, kênh và trạng thái với Play Console.
2. Khi checklist Google Play đã hoàn tất, publish bản Internal và xác minh bản cài qua kênh này.
3. Sau khi chốt kênh đích và xác nhận các điều kiện của kênh, thực hiện promote trên Play Console theo hướng dẫn phát hành.

## Nghiệm thu tài liệu

- Chạy kiểm tra văn phong cho các tệp trong phạm vi của từng đợt.
- Rà đường dẫn Markdown, fragment và sơ đồ trong phần xem trước tài liệu.
- Khi gom Đợt 2, chạy Jev theo [HANDOFF.md](HANDOFF.md) và ghi kết quả kiểm chứng theo commit.

Báo cáo nghiệm thu Đợt 2 cần ghi kết quả lint và số test chạy, lỗi và bỏ qua của từng module.

## Lịch sử R0–U21

Tra lý do của từng thay đổi trong [DECISIONS.md](DECISIONS.md). Dùng Git để nối mã task với commit và PR, hoặc mở lại lộ trình từng được dùng tại mốc cũ.

```powershell
git log --first-parent --oneline 686dd6a
git log --oneline --extended-regexp --grep='R0-[0-9]+|U([1-9]|1[0-9]|2[01])-[0-9]+' 686dd6a
git log --oneline -- DECISIONS.md PLAN.md HANDOFF.md
git show ea9b74a:PLAN.md
```
