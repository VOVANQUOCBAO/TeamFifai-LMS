# API backend

[OpenAPI v1.0.0](../../contracts/openapi.yaml) định nghĩa đầy đủ schema, tham số và phản hồi. URL API của app kết thúc bằng `/api/v1/`. Gửi `Authorization: Bearer <token>` cho route có phân quyền.

| Phương thức | Đường dẫn | Quyền | Phản hồi nền tảng |
|---|---|---|---|
| GET | `/health` | Công khai | 200 khi HTTP và PostgreSQL hoạt động, 500 khi DB lỗi |
| POST | `/api/v1/auth/dang-nhap` | Công khai | 200 trả JWT 24 giờ và thông tin người dùng |
| GET | `/api/v1/sach` | ADMIN, THU_THU, BAN_DOC | 200 trả nhan đề và số bản vừa TOT vừa RANH |
| GET | `/api/v1/sach/{id}` | ADMIN, THU_THU, BAN_DOC | 200 trả nhan đề và các bản sách |
| GET | `/api/v1/ban-doc` | ADMIN, THU_THU | 200 trả thẻ, số phiếu đang mở và dư nợ |
| POST | `/api/v1/phieu-muon` | ADMIN, THU_THU | 501 chờ Người 2 |
| GET | `/api/v1/ban-doc/toi/dang-muon` | BAN_DOC | 501 chờ Người 2 |

Các danh sách dùng `page` và `pageSize`, mặc định 1 và 20, tối đa 100 mục mỗi trang. Sách hỗ trợ `tuKhoa` theo nhan đề/tác giả và `phanLoai` bằng UUID. Bạn đọc hỗ trợ `tuKhoa` theo mã thẻ, họ tên hoặc lớp/khoa. `total` tính trên các kết quả sau lọc.

Phản hồi lỗi dùng `error.code` và `error.message`. Dữ liệu sai trả 400. Token thiếu, sai hoặc hết hạn trả 401. Tài khoản khóa hoặc sai vai trò trả 403. UUID sách hợp lệ mà không có bản ghi trả 404. Hai route chờ tích hợp kiểm quyền trước khi trả 501 `CHUC_NANG_CHUA_TICH_HOP`.

```powershell
$base = 'http://localhost:3000'
$credentials = @{email = 'thuthu@thuviendemo.test'; matKhau = 'DemoLib!4211'} | ConvertTo-Json
$session = Invoke-RestMethod "$base/api/v1/auth/dang-nhap" -Method Post -ContentType 'application/json' -Body $credentials
$headers = @{Authorization = "Bearer $($session.data.token)"}
Invoke-RestMethod "$base/health"
Invoke-RestMethod "$base/api/v1/sach?page=1&pageSize=5" -Headers $headers
Invoke-RestMethod "$base/api/v1/sach/30000000-0000-4000-8000-000000000001" -Headers $headers
Invoke-RestMethod "$base/api/v1/ban-doc?tuKhoa=BD0001" -Headers $headers
```

## Báo cáo Tuần 13

Các route `GET` dưới đây bắt đầu bằng `/api/v1` và yêu cầu token `ADMIN` hoặc `THU_THU`. `tu` và `den` dùng ngày `YYYY-MM-DD` theo `Asia/Ho_Chi_Minh`, tính cả hai đầu. Ngày không hợp lệ hoặc `tu > den` trả `400 DU_LIEU_KHONG_HOP_LE`.

| Đường dẫn | Tham số và phản hồi |
|---|---|
| `/bao-cao/sach-hot` | `tu`, `den`, `gioiHan` từ 1 đến 50, mặc định 10. `den` mặc định hôm nay, `tu` mặc định 89 ngày trước `den`. `data` chứa `{ sachId, nhanDe, tacGia, soLuotMuon }`, đếm theo ngày mượn của các bản thuộc mỗi nhan đề. |
| `/bao-cao/qua-han` | `tu`, `den` lọc ngày mượn. `data` có `tongPhieu`, `soQuaHan`, `tyLeQuaHan`, `soDangMuon` và `dsQuaHan`. Mỗi dòng chi tiết gồm `phieuMuonId`, `nhanDe`, `maThe`, `hoTen`, `hanTra`, `soNgayQuaHan`, `tienPhatDuKien`. |
| `/bao-cao/chua-muon` | `page`, `pageSize`. Trả `{ data, meta }` với các nhan đề chưa từng có phiếu mượn, gồm `{ sachId, nhanDe, tacGia, soBan }`. `soBan` đếm mọi bản sách. |
| `/bao-cao/tien-phat` | `tu`, `den` lọc ngày phát sinh phạt, lấy ngày trả hoặc ngày hạn trả nếu phiếu chưa ghi ngày trả. `data` có `tongPhat`, `daThu`, `chuaThu`, `soPhat` và `theoThang` gồm `{ thang, soTien }`. Lấy tối đa 24 tháng gần nhất có dữ liệu trong khoảng lọc, sắp tăng dần. |

Số ngày quá hạn là phần dương của chênh lệch ngày trả (hoặc ngày hiện tại với phiếu mở) và ngày hạn trả ở múi giờ Việt Nam. Tỷ lệ bằng số phiếu quá hạn chia tổng số phiếu, làm tròn đến 4 chữ số thập phân. Danh sách chi tiết lấy tối đa 20 phiếu quá hạn lâu nhất, gồm cả phiếu đã trả muộn. Tiền phạt lũy tiến theo ngày, 2.000 VNĐ/ngày cho ba ngày đầu, 3.000 VNĐ/ngày từ ngày 4 đến 10, và 5.000 VNĐ/ngày từ ngày 11. Ví dụ 4 ngày là 9.000 VNĐ, 12 ngày là 37.000 VNĐ.

## Upload ảnh bìa

`POST /api/v1/uploads/anh-bia` nhận token `ADMIN` hoặc `THU_THU` và một trường tệp `tep` trong `multipart/form-data`. Truyền UUID `sachId` qua query hoặc trường form. API nhận JPEG, PNG và WebP tối đa 2 MiB. HTTP 200 trả `{ data: { sachId, anhBia } }` và lưu URL công khai để `GET /api/v1/sach/{id}` đọc được.

```powershell
curl.exe -H "Authorization: Bearer $($session.data.token)" -F "tep=@database/seeds/platform/bia-mac-dinh.png;type=image/png" "$base/api/v1/uploads/anh-bia?sachId=30000000-0000-4000-8000-000000000001"
```

Dữ liệu form hoặc định dạng ảnh sai trả `400 TEP_KHONG_HOP_LE`. UUID sai trả `400 DU_LIEU_KHONG_HOP_LE`. Tệp quá cỡ trả `413 TEP_QUA_LON`. Sách không tồn tại trả `404 KHONG_TIM_THAY`. Lỗi truy cập Storage trả `502 LUU_TRU_KHONG_SAN_SANG`.
