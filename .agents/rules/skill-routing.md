# Quy Tắc Định Tuyến Skill Tự Động (Skill Routing — Anti · Claude · Codex)

Mọi agent (agy / Antigravity CLI, Claude Code CLI, Codex CLI) áp dụng đúng **1–2 skill chủ lực** theo từng giai đoạn dưới đây để tăng tốc xử lý, tránh nạp thừa token và tránh xung đột giữa các skill trùng chức năng.

## 1. Định Tuyến Theo Quy Trình 4 Cổng (Mặc Định)

| Giai đoạn | Skill bắt buộc kích hoạt | Quy tắc chống trùng |
|---|---|---|
| **Cổng 1 — Khảo sát, Phản biện & Thiết kế** | `brainstorming` + `customer-ux-evaluation` + `grilling` *(khi yêu cầu còn mơ hồ)* | Thêm `impeccable` + `mobile-android-design` nếu có UI mới |
| **Lập Plan & Kiến trúc** | `writing-plans` + `codebase-design` | Tách batch ≤ 300 dòng diff, khóa File Ownership rõ |
| **Cổng 2 — Checklist & Code** | `task-verify-checklist` + `test-driven-development` + `ponytail` | Chọn `test-driven-development` làm chuẩn duy nhất (bỏ qua `tdd` trùng) |
| **Khoanh vùng & Sửa Bug nhanh** | `systematic-debugging` + `test-retry-and-bug-isolation` | Chọn `systematic-debugging` làm chuẩn duy nhất (bỏ qua `diagnosing-bugs` trùng); tối đa 3 lần thử |
| **Cổng 3 — Review chéo & Nghiệm thu** | `ponytail-review` + `test-mutation-spec` + `verification-before-completion` (`prove-it`) | Bắt buộc bằng chứng chạy thật: `jev.ps1 -Verify` + 6/6 Mutation + ảnh emulator *(dùng thêm `mobile-agent-testers` khi cần test UI song song đa thiết bị/persona trên GitHub Actions)* |
| **Cổng 4 — PR & Merge** | `pr` + `finishing-a-development-branch` | Chuẩn hóa PR body, merge sạch vào `main`, đồng bộ local |
| **Cổng 5 — Kiểm duyệt Store & Phát hành** | `app-store-compliance` + `play-store-release` | Rà tuân thủ Google Play / App Store (Data Safety, quyền, Privacy Policy, metadata) trước khi đẩy bản release hoặc khi bị từ chối |

### Skill theo ngữ cảnh (chỉ nạp khi đúng tình huống)

| Ngữ cảnh | Skill | Ghi chú |
|---|---|---|
| Chạy test/compile trên Windows | `kmm-gradle-workflow` | Đi cùng Cổng 2 |
| Có prompt review từ Qodo trên PR | `qodo-review-workflow` | Đi cùng Cổng 3 |
| UI trông rập khuôn, thiếu cảm giác native | `unslop-anything` | Để rà UI đã có; UI mới dùng `impeccable` |

- Skill trong repo nằm ở hai nơi giống nhau: `.claude/skills/` (Claude Code) và `.agents/skills/` (Codex, agy). Sửa một bên thì chép sang bên kia rồi chạy `scripts/check-skills.ps1`.
- `pullboard-*` không đồng bộ và không dùng (dự án không chạy `pullboard`).
- Skill trong bảng mà máy không có thì bỏ qua và nói rõ trong báo cáo, không tự cài.

## 2. Chế Độ Tăng Tốc **100x Engineer** (Tích Hợp Trực Tiếp Vào Flow)

Tự động kích hoạt chế độ `100x` tương ứng để rút ngắn vòng lặp thiết kế – sửa lỗi – nghiệm thu:

| Ngữ cảnh kích hoạt | Skill `100x` áp dụng | Cách kết hợp vào flow hiện tại |
|---|---|---|
| **Gọt nhanh ý tưởng / chốt brief 1–2 phút** | `100x-adhd` | Thay cho brainstorm dài: mỗi lượt ≤ 3 ý, 1 câu hỏi sắc bén tới khi chốt brief |
| **Dựng nhanh bản mẫu chạy được để xem UI/flow** | `100x-mockup` | Dùng trước Cổng 2 cho màn hình/animation mới (bỏ qua judge nặng, ~15 phút thấy kết quả thật) |
| **Sửa lặp gắt tới khi sạch blocker/major** | `100x-judge` / `100x-grind` | Nâng cấp Cổng 3 cho tính năng lớn/phức tạp: model thứ 2 chấm & ép sửa vòng lặp tới khi `ready to ship` |
| **Giao nhiều task lớn chạy dài / qua đêm** | `100x-overnight` + `100x-report` | Chạy song song nhiều brief độc lập, tổng hợp kết quả |
| **Sắp demo / đóng gói nhanh bản chạy ổn định** | `100x-wrapup` | Khóa tính năng mới, giấu phần dang dở, đảm bảo luồng chính chạy mượt |
| **Xác minh nhanh chống "báo xong ảo"** | `prove-it` | Chạy bài kiểm chứng nhỏ nhất có thể bẻ gãy giả thuyết trước khi kết luận "đã sửa xong" |

## 3. Mỗi Lần Phải Sửa Agent Thì Thành Một Check

Khi người dùng hoặc reviewer phải sửa một lỗi của agent, trong cùng task ghi lại lỗi đó thành thứ tự bắt được lần sau. Chọn mức đầu tiên làm được:

1. Unit test (lỗi về hành vi code).
2. Script hoặc bước CI trong `scripts/` (lỗi quét được, ví dụ `lint-copy.ps1`, `check-skills.ps1`).
3. Một dòng trong checklist của `task-verify-checklist` hoặc contract `docs/tests/`.
4. Một dòng quy tắc trong `.agents/rules/`, chỉ khi ba mức trên không làm được.

Check mới phải được thấy là **đỏ** trên lỗi cũ trước khi tính là xong. Lỗi một lần, không có khả năng lặp lại thì bỏ qua.

## 4. Nguyên Tắc Thực Thi Cho CLI (`claude -p` & `codex exec`)
- Mọi Handoff Block từ agy (Coordinator) sang Claude CLI / Codex CLI **phải nêu rõ 1–2 tên skill cần áp dụng** theo bảng trên.
- Không nạp cùng lúc 2 skill trùng vai trò trong một lượt.
- Luôn tuân thủ thứ tự ưu tiên: **Ràng buộc dự án (`CLAUDE.md`, `feature-delivery-gates.md`) > Skill Routing > Skill chung**.
