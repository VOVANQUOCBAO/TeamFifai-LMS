# Danh sách API

Base URL: `https://teamfifai-lms-api.onrender.com/api/v1`. Mọi đường dẫn bên dưới nằm sau `/api/v1`, trừ hai đường dẫn `/health`.

- Gửi `Authorization: Bearer <token>` cho mọi API trừ đăng nhập và health.
- Thành công: `{ "data": ... }`, danh sách có thêm `meta: { page, pageSize, total }`. Lỗi: `{ "error": { "code", "message" } }`.
- Danh sách dùng `page` (mặc định 1) và `pageSize` (mặc định 20, tối đa 100).
- Vai trò: **A** = ADMIN, **T** = THU_THU, **B** = BAN_DOC.

## Hệ thống và đăng nhập

| Phương thức | Đường dẫn | Quyền | Nội dung |
|---|---|---|---|
| GET | `/health` | Công khai | 200 khi server và PostgreSQL chạy, 500 khi DB lỗi |
| GET | `/health/live` | Công khai | 200 khi tiến trình còn sống, không gọi DB |
| POST | `/auth/dang-nhap` | Công khai | `{ email, matKhau }` → `{ token, nguoiDung }`, token hạn 24 giờ |
| POST | `/internal/jobs/thu-vien` | Secret riêng của job | Xử lý hết 48 giờ giữ chỗ và nhắc hạn |

## Danh mục

| Phương thức | Đường dẫn | Quyền | Nội dung |
|---|---|---|---|
| GET | `/phan-loai` | A, T, B | Danh sách phân loại kèm `soNhanDe` |
| POST | `/phan-loai` | A | `{ ma, ten }` → 201 |
| PATCH | `/phan-loai/{id}` | A | Sửa `ma`, `ten` |
| DELETE | `/phan-loai/{id}` | A | 409 nếu đang có sách |
| GET | `/sach?tuKhoa=&phanLoai=` | A, T, B | Tìm theo nhan đề/tác giả, lọc phân loại, kèm `soBanRanh` |
| GET | `/sach/{id}` | A, T, B | Chi tiết và mọi bản sách |
| POST | `/sach` | A, T | `{ nhanDe, tacGia, phanLoaiId, nxb?, namXb?, isbn? }` → 201 |
| PATCH | `/sach/{id}` | A, T | Sửa các trường trên |
| DELETE | `/sach/{id}` | A | 409 nếu đã có lịch sử mượn hoặc đặt trước |
| POST | `/sach/{id}/ban-sach` | A, T | `{ maCaBiet, viTriKe, tinhTrang? }` → 201; có người chờ thì giữ ngay 48 giờ |
| PATCH | `/ban-sach/{id}` | A, T | Sửa mã, kệ, tình trạng `TOT/HONG/MAT`; 409 nếu đổi tình trạng khi đang mượn/giữ |
| DELETE | `/ban-sach/{id}` | A | 409 nếu đã có lịch sử |
| POST | `/uploads/anh-bia?sachId=` | A, T | `multipart/form-data`, trường `tep`, tối đa 2 MB |

## Bạn đọc

| Phương thức | Đường dẫn | Quyền | Nội dung |
|---|---|---|---|
| GET | `/ban-doc?tuKhoa=` | A, T | Thẻ, số cuốn đang mượn, nợ phạt |
| POST | `/ban-doc` | A | `{ maThe, hoTen, lopKhoa, hanThe, gioiHanMuon?, email, matKhau }` → 201, tạo luôn tài khoản BAN_DOC |
| PATCH | `/ban-doc/{id}` | A | Sửa thông tin thẻ, `trangThai: BINH_THUONG/KHOA` |
| DELETE | `/ban-doc/{id}` | A | 409 nếu đã có lịch sử (khi đó khóa thẻ) |
| GET | `/ban-doc/toi/dang-muon` | B | Phiếu đang mượn của người đăng nhập |
| GET | `/ban-doc/toi/lich-su` | B | Lịch sử mượn |
| GET | `/ban-doc/toi/phat` | B | Các khoản phạt |

## Lưu thông

| Phương thức | Đường dẫn | Quyền | Nội dung |
|---|---|---|---|
| POST | `/phieu-muon` | A, T | `{ banDocId, banSachId }`; kiểm thẻ còn hạn, không khóa, không nợ, chưa quá giới hạn |
| GET | `/phieu-muon?trangThai=&tuKhoa=` | A, T | Lọc `DANG_MUON`, `QUA_HAN`, `DA_TRA` |
| PATCH | `/phieu-muon/{id}/tra` | A, T | `{ tinhTrang? }` → phiếu, phạt bậc thang, người được giữ 48 giờ |
| PATCH | `/phieu-muon/{id}/gia-han` | A, T, B | +7 ngày, tối đa một lần, từ chối nếu có người đặt trước |
| POST | `/dat-truoc` | B | `{ sachId }`, đặt theo nhan đề, trả `thuTu` trong hàng đợi |
| GET | `/dat-truoc/cua-toi` | B | Lượt đặt của người đăng nhập |
| GET | `/dat-truoc?sachId=&tuKhoa=` | A, T | Hàng đợi |
| DELETE | `/dat-truoc/{id}` | A, T, B | Hủy lượt |
| POST | `/dat-truoc/{id}/nhan` | A, T | Phát sách cho lượt đang giữ |
| GET | `/phat?daThu=&tuKhoa=` | A, T | Khoản phạt |
| PATCH | `/phat/{id}/thu` | A, T | Xác nhận đã thu |

## Báo cáo

| Phương thức | Đường dẫn | Quyền | Nội dung |
|---|---|---|---|
| GET | `/bao-cao/sach-hot?tu=&den=&gioiHan=` | A, T | Sách mượn nhiều nhất |
| GET | `/bao-cao/qua-han?tu=&den=` | A, T | Tỷ lệ và danh sách quá hạn |
| GET | `/bao-cao/chua-muon` | A, T | Sách chưa ai mượn |
| GET | `/bao-cao/tien-phat?tu=&den=` | A, T | Tổng phạt, đã thu, còn nợ, theo tháng |

## Mã lỗi

| HTTP | `code` |
|---|---|
| 400 | `DU_LIEU_KHONG_HOP_LE`, `TEP_KHONG_HOP_LE` |
| 401 | `TOKEN_KHONG_HOP_LE`, `SAI_THONG_TIN_DANG_NHAP` |
| 403 | `KHONG_CO_QUYEN`, `TAI_KHOAN_BI_KHOA` |
| 404 | `KHONG_TIM_THAY` |
| 409 (danh mục) | `MA_PHAN_LOAI_DA_TON_TAI`, `ISBN_DA_TON_TAI`, `MA_CA_BIET_DA_TON_TAI`, `MA_THE_DA_TON_TAI`, `EMAIL_DA_TON_TAI`, `DANG_DUOC_SU_DUNG`, `BAN_SACH_DANG_LUU_THONG` |
| 409 (lưu thông) | `THE_HET_HAN`, `BAN_DOC_BI_KHOA`, `CON_NO_PHAT`, `VUOT_GIOI_HAN_MUON`, `BAN_SACH_KHONG_SAN_SANG`, `PHIEU_DA_TRA`, `GIA_HAN_KHONG_DUOC`, `SACH_CON_BAN_RANH`, `DA_CO_DAT_TRUOC`, `DAT_TRUOC_CHUA_GIU`, `PHAT_DA_THU` |
| 413, 502 | `TEP_QUA_LON`, `LUU_TRU_KHONG_SAN_SANG` |
| 500 | `LOI_HE_THONG` |
