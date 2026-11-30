# Người 1 — Backend nền tảng · Tuần 13

**Gói việc:** dữ liệu mẫu đủ số lượng, ảnh bìa trên Supabase Storage, bốn báo cáo nghiệp vụ, hạ tầng gọi job. **Không làm** lưu thông (trả/gia hạn/đặt trước/phạt) và không sửa hai app.

Mục tiêu cuối tuần: một lệnh dựng được DB có **300 nhan đề / 700 bản / 200 bạn đọc**, ảnh bìa đọc được bằng URL thật, bốn báo cáo trả số liệu đối chiếu được bằng SQL, và job hết giữ 48 giờ có người gọi tự động mỗi 10 phút.

## 0. Phạm vi file

| Được sửa | Không được sửa |
|---|---|
| `backend/database/seeds/platform/` (mới), `backend/database/README.md` | `backend/seed.sql` nội dung cũ (chỉ giữ nguyên, không xoá dòng) |
| `backend/scripts/database.js`, `backend/package.json` (script + dependency) | `backend/src/modules/loans/`, `reservations/`, `fines/`, `jobs/` |
| `backend/src/modules/reports/` (mới), `backend/src/modules/storage/` (mới) | `contracts/`, `docs/api.md`, `docs/business-rules.md` |
| `backend/src/app.js` — **chỉ 2 dòng mount** của báo cáo + storage | `backend/src/modules/catalog/`, `readers/`, `auth/`, `middleware/` |
| `backend/docs/api.md`, `backend/README.md` | `admin-android/`, `client-flutter/` |
| `.github/workflows/` (mới), `render.yaml` | `docs/planning/`, `docs/integration/` |

`backend/src/app.js` và `backend/seed.sql` là hai file giáp ranh. Quy tắc: bạn thêm dòng mount của mình **ngay dưới** `app.use('/api/v1', require('./modules/loans'))`, mỗi router một dòng, không sửa dòng của Người 2. Nếu Người 2 sửa cùng vùng, cả hai giữ đủ dòng khi hợp nhất; Người 2 xử lý conflict trong lúc tích hợp.

## 1. Việc A — Dữ liệu mẫu đủ số lượng

Đề yêu cầu tối thiểu 300 nhan đề, 700 bản sách, 200 bạn đọc (PDF Đề 21). Hiện có 20/40/10 trong `seed.sql`. Sinh phần còn thiếu bằng file SQL **sinh sẵn và commit vào repo**, không chạy script ẩn trên máy.

### 1.1. Cách làm

```text
backend/database/seeds/
  platform/                     # Người 1
    01-bo-sung-danh-muc.sql      # 280 nhan đề + 660 bản
    02-bo-sung-ban-doc.sql       # 190 tài khoản BAN_DOC + 190 hồ sơ bạn đọc
  circulation/                  # Người 2 (không tạo ở đây)
```

- Script sinh: `backend/database/seeds/platform/gen.js` (Node thuần, không kết nối DB), in ra hai file `.sql` ở trên. Chạy `node database/seeds/platform/gen.js` rồi commit cả script và file sinh.
- Chạy: `npm run db:seed:platform` (bạn thêm script này trong `package.json` gọi `scripts/database.js` với thư mục tương ứng) → chạy `seed.sql` trước, rồi các file `platform/` theo thứ tự tên, sau đó `circulation/` của Người 2. Người 2 thêm `db:seed:circulation`; bạn để `db:seed:all` chạy lần lượt cả ba bước.

### 1.2. Yêu cầu dữ liệu

| Đối tượng | Số lượng cuối cùng | Quy ước |
|---|---|---|
| `phan_loai` | thêm 5 (tổng 8) | Ví dụ `LS` Lịch sử, `KT` Kinh tế, `TN` Thiếu nhi, `NN` Ngoại ngữ, `TL` Tài liệu tham khảo |
| `sach` | **300** | 280 dòng mới, `nhan_de` không trùng nhau, `tac_gia` tiếng Việt hợp lý, `nam_xb` 1995–2025, `isbn` sinh `978-604-<5 số>-<3 số>-<1 số>` duy nhất, `anh_bia` để `NULL` (việc B điền sau) |
| `ban_sach` | **700** | 660 bản mới, `ma_ca_biet` từ `BS0041` đến `BS0700`, `vi_tri_ke` dạng `K<1..12>-<01..10>`, ~2% `tinh_trang='HONG'` + `trang_thai='HONG'`, còn lại `TOT`/`RANH` |
| `nguoi_dung` + `ban_doc` | **200** bạn đọc | 190 cặp mới, `email` dạng `bandoc011@thuviendemo.test` (không đụng 12 tài khoản cũ), cùng mật khẩu demo `DemoLib!4211`, `crypt(..., gen_salt('bf', 10))` như `seed.sql` |
| `ban_doc.han_the` | — | 90% hạn thẻ còn 6–24 tháng, 10% đã hết hạn (để thử `THE_HET_HAN`), 5 bạn đọc `trang_thai='KHOA'` |

Ràng buộc bắt buộc:

- **Idempotent**: chạy lại nhiều lần không nhân đôi dữ liệu — dùng dải UUID riêng (`3a…` cho `sach`, `5a…` cho `ban_sach`, `1a…` cho `nguoi_dung`, `6a…` cho `ban_doc`) và `ON CONFLICT (id) DO NOTHING`.
- **Không khẳng định sai về lưu thông**: file của bạn chỉ tạo bản `RANH`/`HONG`, **không** tạo `phieu_muon`, **không** đặt `DANG_MUON` hay `GIU_CHO`. Người 2 dựa vào đúng tập `RANH` này để tạo 400 phiếu và biến ~25 nhan đề thành "hết bản" (cần cho kịch bản đặt trước). Ghi rõ con số "25 nhan đề sẽ bị Người 2 lấy hết bản" trong `database/README.md`.
- Chạy trong `BEGIN … COMMIT` có `pg_advisory_xact_lock(4211, 21)` như `seed.sql`; trên Supabase SQL Editor phải xong dưới 2 phút (nếu lâu, chia file theo lô 100 nhan đề).
- Ảnh hưởng lên `npm test` của Người 2: một số ca đang khẳng định "20 sách". Bạn **không** sửa test; chạy `npm test` sau khi seed và gửi kết quả cho Người 2 kèm danh sách ca hỏng, Người 2 đổi sang lọc theo ID mẫu.

### 1.3. Điều kiện xong

- [ ] DB trống: `db:schema` → `db:seed` → `db:seed:platform` không lỗi; `SELECT count(*)` ra đúng 300/700/200.
- [ ] Chạy lại lần hai không đổi số dòng (idempotent).
- [ ] `GET /api/v1/sach?pageSize=100` trả đủ trang, `meta.total = 300`.
- [ ] Thời gian `db:seed:platform` trên Supabase ghi lại trong `database/README.md`.

## 2. Việc B — Ảnh bìa từ Supabase Storage

Yêu cầu của đề C.2 mục 8: client hiển thị ảnh từ URL có `loadingBuilder`/`errorBuilder`. Cần ít nhất một URL thật cho Người 4.

- Bucket `anh-bia`, chế độ **public read**. Không lưu base64 trong CSDL (PDF B).
- `POST /api/v1/uploads/anh-bia` — `ADMIN`, `THU_THU`; `multipart/form-data` một tệp tên `tep`; ≤ 2 MB; chỉ `image/jpeg`, `image/png`, `image/webp`. Body sai → `400 TEP_KHONG_HOP_LE`, quá cỡ → `413 TEP_QUA_LON`.
- Luồng: kiểm quyền → đọc buffer → gọi Storage REST (`PUT /storage/v1/object/anh-bia/<sachId>.<ext>`) bằng `SUPABASE_SERVICE_KEY` → `PATCH sach SET anh_bia = <publicUrl>` → trả `{ "data": { "sachId": "...", "anhBia": "https://<ref>.supabase.co/storage/v1/object/public/anh-bia/..." } }`.
- `sachId` là tham số truy vấn hoặc trường form; kiểm tra sách tồn tại trước khi upload (404 nếu không).
- Tạo sẵn **1 ảnh bìa mặc định** (tự làm, không lấy ảnh có bản quyền), upload lên bucket, gán URL cho 40 nhan đề đầu để Người 4 có dữ liệu thật; ghi câu SQL gán vào `database/README.md`.
- Ghi endpoint vào `backend/docs/api.md` (không sửa `docs/api.md` của Người 2) và biến `SUPABASE_URL` / `SUPABASE_SERVICE_KEY` vào `backend/README.md`. Tuyệt đối không commit khóa thật.

Điều kiện xong:

- [ ] Upload bằng Postman/curl với token THU_THU → 200, URL mở được bằng trình duyệt ẩn danh.
- [ ] Upload bằng token `BAN_DOC` → 403; không token → 401; tệp `.txt` → 400; tệp 3 MB → 413.
- [ ] `GET /api/v1/sach/{id}` trả `anhBia` là URL `https://…` của bucket.

## 3. Việc C — Bốn báo cáo

Router mới `backend/src/modules/reports/`. Tất cả `xacThuc, choPhep('ADMIN','THU_THU')`, chỉ đọc, tham số dạng `$1, $2` (không nối chuỗi SQL), trả `{data}` và chịu được DB rỗng.

| Endpoint | Query | `data` |
|---|---|---|
| `GET /bao-cao/sach-hot` | `tu`, `den` (ngày, mặc định 90 ngày gần nhất), `gioiHan` (mặc định 10, tối đa 50) | `[{ sachId, nhanDe, tacGia, soLuotMuon }]` — đếm `phieu_muon` theo `ban_sach.sach_id`, sắp giảm dần |
| `GET /bao-cao/qua-han` | `tu`, `den` | `{ tongPhieu, soQuaHan, tyLeQuaHan, soDangMuon, dsQuaHan: [{ phieuMuonId, nhanDe, maThe, hoTen, hanTra, soNgayQuaHan, tienPhatDuKien }] }` — tối đa 20 dòng, sắp quá hạn lâu nhất trước |
| `GET /bao-cao/chua-muon` | `page`, `pageSize` | `{ data: [{ sachId, nhanDe, tacGia, soBan }], meta }` — nhan đề chưa từng có phiếu mượn nào |
| `GET /bao-cao/tien-phat` | `tu`, `den` | `{ tongPhat, daThu, chuaThu, soPhat, theoThang: [{ thang: "2026-11", soTien }] }` |

Quy ước tính (ghi vào `backend/docs/api.md`):

- Quá hạn: `soNgayQuaHan = max(0, ngày(COALESCE(tra_luc, now())) − ngày(han_tra))` theo `Asia/Ho_Chi_Minh`; `tienPhatDuKien` tính bằng **cùng công thức bậc thang** của Người 2 (mục 6 tài liệu tổng hợp: 1–3 ngày 2.000đ, 4–10 ngày 3.000đ, ≥11 ngày 5.000đ). Hai người dùng chung một hàm SQL/JS; nếu Người 2 đã có helper `tinhPhat(soNgay)` trong `fines/`, bạn import lại thay vì viết bản thứ hai — thống nhất với Người 2 trong ngày D1.
- `tyLeQuaHan` trả số thực 0..1, làm tròn 4 chữ số.
- `theoThang` chỉ trả tháng có dữ liệu, sắp tăng dần, tối đa 24 tháng.

Điều kiện xong:

- [ ] Mỗi báo cáo có một câu SQL đối chiếu bằng tay chạy trên Supabase, kết quả khớp JSON; dán cả hai vào `docs/testing/evidence/p1/`.
- [ ] Gọi bằng token `BAN_DOC` → 403; thiếu token → 401; `tu > den` → 400 `DU_LIEU_KHONG_HOP_LE`; `gioiHan=500` → 400.
- [ ] DB rỗng trả mảng rỗng / số 0, không 500.
- [ ] Người 3 đọc được JSON này để vẽ biểu đồ (gửi trước D4).

## 4. Việc D — Hạ tầng gọi job hết giữ 48 giờ

Job do Người 2 viết (`POST /api/v1/internal/jobs/thu-vien`, header `x-job-secret` so với biến `JOB_SECRET`). Bạn lo phần "có người gọi":

- `.github/workflows/job-thu-vien.yml`: `schedule: cron '*/10 * * * *'` + `workflow_dispatch`; một bước `curl` gọi `POST ${{ secrets.API_URL }}/api/v1/internal/jobs/thu-vien` với header `x-job-secret: ${{ secrets.JOB_SECRET }}`, `--max-time 120`, in mã HTTP; thất bại thì job đỏ để thấy ngay.
- Cùng workflow ping `GET /health` để Render không ngủ và Supabase không bị tạm dừng sau 7 ngày (PDF B.1).
- Viết trong `backend/README.md`: cần đặt secret `API_URL` và `JOB_SECRET` trong GitHub → Settings → Secrets; và `JOB_SECRET` trong Render → Environment. Không dán giá trị thật vào repo.
- Nếu repo private và Actions bị giới hạn phút, ghi rõ trong `docs/testing/evidence/p1/` rằng phương án dự phòng là gọi tay endpoint trước buổi demo (đề chỉ cần chứng minh job chạy đúng, không bắt buộc cron).

Điều kiện xong:

- [ ] Workflow chạy tay (`workflow_dispatch`) → log có mã 200.
- [ ] Gọi endpoint khi `JOB_SECRET` sai → 401; Người 2 xác nhận hành vi này trong test của anh ấy.

## 5. Bằng chứng và commit

Bỏ vào `docs/testing/evidence/p1/`: kết quả `count(*)` ba bảng, ảnh chụp bốn màn Postman/curl, câu SQL đối chiếu báo cáo, log workflow, ảnh URL ảnh bìa mở trên trình duyệt.

Gợi ý 4 commit (mỗi commit một việc thật, thông điệp mô tả việc đã làm):

```text
seed(platform): sinh 280 nhan de, 660 ban sach, 190 ban doc cho du so lieu de
feat(reports): bon bao cao sach hot, qua han, chua muon, tien phat
feat(storage): upload anh bia len Supabase Storage va gan vao sach
chore(ci): workflow goi job het giu 48 gio moi 10 phut
```

## 6. Điều kiện nghiệm thu của gói việc

- [ ] `db:schema` + `db:seed` + `db:seed:platform` trên DB trống ra 300/700/200; chạy lại không nhân đôi.
- [ ] Bốn `/bao-cao/*` trả đúng, có câu SQL đối chiếu, đúng quyền 401/403.
- [ ] Ảnh bìa: endpoint upload hoạt động, ít nhất 40 nhan đề có `anh_bia` là URL public thật.
- [ ] Workflow gọi job + ping `/health` chạy được bằng `workflow_dispatch`.
- [ ] `backend/docs/api.md` và `backend/README.md` đã cập nhật; không có khóa thật trong repo.
- [ ] `npm test` chạy lại và kết quả được gửi cho Người 2 (kèm danh sách ca hỏng do số lượng seed, nếu có).
- [ ] Ít nhất 3 commit bằng tài khoản `NguyenDucQuang`.

## 7. Rủi ro

| Rủi ro | Phương án |
|---|---|
| File SQL sinh ra quá lớn, Supabase SQL Editor từ chối | Chia theo lô 100 nhan đề / 200 bản; hoặc dùng `npm run db:seed:platform` từ máy với `DATABASE_URL` pooler |
| 190 tài khoản bcrypt làm seed chậm | `gen_salt('bf', 10)` như `seed.sql`; nếu > 2 phút, giảm còn 8 cho dữ liệu mẫu và ghi chú |
| Test của Người 2 hỏng vì số lượng thay đổi | Không sửa test; báo ngay trong D1–D2 để Người 2 đổi sang lọc theo ID mẫu trước khi ghép |
| Báo cáo đếm khác với app hiển thị | Dùng đúng định nghĩa quá hạn ở mục 3, không tự đặt công thức thứ hai |
| Storage free 1 GB | Chỉ upload ảnh ≤ 2 MB, không upload 700 ảnh; ảnh mặc định dùng chung |
