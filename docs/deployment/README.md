# Triển khai môi trường chung

P1 phụ trách môi trường và deploy; P2 phụ trách nội dung job và điều kiện chạy lặp an toàn. P2 dựng bản deploy hiện tại ngày 21/11/2026, cập nhật ngày 06/12 và 15/12/2026.

| Mục | Giá trị |
|---|---|
| Backend Base URL | `https://teamfifai-lms-api.onrender.com/api/v1/` |
| Health URL (link nộp) | https://teamfifai-lms-api.onrender.com/health → `{"data":{"status":"ok","database":"ok"}}` |
| Health check của Render | `/health/live` (không gọi DB, xem DEC-007) |
| Dịch vụ | Render Web Service `teamfifai-lms-api`, gói Free, Blueprint [`render.yaml`](../../render.yaml), nhánh `member2/integration`, tự deploy khi push |
| Cơ sở dữ liệu | Supabase project `wmvkyeiywscdrwxyuzas` (Singapore `ap-southeast-1`), Session pooler cổng 5432, SSL kiểm CA `Supabase Root 2021 CA` |
| Commit triển khai | `0d7e1ff` (15/12/2026, nhánh `member2/integration`) |
| Dữ liệu trên Supabase | Đã nạp `seed:all` ngày 15/12/2026: 300 nhan đề, 200 bạn đọc, 407 phiếu, 40 lượt đặt trước |
| Phiên bản hợp đồng | `contracts` 1.1.0 |
| Người vận hành | P2 (VOVANQUOCBAO) |
| Lịch/trigger job | `.github/workflows/job-thu-vien.yml`, đặt lịch 10 phút/lần nhưng GitHub thực tế chỉ chạy 1–2 lần/ngày. Cần secret `API_URL` và `JOB_SECRET` trên GitHub; đã đặt ngày 15/12/2026, lần chạy tay đầu tiên đạt 200/200 |

## Biến môi trường trên Render

`DATABASE_URL` (URI Session pooler), `DATABASE_SSL=true`, `DATABASE_CA_CERT` (nội dung PEM), `JWT_SECRET` (Render tự sinh), `JOB_SECRET` (thêm ngày 15/12/2026, phải giống secret trên GitHub). Giá trị secret chỉ nằm trên Render và GitHub Secrets, không dán vào tài liệu.

**Chưa đặt:** `SUPABASE_URL` và `SUPABASE_SERVICE_KEY`, nên API tải ảnh bìa (`POST /uploads/anh-bia`) chưa dùng được trên bản deploy và sách chưa có ảnh bìa.

## Hai chuyện thường gặp trên gói miễn phí

- **Render ngủ** khi 15 phút không có request. Request đầu tiên mất 30–60 giây. Mở `/health` trước buổi demo một phút.
- **Supabase tự tạm dừng** project sau một thời gian không dùng. Khi đó `/health` trả 500 `LOI_HE_THONG`, còn `/health/live` vẫn 200. Vào Supabase dashboard → project → **Resume project** (không cần nâng gói), chờ vài phút rồi mở lại `/health`. Sự cố này xảy ra ngày 06/12 và 15/12/2026, đều xử lý như trên. Job GitHub gọi vào DB mỗi ngày nên giúp Supabase ít bị tạm dừng hơn, nhưng không đủ dày để giữ Render thức: vẫn phải mở `/health` trước khi demo và kiểm lại link trước ngày chấm.

## Nạp dữ liệu mẫu

Từ `backend/`, với `DATABASE_URL`, `DATABASE_SSL=true` và `DATABASE_CA_CERT` đặt trong biến môi trường của cửa sổ dòng lệnh (không ghi vào `.env` của repo):

```powershell
npm run db:schema
npm run db:seed:all
```

Các seed chỉ thêm ID chưa có, chạy lại được. Kết quả mong đợi sau `db:seed:all`: 300 nhan đề, 700 bản, 200 bạn đọc, khoảng 400 phiếu, 90 phạt, 40 lượt đặt trước (xem [`backend/database/README.md`](../../backend/database/README.md)).

## Rollback và log

Render → service → **Events** chọn bản deploy trước → **Rollback**. Log xem ở tab **Logs**; backend chỉ ghi mã lỗi, không ghi chuỗi kết nối.
