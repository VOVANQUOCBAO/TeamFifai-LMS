# Backend thư viện · Tuần 13

Phần nền tảng do Nguyễn Đức Quang phụ trách. Backend dùng Node.js 20, Express 4, PostgreSQL, `pg`, bcrypt và JWT. [OpenAPI v1.0.0](../contracts/openapi.yaml) và [hợp đồng DB](../contracts/database.md) là nguồn chuẩn cho mốc tuần 11. [Tài liệu gọi API](docs/api.md) có quyền và lệnh kiểm tra.

## 1. Cài đặt và cấu hình

Từ thư mục `backend/`, dùng Node.js 20 và PostgreSQL 15 trở lên. Tạo một database demo trống rồi chạy:

```powershell
npm ci
Copy-Item .env.example .env
node -e "console.log(require('node:crypto').randomBytes(32).toString('hex'))"
```

Đặt chuỗi kết nối demo trong `DATABASE_URL` và đầu ra lệnh sinh khóa trong `JWT_SECRET` của `.env`. `PORT` mặc định là `3000`. `DATABASE_SSL` mặc định là `true`. Đặt `false` cho PostgreSQL thử nghiệm cục bộ chạy không TLS. Khi máy chủ dùng CA riêng, `DATABASE_CA_CERT` nhận chứng chỉ CA PEM, với xuống dòng thật hoặc `\n`.

## 2. Dựng dữ liệu và chạy

```powershell
npm run db:schema
npm run db:seed:platform
npm start
```

`schema.sql` dựng 10 bảng cùng các khóa ngoại, ràng buộc và index. `db:seed:platform` nạp `seed.sql` và seed nền tảng để đạt 300 nhan đề, 700 bản và 200 bạn đọc. `db:seed:all` nạp thêm seed lưu thông khi thư mục của Người 2 có mặt. Xem [dữ liệu và migration](database/README.md) để biết thứ tự nạp và cách gán ảnh bìa. `npm start` khởi động máy chủ HTTP.

Gọi `http://localhost:3000/health` để kiểm tra kết nối PostgreSQL. Hai app dùng base URL `http://localhost:3000/api/v1/` khi truy cập được máy này, hoặc base URL HTTPS của Render khi chạy live.

## 3. Kiểm thử

Dùng database PostgreSQL thử nghiệm riêng. Bộ `npm test` hiện dùng số lượng của seed Tuần 11, nên chạy `db:schema` rồi `db:seed` trên DB trống để kiểm tra bộ đó. Kết quả khi chạy cùng seed Tuần 13 có trong [bằng chứng kiểm thử](../docs/testing/evidence/p1/README.md).

```powershell
$env:TEST_DATABASE_URL = 'postgresql://postgres:local-password@127.0.0.1:5432/thu_vien_demo'
npm test
```

Dùng `TEST_DATABASE_SSL=true` nếu DB kiểm thử yêu cầu TLS. Kiểm tra bộ hợp đồng từ thư mục gốc bằng `python contracts/verify_contracts.py`.

## 4. Supabase và Render

1. Trong Supabase, mở **Connect → Session pooler**, lấy chuỗi kết nối cổng `5432`. Dùng PostgreSQL owner của dự án demo để chạy `npm run db:schema` rồi `npm run db:seed:platform` với `DATABASE_SSL=true` và CA phù hợp.
2. Trong Render, dùng [Blueprint](../render.yaml) trên nhánh `member2/integration`. Từ dashboard, đặt `DATABASE_URL`, `DATABASE_CA_CERT` nếu cần và `JWT_SECRET` theo cấu hình dịch vụ.
3. Tạo bucket public `anh-bia` theo [hướng dẫn dữ liệu](database/README.md). Đặt `SUPABASE_URL` là Project URL HTTPS và `SUPABASE_SERVICE_KEY` là khóa máy chủ Supabase (`sb_secret_…` hoặc khóa legacy `service_role`) trong Render Environment. Khi chạy local, đặt các biến này trong `.env`.
4. Sau khi Render triển khai, kiểm tra `/health`, bốn báo cáo và upload bìa trên URL HTTPS. Base URL của hai app có hậu tố `/api/v1/`.

[Chuỗi kết nối và CA của Supabase](https://supabase.com/docs/guides/database/connecting-to-postgres) · [Triển khai Express trên Render](https://render.com/docs/deploy-node-express-app) · [Chọn phiên bản Node trên Render](https://render.com/docs/node-version)

## Job hết giữ 48 giờ

Trong **GitHub → Settings → Secrets and variables → Actions**, đặt `API_URL` là URL gốc HTTPS của dịch vụ Render, ví dụ `https://teamfifai-lms-api.onrender.com`, và đặt `JOB_SECRET`. Trong **Render → Environment**, đặt `JOB_SECRET` cùng giá trị. Nhập các giá trị trên dashboard.

Sau khi workflow có trên nhánh mặc định và endpoint của Người 2 đã deploy, vào **Actions → Job thư viện → Run workflow**. Workflow chạy mỗi 10 phút, gọi `GET /health` để kiểm tra Render và kết nối DB, rồi gọi job bằng `x-job-secret`. Hai bước ghi mã HTTP và yêu cầu 200.

## Dữ liệu demo

| Email | Vai trò |
|---|---|
| `admin@thuviendemo.test` | `ADMIN` |
| `thuthu@thuviendemo.test` | `THU_THU` |
| `bandoc@thuviendemo.test` | `BAN_DOC` |

Ba tài khoản trong [hợp đồng demo](../contracts/demo-ids.json) dùng mật khẩu `DemoLib!4211` trên DB thử nghiệm. Seed gốc gồm 20 nhan đề, 40 bản, 10 bạn đọc và 12 tài khoản. `BD0001` đủ điều kiện mượn `BS0001`. `BD0002` đang mượn `BS0002`. `BD0003` hết hạn, `BD0004` có thẻ khóa, `BD0005` còn nợ 12.000 VNĐ và `BD0006` đang mượn 2/3 bản. Tài khoản `bandoc10@thuviendemo.test` để kiểm tra khóa đăng nhập.

## Bàn giao module mượn

`src/db.js` xuất `{ pool }`. `src/middleware/auth.js` xuất `{ xacThuc, choPhep }`, trong đó `xacThuc` đặt `req.nguoiDung = { id, vaiTro }`. Người 2 thay router tại `src/modules/loans/index.js`, đã mount dưới `/api/v1`. Thêm `express.json()` trên route ghi sau middleware xác thực/phân quyền khi xử lý body. Dùng một client lấy từ `pool.connect()` cho toàn bộ transaction, khóa `ban_doc` rồi `ban_sach` theo hợp đồng DB và `release()` ở `finally`.
