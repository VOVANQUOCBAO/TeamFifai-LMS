# Bàn giao Người 1 · Tuần 13

- Nhánh `member1/backend` tách từ `origin/main` tại `b844bb739478144e5219db66b36106839da61ce4`.
- Commit code `9a37ff1f1e884c3fdcb34ed808165f04fd5b390a`.
- Commit bằng chứng `9d070393e157c17f84b24795f13995d9f71f672f`.

## Đã kiểm chứng ngày 04/12/2026

- Node.js 20.20.2 và PostgreSQL 17.12 cục bộ. Sau khi dựng DB trống và nạp seed, hai lần chạy cho cùng số lượng **300 nhan đề, 700 bản sách, 200 bạn đọc**. API danh mục có ba trang 100 mục.
- Bốn báo cáo khớp truy vấn SQL trên bộ seed và trả đúng dữ liệu rỗng trên DB chỉ có tài khoản thủ thư. Người 3 có thể dùng [JSON báo cáo](../testing/evidence/p1/ket-qua-local.json) và [tài liệu API](../../backend/docs/api.md).
- Upload và cập nhật URL trong CSDL qua Storage mô phỏng. [Ảnh mặc định](../../backend/database/seeds/platform/bia-mac-dinh.png) đã có trong repo. Câu SQL gán bìa cập nhật đúng 40 nhan đề trên DB thử.
- Hai bước shell của workflow chạy qua HTTP server mô phỏng. Health và job trả 200 khi hợp lệ, job trả 401 và bước shell thất bại khi sai secret.
- `npm test` đạt 14/14 với seed gốc và 11/14 với seed Tuần 13. Ba ca còn kỳ vọng số lượng cũ nằm trong [bằng chứng kiểm thử cho Người 2](../testing/evidence/p1/README.md).

## Cách chạy

Từ thư mục repo, chạy `python contracts/verify_contracts.py`. Từ `backend/`, dùng Node.js 20 và DB thử nghiệm riêng.

```powershell
npm ci
npm run db:schema
npm run db:seed
npm run db:seed:platform
npm start
```

Đặt `DATABASE_URL`, `DATABASE_SSL`, `JWT_SECRET` theo [README backend](../../backend/README.md). Đặt `TEST_DATABASE_URL` trỏ tới DB đã seed khi chạy `npm test`. Sau khi có seed lưu thông, `npm run db:seed:all` sẽ nạp thêm các tệp SQL trong thư mục `circulation`.

## Chờ tích hợp

- Repo nhóm đang có hợp đồng v1.0.0. Khi tag v1.1.0 có mặt, đối chiếu trường báo cáo theo hợp đồng mới. Hàm phạt lũy tiến `tinhPhat(soNgay)` ở `backend/src/modules/reports/fine.js` sẵn để Người 2 dùng chung khi tích hợp. Seed phạt gốc lưu 12.000 đồng cho 4 ngày. Báo cáo tiền phạt đọc số tiền đã lưu, báo cáo quá hạn tính 9.000 đồng theo biểu mới.
- Mở bucket công khai `anh-bia`, tải ảnh mặc định lên Supabase, kiểm tra URL ẩn danh rồi chạy SQL gán bìa trong [hướng dẫn dữ liệu](../../backend/database/README.md). Đo thời gian seed và chạy lại SQL đối chiếu trên Supabase. Đặt `SUPABASE_URL` và `SUPABASE_SERVICE_KEY` trong Render Environment.
- Người 2 triển khai endpoint job. Đặt `JOB_SECRET` trên Render, cùng `API_URL` và `JOB_SECRET` trong GitHub Actions Secrets. Khi workflow đã có trên nhánh mặc định, chạy `workflow_dispatch` và lưu log HTTP 200. Kiểm tra 401 trên endpoint thật với secret sai.
- Tài khoản GitHub đang xác thực trên máy bị repo nhóm từ chối quyền push (HTTP 403). Nhánh và các commit đã lưu cục bộ.
