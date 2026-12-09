# Kết quả kiểm thử nền tảng Tuần 13

Chạy ngày **04/12/2026** trên Windows với Node.js **20.20.2**, PostgreSQL **17.12** cục bộ và hợp đồng **v1.0.0**. `python contracts/verify_contracts.py` trả `Contract 1.0.0: OK`.

| Kiểm tra | Kết quả |
|---|---|
| `db:schema` → `db:seed` → `db:seed:platform` trên DB trống | 300 nhan đề, 700 bản sách, 200 bạn đọc |
| Chạy lại `db:seed:platform` | 300 / 700 / 200, giữ nguyên số dòng |
| `db:seed:all` | Nạp seed gốc và nền tảng theo thứ tự; ghi thông báo thư mục lưu thông chưa có SQL |
| `GET /api/v1/sach?pageSize=100` | 3 trang có 100 mục, trang 4 rỗng, `meta.total = 300` |
| Bốn báo cáo | Cả bốn JSON khớp truy vấn SQL, ADMIN và THU_THU nhận 200, BAN_DOC nhận 403, thiếu token nhận 401 |
| Báo cáo trên DB chỉ có schema và một tài khoản thủ thư | 200 với mảng rỗng và các tổng bằng 0 |
| Upload ảnh với Storage mô phỏng | 200 cho JPEG, PNG, WebP và tệp đúng 2 MiB. Kiểm tra 400 cho sai tệp hoặc UUID, 413 với 3 MiB, 401/403 theo quyền, 404 khi sách không tồn tại, 502 khi Storage lỗi |
| SQL gán ảnh mặc định | Cập nhật 40 nhan đề lần đầu và 0 khi chạy lại, trong giao dịch kiểm thử đã rollback |
| Hai lệnh curl của workflow với HTTP server mô phỏng | Health 200, job 200 với secret hợp lệ, job 401 với secret sai và bước Bash thoát mã 1 |

[Truy vấn đối chiếu](doi-chieu.sql) · [JSON thực tế và kết quả SQL](ket-qua-local.json) · [JSON trên DB không có dữ liệu nghiệp vụ](db-rong.json)

## Kết quả `npm test` gửi Người 2

Bộ Tuần 11 đạt **14/14** với `db:seed`. Sau khi nạp seed nền tảng, bộ đó đạt **11/14**. Ba ca dưới đây vẫn dùng số lượng cũ. Cần chuyển các assertion phụ thuộc fixture sang lọc theo ID mẫu.

| Ca trong `backend/tests/integration/platform.test.js` | Kỳ vọng cũ | Thực tế |
|---|---:|---:|
| Dòng 114 · catalog paginates, filters, preserves nulls and counts only available good copies | 20 nhan đề | 300 nhan đề |
| Dòng 140 · staff sees seeded reader states, open loans and unpaid fines | 10 bạn đọc | 200 bạn đọc |
| Dòng 175 · database has demo counts and bcrypt hashes, and rejects duplicate open loans | 40 bản, 12 hash | 700 bản, 202 hash |

## Nghiệm thu môi trường nhóm

Storage công khai, thời gian seed trên Supabase và log `workflow_dispatch` trên GitHub Actions chờ môi trường nhóm. Phản hồi upload trong JSON dùng tên miền thử nghiệm. Số tiền trong báo cáo `tien-phat` lấy từ các khoản đã lưu của seed gốc. Giá trị dự kiến ở `qua-han` áp dụng các bậc Tuần 13.

Nếu Actions bị giới hạn phút, gọi thủ công `POST /api/v1/internal/jobs/thu-vien` với `x-job-secret` trước buổi demo. Sau khi tích hợp endpoint của Người 2, lưu log HTTP 200, kết quả 401 khi dùng secret sai và ảnh mở URL bìa thật vào thư mục này.
