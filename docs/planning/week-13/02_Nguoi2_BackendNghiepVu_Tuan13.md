# Người 2 — Backend nghiệp vụ và tích hợp · Tuần 13

**Gói việc:** chủ hợp đồng v1.1.0, toàn bộ nghiệp vụ lưu thông còn lại (trả, gia hạn, đặt trước, giữ 48 giờ, phạt, job), và ghép hệ thống sau khi ba người kia đẩy nhánh.

Đây là phần được chấm kỹ nhất của đề 21 (PDF mục E.1, *tính đúng đắn nghiệp vụ* 1,0 điểm): **mượn theo bản, đặt trước theo nhan đề, giữ bản vừa trả cho người đầu hàng đợi 48 giờ, phạt bậc thang**. Mọi quyết định nghiệp vụ nằm ở backend; app chỉ hiển thị và gửi yêu cầu.

## 0. Phạm vi file

| Được sửa | Không được sửa |
|---|---|
| `contracts/openapi.yaml`, `contracts/policies.json`, `contracts/fixtures/`, `contracts/manifest.json`, `contracts/database.md` | `backend/src/modules/reports/`, `storage/` (Người 1) |
| `docs/api.md`, `docs/business-rules.md`, `docs/decisions.md`, `docs/integration/`, `README.md` | `backend/database/seeds/platform/`, `backend/scripts/`, `backend/package.json` (Người 1) |
| `backend/src/modules/loans/`, `reservations/`, `fines/`, `jobs/` | `admin-android/` (Người 3) — trừ khi tích hợp, phải báo trước |
| `backend/src/app.js` (mount router), `backend/seed.sql`, `backend/tests/` | `client-flutter/` (Người 4) — trừ khi tích hợp, phải báo trước |
| `backend/src/modules/readers/` (chỉ khi thêm trường bạn đọc cho hàng đợi) | `backend/src/modules/auth/`, `catalog/`, `middleware/`, `shared/` |
| `docs/OWNERSHIP.md`, `docs/planning/assignment.md` (điền tên thật + tỷ lệ) | `docs/planning/week-13/` (kế hoạch này, chỉ sửa khi cả nhóm đồng ý) |

Giáp ranh cần nhớ:

- `backend/src/app.js` có thêm 2 dòng mount báo cáo + storage của Người 1. **Không xoá** hai dòng đó khi rebase; thứ tự: `auth`, `sach`, `ban-doc`, `loans`, `reservations`, `fines`, `reports`, `storage`, `jobs`.
- `backend/seed.sql`: bạn sửa dòng `phat` (mục 7.2). Người 1 không sửa file này, chỉ thêm file trong `database/seeds/platform/`.
- `npm test` chứa hai khẳng định sẽ hỏng khi có dữ liệu mới (mục 7.3). Bạn là người sửa test.

## 1. Việc A — Phát hành hợp đồng v1.1.0 (xong trong ngày D1)

Bốn người cùng code từ một bản đặc tả; nếu bạn chậm bước này, ba người kia vẫn dựng được giao diện từ mục 5 của tài liệu tổng hợp, nhưng họ sẽ không biết chính xác mã lỗi.

- [ ] `contracts/policies.json`: `contractVersion: "1.1.0"`, `scope: "week13"`, thêm `maxRenewals: 1`, `renewExtraDays: 7`, `holdHours: 48`, `fineTiers` (ba bậc), `overdueDayRule`, `reservationOrder`, `maxReservationsPerReader: 1`.
- [ ] `contracts/openapi.yaml`: 17 đường dẫn ở mục 5 tài liệu tổng hợp, kèm 8 mã lỗi mới, request body và response mẫu. Giữ nguyên mọi đường dẫn v1.0.0.
- [ ] `contracts/fixtures/`: mỗi endpoint mới một cặp file `*.json` (thành công + một lỗi 409 tiêu biểu), đặt tên theo mẫu hiện có.
- [ ] `contracts/manifest.json` + `contracts/fixture-map.json`: thêm bản ghi cho file mới để `python contracts/verify_contracts.py` đọc được.
- [ ] `docs/api.md`: bảng đường dẫn, quyền, tham số, mã lỗi. `docs/business-rules.md`: chốt số ở mục 6 tài liệu tổng hợp. `docs/decisions.md`: ghi 4 quyết định mới (bậc thang lũy tiến, quy tắc ngày quá hạn, giữ 48 giờ không kiểm tra điều kiện, phát sách kiểm tra điều kiện tại quầy).
- [ ] Gắn tag `contract-v1.1.0`, báo trong nhóm kèm câu `python contracts/verify_contracts.py` chạy ra `OK`.

## 2. Việc B — Nhận trả và phạt bậc thang (`PATCH /api/v1/phieu-muon/:id/tra`)

Đây là endpoint chặn cả hai app; **làm xong trước D3** theo đúng thứ tự này rồi mới sang việc D.

### 2.1. Thứ tự khóa (áp dụng cho mọi transaction của tuần này)

```text
sach → ban_doc → dat_truoc → phieu_muon → ban_sach
```

Chỉ lấy khóa mình cần; nếu lấy nhiều thì lấy theo đúng thứ tự trên. Lý do: `POST /phieu-muon` của tuần 11 đang khóa `ban_doc` → `ban_sach` (đúng thứ tự), còn trả sách phải khóa `sach` để kiểm hàng đợi trước khi khóa `ban_sach`, nếu không sẽ có vòng chờ chéo với đặt trước.

### 2.2. Các bước trong một transaction

1. Đọc phiếu (không khóa) để lấy `ban_sach_id`, `ban_doc_id`, `sach_id`. Không thấy → 404.
2. `SELECT … FROM sach WHERE id = $1 FOR UPDATE`.
3. `SELECT … FROM ban_doc WHERE id = $2 FOR UPDATE`.
4. `SELECT … FROM phieu_muon WHERE id = $3 FOR UPDATE`; nếu `trang_thai = 'DA_TRA'` → `409 PHIEU_DA_TRA`.
5. `SELECT … FROM ban_sach WHERE id = $4 FOR UPDATE`.
6. Tính phạt (2.3) → nếu > 0 ngày, `INSERT INTO phat …` (một dòng cho mỗi phiếu, `UNIQUE phieu_muon_id` là lưới an toàn).
7. `UPDATE phieu_muon SET tra_luc = date_trunc('second', now()), trang_thai = 'DA_TRA'`.
8. Tìm người đứng đầu hàng đợi: `SELECT id, ban_doc_id FROM dat_truoc WHERE sach_id = $1 AND trang_thai = 'DANG_CHO' ORDER BY dat_luc, id LIMIT 1 FOR UPDATE`.
   - **Có**: `UPDATE dat_truoc SET trang_thai = 'DANG_GIU', ban_sach_id = $bs, giu_den_luc = now() + interval '48 hours'`; `UPDATE ban_sach SET trang_thai = 'GIU_CHO'`. Ghi nhật ký `GIU_CHO_DAT_TRUOC`.
   - **Không**: `UPDATE ban_sach SET trang_thai = CASE WHEN tinh_trang = 'TOT' THEN 'RANH' ELSE 'HONG' END`.
9. Ghi `nhat_ky_thu_vien` loại `TRA_SACH` (kèm `phieu_muon_id`, `nguoi_thuc_hien = req.nguoiDung.id`).
10. Trả `200`:

```json
{ "data": {
    "phieu": { "id": "…", "banDocId": "…", "banSachId": "…", "nhanDe": "…", "maCaBiet": "BS0001",
               "muonLuc": "2026-11-17T02:00:00Z", "hanTra": "2026-12-01T02:00:00Z",
               "traLuc": "2026-12-03T03:10:00Z", "soLanGiaHan": 0, "trangThai": "DA_TRA" },
    "phat": { "id": "…", "soNgayQuaHan": 2, "soTien": 4000, "daThu": false, "thuLuc": null },
    "giuCho": { "datTruocId": "…", "hoTen": "Bạn đọc Demo", "giuDenLuc": "2026-12-05T03:10:00Z" } } }
```

`phat` là `null` khi không quá hạn; `giuCho` là `null` khi không có hàng đợi. Body phải là `{}` (không có trường lạ) — giữ đúng phong cách kiểm tra body của tuần 11.

### 2.3. Công thức phạt

- `soNgayQuaHan = max(0, date(tra_luc AT TIME ZONE 'Asia/Ho_Chi_Minh') − date(han_tra AT TIME ZONE 'Asia/Ho_Chi_Minh'))`. Trả trong đúng ngày hạn = 0 ngày.
- Tiền tính theo **bảng `bieu_phat`** (không hard-code trong code), bậc thang lũy tiến: ngày thứ *n* tính theo bậc chứa *n*.
- Dữ liệu bậc: `(1,3,2000)`, `(4,10,3000)`, `(11,NULL,5000)`.
- Ví dụ: 12 ngày = 3×2.000 + 7×3.000 + 2×5.000 = **37.000đ**; 4 ngày = 6.000 + 3.000 = **9.000đ**.
- Hàm dùng chung: `tinhPhat(soNgay) → { soTien, chiTiet: [{ tu, den, soNgay, tien }] }` đặt trong `backend/src/modules/fines/tinh-phat.js`, export để Người 1 dùng lại cho `/bao-cao/qua-han` và `/bao-cao/tien-phat`. **Không viết công thức thứ hai ở đâu khác.**

### 2.4. Trạng thái sau khi trả (bảng phải thuộc lòng khi bảo vệ)

| Điều kiện lúc trả | `ban_sach.trang_thai` | `dat_truoc` |
|---|---|---|
| Có người `DANG_CHO` đầu hàng | `GIU_CHO` | `DANG_GIU`, `giu_den_luc = now() + 48h`, gắn `ban_sach_id` |
| Không có ai chờ | `RANH` (bản `TOT`) hoặc `HONG` | không đổi |
| Bản bị hỏng khi trả | `HONG` | không đổi; không giữ cho ai |

## 3. Việc C — Gia hạn (`PATCH /api/v1/phieu-muon/:id/gia-han`)

- Quyền: `ADMIN`, `THU_THU`; `BAN_DOC` chỉ được gia hạn phiếu của chính mình (lấy `ban_doc` từ JWT, không nhận id từ app).
- Từ chối `409 GIA_HAN_KHONG_DUOC` khi: phiếu đã trả; phiếu đã quá hạn (`han_tra < now()`); `so_lan_gia_han >= 1`; nhan đề đang có `dat_truoc` ở `DANG_CHO`/`DANG_GIU`; hạn mới vượt `ban_doc.han_the`.
- Thành công: `han_tra = han_tra + interval '7 days'`, `so_lan_gia_han + 1`, ghi nhật ký `GIA_HAN`, trả `{data: Loan}`.
- Thứ tự khóa: đọc phiếu → khóa `sach` → khóa `ban_doc` → khóa `phieu_muon` → đọc lại và kiểm tra lại mọi điều kiện (trạng thái có thể đổi giữa hai lần đọc).
- Ghi rõ trong response và trong `docs/api.md`: lý do từ chối trả bằng `message` tiếng Việt đúng một câu người dùng hiểu được (app hiển thị nguyên văn).

## 4. Việc D — Đặt trước, hàng đợi, giữ 48 giờ

### 4.1. Máy trạng thái

```text
dat_truoc:  DANG_CHO ──(trả sách tới lượt)──▶ DANG_GIU ──(phát sách)──▶ DA_NHAN
                │                                 │
                │                                 └──(quá 48h)──▶ HET_HAN
                └──(người đọc hủy)──▶ DA_HUY

ban_sach:   RANH ──(trả sách, có người chờ)──▶ GIU_CHO ──(phát sách)──▶ DANG_MUON
                                                  └──(hết hạn giữ / hủy)──▶ RANH
```

### 4.2. `POST /dat-truoc` — body `{ "sachId": "…" }`

`BAN_DOC`; một transaction:

1. Lấy `ban_doc` từ JWT (không có hồ sơ → 404).
2. Khóa `sach FOR UPDATE` (theo `sachId`; không thấy → 404).
3. Đếm bản khả dụng `tinh_trang='TOT' AND trang_thai='RANH'`; nếu **> 0** → `409 SACH_CON_BAN_RANH` ("Sách còn bản rảnh, không cần đặt trước").
4. Bạn đọc `KHOA` hoặc tài khoản `KHOA` → `409 BAN_DOC_BI_KHOA`; thẻ hết hạn → `409 THE_HET_HAN`.
5. Đã có lượt `DANG_CHO`/`DANG_GIU` cho cùng `sach_id` + `ban_doc_id` → `409 DA_CO_DAT_TRUOC`.
6. `INSERT dat_truoc (sach_id, ban_doc_id, dat_luc, trang_thai) VALUES ($1,$2, now(), 'DANG_CHO')`.
7. `thuTu` = số lượt đang hoạt động có `(dat_luc, id)` nhỏ hơn lượt mới; trả `201`:

```json
{ "data": { "id": "…", "sachId": "…", "nhanDe": "Đất rừng phương Nam", "thuTu": 1,
            "trangThai": "DANG_CHO", "datLuc": "2026-12-01T04:00:00Z",
            "giuDenLuc": null, "banSachId": null } }
```

### 4.3. `GET /dat-truoc/cua-toi`

`BAN_DOC`; danh sách lượt đang hoạt động + lịch sử ngắn, mỗi dòng có `thuTu` (1-based, tính lúc trả lời), `nhanDe`, `tacGia`, `trangThai`, `datLuc`, `giuDenLuc`, `banSachId`, `maCaBiet` (khi đã giữ), `coTheHuy` (true với `DANG_CHO`/`DANG_GIU`). Phân trang `page/pageSize`; trước khi trả lời gọi bước dọn hết hạn (mục 6.2) để vị trí luôn đúng.

### 4.4. `DELETE /dat-truoc/:id`

Chủ lượt (theo JWT) hoặc `THU_THU`/`ADMIN`. `DA_HUY`/`DA_NHAN`/`HET_HAN` → `409 DAT_TRUOC_DA_HUY`. Hủy lượt `DANG_GIU`: trả `ban_sach` về `RANH` rồi gọi `giuChoNguoiKeTiep(sachId)` để nhường bản cho người kế tiếp ngay, không để trống. Ghi nhật ký `HUY_DAT_TRUOC`.

### 4.5. `GET /dat-truoc?sachId=` và `POST /dat-truoc/:id/nhan`

- `GET` (ADMIN/THU_THU): toàn bộ hàng đợi của một nhan đề, kèm `hoTen`, `maThe`, `thuTu`, `trangThai`, `giuDenLuc`. Đây là dữ liệu cho màn "Hàng đợi" của Người 3.
- `POST …/nhan` (ADMIN/THU_THU): phát sách cho người đã được giữ. Một transaction, thứ tự khóa `sach → ban_doc → dat_truoc → ban_sach`:
  1. Lượt phải `DANG_GIU`; `DANG_CHO` → `409 DAT_TRUOC_CHUA_GIU` ("Chưa tới lượt giữ"), `HET_HAN`/`DA_HUY` → `409 DAT_TRUOC_HET_HAN` / `DAT_TRUOC_DA_HUY`.
  2. Kiểm tra lại điều kiện mượn **tại quầy**: bạn đọc/tài khoản bị khóa, thẻ hết hạn, còn nợ phạt, đã đạt giới hạn → trả đúng mã 409 như `POST /phieu-muon`; **giữ nguyên** lượt `DANG_GIU` để thủ thư có thể hủy và nhường người kế.
  3. Tạo phiếu mượn bằng **chính hàm `taoPhieuMuon(client, {banDocId, banSachId}, staffId)`** đã tách ra từ `POST /phieu-muon` — không chép lại logic (một nguồn duy nhất cho hạn mượn 336 giờ, trạng thái bản, nhật ký).
  4. `dat_truoc.trang_thai='DA_NHAN'`, `ban_sach.trang_thai='DANG_MUON'`; trả `201 {data:{ phieuMuon, datTruoc }}`.

## 5. Việc E — Thu phạt

- `GET /phat?daThu=&banDocId=&page=&pageSize=` (ADMIN/THU_THU): `[{ id, phieuMuonId, nhanDe, maThe, hoTen, soNgayQuaHan, soTien, daThu, thuLuc, hanTra, traLuc }]` + `meta`.
- `PATCH /phat/:id/thu` (ADMIN/THU_THU): đã thu → `409 PHAT_DA_THU`; ngược lại `da_thu = true`, `thu_luc = date_trunc('second', now())`, nhật ký `THU_PHAT`, trả `{data: Fine}`.
- `GET /bieu-phat` — **tuỳ chọn**, không nằm trong 17 đường dẫn bắt buộc ở mục 5 tài liệu tổng hợp: nếu làm thì thêm vào hợp đồng, nếu không thì app hiển thị bảng ba bậc tĩnh đọc từ `strings.xml`. Anh chỉ cần ba bậc đó có trong `contracts/policies.json`.
- Không xóa khoản phạt. Sửa số tiền không cho phép; nếu tính sai thì hủy bằng cách hoàn phiếu (ghi vào `decisions.md` là chưa hỗ trợ).

## 6. Việc F — Job hết giữ 48 giờ

### 6.1. Endpoint

`POST /api/v1/internal/jobs/thu-vien`, header `x-job-secret` phải khớp `process.env.JOB_SECRET` (thiếu/sai → `401`, không dùng JWT). Body `{}`; trả `{data:{ hetGiu: <số lượt>, giuChoMoi: <số lượt mới được giữ>, luc: <ISO> }}`. Không log secret.

### 6.2. Dọn hết hạn (dùng chung cho job và lazy sweep)

Một transaction nhỏ, khóa theo `sach`:

1. Chọn `dat_truoc` `DANG_GIU` có `giu_den_luc < now()` → `HET_HAN`; bản tương ứng `GIU_CHO → RANH` (nếu `tinh_trang='TOT'`).
2. Với mỗi nhan đề vừa giải phóng, gọi `giuChoNguoiKeTiep(sachId)`.
3. Idempotent: chạy hai lần liên tiếp lần hai trả `hetGiu: 0`.

`giuChoNguoiKeTiep(sachId)`: nếu có bản `RANH` + có lượt `DANG_CHO` đầu hàng → gán `DANG_GIU` + `giu_den_luc = now() + 48h` + bản `GIU_CHO`. Không có bản rảnh thì thôi.

**Lazy sweep:** gọi `donHetHan()` ở đầu `GET /dat-truoc/cua-toi`, `GET /dat-truoc`, `POST /dat-truoc/:id/nhan`. Nhờ vậy demo đúng dù GitHub Actions chưa kịp chạy, và không phụ thuộc Người 1.

## 7. Việc G — Dữ liệu lưu thông và sửa lệch số

### 7.1. Seed lưu thông (sau khi Người 1 đã seed 300/700/200)

`backend/database/seeds/circulation/` + `gen-circulation.js`, dải UUID riêng (`7a…` phiếu mượn, `8a…` phạt, `9a…` đặt trước), idempotent, chạy được trên Supabase dưới 2 phút:

- **400 phiếu mượn** rải trong 90 ngày: ~330 `DA_TRA` (khoảng 90 phiếu trả quá hạn, có dòng `phat` tính đúng công thức bậc thang, ~60% đã thu), 70 `DANG_MUON` (khoảng 15 phiếu đã quá hạn để màn Báo cáo có số).
- **40 lượt đặt trước**: 30 `DANG_CHO` trên ~12 nhan đề, 6 `DANG_GIU` (nhớ đặt bản tương ứng thành `GIU_CHO`), 4 `DA_HUY`.
- **Khoảng 25 nhan đề không còn bản rảnh** (do các phiếu `DANG_MUON` + `GIU_CHO` phủ hết bản) để kịch bản đặt trước của Flutter có dữ liệu thật.
- Không đụng vào 7 phiếu + 2 phạt mẫu của `seed.sql` (`BD0001` + `BS0001` phải còn nguyên trạng thái để demo).

### 7.2. Sửa lệch số phạt trong `seed.sql`

Hai dòng `phat` hiện ghi 4 ngày = 12.000đ, không khớp bậc thang (4 ngày = 9.000đ). Sửa `so_tien` thành `9000` cho cả hai dòng, cập nhật câu "BD0005 còn nợ 12.000 VNĐ" trong `backend/README.md` thành 9.000, và ghi lý do trong `docs/decisions.md`. Không đổi số ngày quá hạn để giữ nguyên kịch bản test.

### 7.3. Sửa test theo dữ liệu mới

- `backend/tests/integration/platform.test.js:119` đang khẳng định danh sách sách có đúng 20 dòng. Đổi sang lọc theo dải ID mẫu (`nhan_de` của 20 nhan đề seed cũ hoặc `ma_ca_biet` BS0001..) và khẳng định `meta.total >= 300`.
- `platform.test.js:159` khẳng định nợ phạt `12000` → đổi thành `9000`.

## 8. Việc H — Kiểm thử

Thêm `backend/tests/integration/circulation.test.js` (chạy cùng `npm test`), dùng DB thử nghiệm đã seed, tự dọn dữ liệu sau mỗi ca.

| # | Ca | Kết quả mong đợi |
|---|---|---|
| 1 | Trả phiếu đúng hạn | 200, `phat: null`, bản `RANH`, nhật ký `TRA_SACH` |
| 2 | Trả phiếu quá hạn 1 / 3 / 4 / 10 / 11 / 12 ngày | `soTien` = 2.000 / 6.000 / 9.000 / 30.000 / 35.000 / 37.000 (đúng bậc thang lũy tiến) |
| 3 | Trả lại phiếu đã trả | 409 `PHIEU_DA_TRA` |
| 4 | Trả khi có người chờ | Bản `GIU_CHO`, lượt `DANG_GIU`, `giuDenLuc` = lúc trả + 48h, nhật ký `GIU_CHO_DAT_TRUOC` |
| 5 | Hai yêu cầu trả cùng một phiếu (Promise.all) | Đúng 1 thành công, 1 `409 PHIEU_DA_TRA`, chỉ 1 dòng `phat` |
| 6 | Gia hạn hợp lệ | `han_tra` +7 ngày, `so_lan_gia_han = 1` |
| 7 | Gia hạn lần hai / khi đã quá hạn / khi còn lượt đặt trước / khi hạn thẻ ngắn hơn | 409 `GIA_HAN_KHONG_DUOC`, cả bốn biến thể |
| 8 | Hai bạn đọc đặt trước cùng nhan đề hết bản (Promise.all) | `thuTu` 1 và 2, không trùng vị trí, hai dòng `DANG_CHO` |
| 9 | Đặt trước khi còn bản rảnh / đặt trùng nhan đề / đặt khi thẻ hết hạn | 409 `SACH_CON_BAN_RANH` / `DA_CO_DAT_TRUOC` / `THE_HET_HAN` |
| 10 | Hủy lượt `DANG_GIU` | Bản `RANH`, người kế tiếp được `DANG_GIU` ngay |
| 11 | Phát sách cho người `DANG_CHO` (chưa giữ) | 409 `DAT_TRUOC_CHUA_GIU` |
| 12 | Phát sách cho người `DANG_GIU` | 201, có phiếu mượn mới, bản `DANG_MUON`, lượt `DA_NHAN`, hạn trả = +336h |
| 13 | Phát sách cho người đang nợ phạt | 409 `CON_NO_PHAT`, lượt vẫn `DANG_GIU` |
| 14 | Job khi chưa hết hạn / sau khi hết hạn | `hetGiu: 0` / `hetGiu: 1` + lượt kế được giữ; chạy lại vẫn `0` |
| 15 | Thu phạt hai lần | Lần hai 409 `PHAT_DA_THU` |
| 16 | `BAN_DOC` gọi các endpoint quản trị | 403 hết; `BAN_DOC` gia hạn phiếu của người khác → 403 |
| 17 | Thiếu token / token sai / body có trường lạ | 401 / 401 / 400 |

Ghi kết quả thật (số ca đạt, ngày chạy, môi trường) vào `docs/testing/evidence/p2/` và mục 4 của `docs/integration/README.md`.

## 9. Việc I — Ghép hệ thống (D6)

1. **Kiểm trước khi ghép:** `git fetch --all`; với mỗi nhánh, `git log --oneline main..origin/<nhánh>` xem có commit thật của đúng người, đọc `docs/handoff/tuan13-p1.md` … `p4.md`.
2. **Thứ tự ghép** (trên `member2/integration`, không trên `main`): Người 1 → Người 3 → Người 4 → phần của bạn. Sau mỗi lần ghép chạy `python contracts/verify_contracts.py` và `npm test`.
3. **Xử lý conflict theo luật:** `app.js` giữ đủ mọi dòng mount; `package.json` giữ cả script `db:seed:*` và dependency; `pubspec.yaml`/`build.gradle` lấy union; file của ai thì người đó quyết, bạn chỉ sửa khi chính bạn là người làm hỏng tích hợp và phải ghi rõ trong commit.
4. **Chạy kịch bản demo mục 4 của tài liệu tổng hợp trên bản Render** (không phải localhost): API đã deploy, Android APK live, Flutter build live. Ghi từng bước đạt/không đạt vào `docs/integration/README.md`.
5. **Dọn dữ liệu thử:** phiếu demo tạo ra khi chạy kịch bản phải ghi lại ID; hoàn trả hoặc để nguyên và ghi chú, giống cách tuần 11 đã làm.
6. **Chốt:** cập nhật `README.md` (mốc tuần 13, số API, số màn hình), `docs/api.md`, `docs/submission/artifacts.md` (APK, video), rồi merge `main` và gắn tag `week13-demo` kèm ghi chú phát hành ngắn.
7. **Sửa liên kết hỏng nhỏ:** `backend/README.md` trỏ tới `../handoff/member1.md` và `contracts/demo-ids.json` — tạo `docs/handoff/` cho các bàn giao tuần 13 và sửa đường dẫn nếu file không tồn tại.

## 10. Commit gợi ý

```text
docs(contract): phat hanh hop dong v1.1.0 cho tra, gia han, dat truoc, phat, bao cao
feat(loans): nhan tra sach, tinh phat bac thang va giu ban cho nguoi dat truoc
feat(loans): gia han phieu muon, tu choi khi co nguoi dat truoc
feat(reservations): dat truoc theo nhan de, hang doi FIFO, giu 48 gio, phat sach
feat(fines): danh sach khoan phat va xac nhan thu
feat(jobs): job het giu 48 gio voi secret rieng va don het han truoc khi doc
test(circulation): 17 ca tra, gia han, dat truoc, phat, job
seed(circulation): 400 phieu muon va 40 luot dat truoc
docs(integration): ket qua ghep ba nhanh va kich ban demo tuan 13
```

## 11. Điều kiện nghiệm thu

- [ ] `contracts/` v1.1.0 + tag; `verify_contracts.py` ra OK; ba người kia xác nhận đã đọc.
- [ ] 12 endpoint + job chạy trên Render; sai quyền trả đúng 401/403 như bảng kiểm tự kiểm của PDF.
- [ ] 17 ca kiểm thử đạt, gồm 4 ca chạy đồng thời; kết quả thật ghi trong `docs/testing/evidence/p2/`.
- [ ] Công thức phạt chỉ tồn tại ở một chỗ (`fines/tinh-phat.js`) và Người 1 dùng lại được.
- [ ] Kịch bản demo 8 bước chạy được trên bản deploy; tag `week13-demo` đã gắn.
- [ ] `README.md`, `docs/api.md`, `docs/business-rules.md`, `docs/decisions.md`, `docs/integration/README.md` khớp với code.
- [ ] `docs/OWNERSHIP.md` và `docs/planning/assignment.md` đã điền tên thật + tỷ lệ (tổng 100%).
- [ ] Ít nhất 4 commit bằng tài khoản `VOVANQUOCBAO`, thông điệp mô tả việc đã làm.

## 12. Rủi ro

| Rủi ro | Phương án |
|---|---|
| Ôm quá nhiều, trả sách xong muộn | Đúng thứ tự B → C → D → E → F; D3 mà B chưa xong thì bỏ phần mở rộng, giữ đúng 17 ca |
| Deadlock giữa trả sách, đặt trước, cho mượn | Tuân thủ thứ tự khóa `sach → ban_doc → dat_truoc → phieu_muon → ban_sach`; có ca chạy đồng thời để phát hiện |
| Ghép nhánh làm hỏng luồng đã đạt | Ghép trên nhánh riêng, chạy `verify_contracts.py` + `npm test` + kịch bản demo sau mỗi lần ghép; chỉ merge `main` khi tất cả xanh |
| Hai app tự đặt tên trường khác hợp đồng | Không sửa hộ DTO; gửi đúng tên trường trong hợp đồng, nếu app sai thì người làm app sửa (bạn chỉ sửa khi tích hợp và phải ghi rõ) |
| Dồn commit vào ngày cuối bị hạ hệ số | Commit theo từng việc như mục 10, không gộp một commit khổng lồ |
