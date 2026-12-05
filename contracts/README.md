# Cách dùng bộ contracts v1.1.0

Giữ nguyên bộ này trên cả ba nhánh. Đọc OpenAPI để viết DTO/request/live implementation; database.md để tạo schema; policies.json để không tự đặt enum/chính sách khác.

## 1.1.0 (tuần 13) so với 1.0.0

Chỉ THÊM, không đổi nghĩa trường cũ; app viết theo 1.0.0 vẫn đọc được phản hồi 1.1.0 nếu bỏ qua trường lạ.

- `Loan` thêm `sachId`, `traLuc`, `soLanGiaHan`, `soNgayQuaHan`, `tienPhat`. Thủ thư nhận `StaffLoan` (thêm `maThe`, `hoTen`, `viTriKe`).
- 16 đường dẫn mới: danh sách/trả/gia hạn phiếu, lịch sử và phạt của tôi, đặt trước (đặt, của tôi, hàng đợi, hủy, phát sách), phạt (danh sách, thu), job 48 giờ, 4 báo cáo và upload ảnh bìa của người 1.
- 12 mã lỗi mới (xem `ErrorResponse` và `fixtures/error-*.json`). Bỏ 501 khỏi route đã tích hợp.
- `policies.json`: số lần gia hạn, số ngày cộng thêm, giờ giữ chỗ, biểu phạt bậc thang, quy tắc tính ngày quá hạn, thứ tự hàng đợi.

## Fixture

Fixture 1.0.0 là dữ liệu minh họa. Fixture 1.1.0 (phiếu, đặt trước, phạt, job, báo cáo, lỗi mới) là phản hồi THẬT chụp từ backend chạy trên DB đã `seed:all`, theo kịch bản demo trong demo-ids.json → week13; riêng `upload-cover-response.json` là minh họa vì chụp thật cần Supabase Storage. Mốc thời gian trong fixture là lúc chụp; seed sinh mốc theo ngày chạy.

UI mock sao chép các file cần dùng vào assets và có nhãn DEMO. Live dùng HTTP thật và không tự fallback sang fixture. Mock của hai app không phải một backend đồng bộ; chỉ nghiệm thu đồng bộ khi cả hai dùng live.

JWT trong fixture mang tiền tố MOCK_TOKEN, không được đưa vào API thật. Khi live, đăng nhập để lấy JWT thật. Tài khoản demo trong demo-ids.json chỉ dùng trong môi trường thử, mật khẩu không phải secret của cơ sở dữ liệu.

## Kiểm tra (chạy từ repo root)

```
python contracts/verify_contracts.py     # file không bị đổi so với manifest (chỉ thư viện chuẩn)
python contracts/validate_fixtures.py    # mọi fixture khớp schema OpenAPI (cần: pip install pyyaml)
```

Checksum chuẩn hóa CRLF thành LF để tương thích Git trên Windows. Đổi bất kỳ file nào trong thư mục này thì nâng `contractVersion`, tạo lại manifest và báo các phần dùng dữ liệu đó.
