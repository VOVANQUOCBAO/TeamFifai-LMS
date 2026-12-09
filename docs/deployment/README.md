# Triển khai môi trường chung

P1 phụ trách môi trường và deploy; P2 phụ trách nội dung job và điều kiện chạy lặp an toàn. P2 dựng bản deploy hiện tại ngày 21/11/2026 và cập nhật ngày 06/12/2026.

| Mục | Giá trị |
|---|---|
| Backend Base URL | `https://teamfifai-lms-api.onrender.com/api/v1/` |
| Health URL (link nộp) | https://teamfifai-lms-api.onrender.com/health → `{"data":{"status":"ok","database":"ok"}}` |
| Health check của Render | `/health/live` (không gọi DB, xem DEC-007) |
| Dịch vụ | Render Web Service `teamfifai-lms-api`, gói Free, Blueprint [`render.yaml`](../../render.yaml), nhánh `member2/integration`, tự deploy khi push |
| Cơ sở dữ liệu | Supabase project `wmvkyeiywscdrwxyuzas` (Singapore `ap-southeast-1`), Session pooler cổng 5432, SSL kiểm CA `Supabase Root 2021 CA` |
| Commit triển khai | `fd129cb` trở về sau (nhánh `member2/integration`) |
| Phiên bản hợp đồng | `contracts` 1.1.0 |
| Người vận hành | P2 (VOVANQUOCBAO) |
| Lịch/trigger job | `.github/workflows/job-thu-vien.yml`, mỗi 10 phút, chỉ chạy khi workflow nằm trên nhánh mặc định |

## Biến môi trường trên Render

`DATABASE_URL` (URI Session pooler), `DATABASE_SSL=true`, `DATABASE_CA_CERT` (nội dung PEM), `JWT_SECRET` (Render tự sinh), `JOB_SECRET`. Giá trị secret chỉ nằm trên Render và GitHub Secrets, không dán vào tài liệu.

## Hai chuyện thường gặp trên gói miễn phí

- **Render ngủ** khi 15 phút không có request. Request đầu tiên mất 30–60 giây. Mở `/health` trước buổi demo một phút.
- **Supabase tự tạm dừng** project sau một thời gian không dùng. Khi đó `/health` trả 500 `LOI_HE_THONG`, còn `/health/live` vẫn 200. Vào Supabase dashboard → project → **Resume project** (không cần nâng gói), chờ vài phút rồi mở lại `/health`. Sự cố này xảy ra ngày 06/12/2026 và đã xử lý như trên. Workflow job 10 phút/lần giữ cả hai dịch vụ thức sau khi gộp vào `main`.

## Nạp dữ liệu mẫu

Từ `backend/`, với `DATABASE_URL`, `DATABASE_SSL=true` và `DATABASE_CA_CERT` đặt trong biến môi trường của cửa sổ dòng lệnh (không ghi vào `.env` của repo):

```powershell
npm run db:schema
npm run db:seed:all
```

Các seed chỉ thêm ID chưa có, chạy lại được. Kết quả mong đợi sau `db:seed:all`: 300 nhan đề, 700 bản, 200 bạn đọc, khoảng 400 phiếu, 90 phạt, 40 lượt đặt trước (xem [`backend/database/README.md`](../../backend/database/README.md)).

## Rollback và log

Render → service → **Events** chọn bản deploy trước → **Rollback**. Log xem ở tab **Logs**; backend chỉ ghi mã lỗi, không ghi chuỗi kết nối.
