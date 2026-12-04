# Dữ liệu và migration backend

[`../schema.sql`](../schema.sql) là migration khởi đầu cho DB trống, theo [hợp đồng tuần 11](../../contracts/database.md). Chạy `npm run db:schema` từ `backend/`. Giữ migration khởi đầu khi thêm thay đổi đã áp dụng. Đặt migration tiếp theo trong `migrations/` và phối hợp người phụ trách backend để cấp số.

[`../seed.sql`](../seed.sql) tạo dữ liệu demo qua `npm run db:seed`. [ID và tài khoản demo](../../contracts/demo-ids.json) dùng chung cho cả hai app. Mỗi script chạy trong một transaction. Seed chỉ thêm các ID chưa có, giữ trạng thái lưu thông hiện tại và dùng ngày Việt Nam để tính hạn thẻ khi tạo mới. Dùng DB demo trống khi cần khởi tạo lại dữ liệu.

## Dữ liệu mẫu Tuần 13

Từ thư mục `backend/`, chạy trên cơ sở dữ liệu demo đã đặt `DATABASE_URL`:

```powershell
npm run db:schema
npm run db:seed:platform
```

`db:seed:platform` chạy `seed.sql` rồi chạy hai tệp SQL nền tảng theo thứ tự tên. Có thể chạy lại `db:seed` hoặc `db:seed:platform` vì các bản ghi hiện có được giữ nguyên. `db:seed:all` chạy seed gốc, nền tảng, rồi seed lưu thông theo thứ tự tên khi Người 2 bổ sung thư mục `database/seeds/circulation/`. Tạo lại SQL bằng `node database/seeds/platform/gen.js`.

Seed nền tảng thêm 280 nhan đề, 660 bản sách và 190 bạn đọc. ISBN demo dùng mẫu của đặc tả. Bản mới có trạng thái `RANH` hoặc `HONG`. Người 2 sẽ lấy hết bản của khoảng 25 nhan đề trong seed lưu thông. Các tệp seed nền tảng dùng khóa giao dịch `pg_advisory_xact_lock(4211, 21)`.

```sql
SELECT (SELECT count(*) FROM sach) AS nhan_de,
       (SELECT count(*) FROM ban_sach) AS ban_sach,
       (SELECT count(*) FROM ban_doc) AS ban_doc;
```

Trên DB demo trống, kết quả mong đợi là `300 / 700 / 200`.

Ngày 04/12/2026, trên PostgreSQL 17.12 cục bộ, `db:seed:platform` mất 19,30 giây khi nạp lần đầu sau seed gốc và 2,78 giây khi chạy lại. Cả hai lần đều trả 300 / 700 / 200. Thời gian trên Supabase chờ phép đo của nhóm khi có kết nối DB demo.

## Ảnh bìa mặc định

Tạo bucket `anh-bia` với **Public bucket** bật. Upload [bia-mac-dinh.png](seeds/platform/bia-mac-dinh.png) lên thư mục gốc của bucket và mở URL công khai bằng trình duyệt ẩn danh. Thay `<project-ref>` bằng mã dự án trong URL đã kiểm tra rồi chạy SQL:

```sql
WITH first_titles AS (
  SELECT id FROM sach ORDER BY id LIMIT 40
)
UPDATE sach
SET anh_bia = 'https://<project-ref>.supabase.co/storage/v1/object/public/anh-bia/bia-mac-dinh.png'
WHERE id IN (SELECT id FROM first_titles) AND anh_bia IS NULL;
```

Câu lệnh giữ các ảnh bìa đã gán khi chạy lại.
