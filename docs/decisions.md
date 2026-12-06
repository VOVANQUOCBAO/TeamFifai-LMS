# Quyết định và câu hỏi của nhóm

Mỗi mục có người xử lý, ngày/hạn và commit áp dụng. Không đánh dấu đã chốt khi chưa được nhóm xác nhận.

| Mã | Nội dung | Phương án hoặc câu hỏi | Người xử lý | Trạng thái | Commit |
|---|---|---|---|---|---|
| DEC-001 | Cấu trúc repo | Một repo, ba thư mục project và docs; xem README | P2/P1 | Sườn đã tạo | Điền commit khởi tạo |
| DEC-002 | Chính sách lưu thông | Xem business-rules.md | P2 | Chờ chốt | Chưa có |
| DEC-003 | API/JSON | Xem contract-v1.md và openapi.yaml | P1/P2, P3/P4 review | Bản khung | Chưa có |
| DEC-004 | Mã nhóm và package Android | Đối chiếu mã đăng ký trước khi tạo project thật | P2/P3 | Chờ xác nhận | Chưa có |
| DEC-005 | Biểu phạt | Lũy tiến theo ngày: ngày 1–3 2.000đ, 4–10 3.000đ, từ 11 5.000đ (`policies.json` v1.1.0). Seed tuần 11 ghi nhầm 4 ngày = 12.000đ, đã sửa thành 9.000đ | P2 | Đã áp dụng (tuần 13) | `3805509` |
| DEC-006 | Cách đếm ngày quá hạn | Theo ngày lịch Việt Nam, không theo số giờ: trả lúc 23:59 ngày hạn vẫn đúng hạn | P2 | Đã áp dụng (tuần 13) | `377f6e8` |
| DEC-007 | Health check trên Render | Render kiểm `/health/live` (không gọi DB) để dịch vụ không bị gỡ khi Supabase tạm dừng; `/health` vẫn kiểm DB và là link nộp | P2 | Đã áp dụng 06/12/2026 | `fd129cb` |
| DEC-008 | Phần Android tuần 13 của P3 | P2 làm thay các màn Phiếu mượn, Nhận trả, Hàng đợi, Thu phạt, Báo cáo, trang chủ theo vai trò; P3 xem lại khi bảo vệ | P2 | Đã áp dụng 06/12/2026 | `86fa64a`, `e4c0814` |

Thêm quyết định theo mẫu: lý do → phương án → người bị ảnh hưởng → tài liệu/migration cần đổi → tiêu chí kiểm tra → người xác nhận → commit.
