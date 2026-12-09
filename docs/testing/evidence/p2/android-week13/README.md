# Ảnh chạy thử app Android Admin — tuần 13 (chế độ DEMO)

Chụp ngày 06/12/2026 trên emulator `TeamFifaiTest` (1080×2400), APK `assembleDebug` chế độ mock (dữ liệu từ
`assets/fixtures`, bản sao `contracts/fixtures` v1.1.0). Bản live trỏ `https://teamfifai-lms-api.onrender.com/api/v1/`
build cùng mã; chưa chụp live vì database Supabase của bản deploy đang tạm dừng (xem docs/integration/README.md).

| Ảnh | Nội dung |
|---|---|
| 01-dashboard-thuthu | Trang chủ THU_THU: 4 chức năng, không có Thu phạt / Bạn đọc / Nhân viên |
| 03-loans-overdue | Phiếu mượn lọc Quá hạn, phạt tạm tính theo bậc (26 ngày → 107.000 đ) |
| 04-loan-detail | Chi tiết phiếu: không cho gia hạn vì quá hạn; nút Nhận trả, Hàng đợi |
| 05-return, 06-return-confirm | Màn Nhận trả, tình trạng bản, hộp thoại xác nhận |
| 07-return-result | Kết quả: 13 ngày → 3 × 2.000 + 7 × 3.000 + 3 × 5.000 = 42.000 đ; giữ bản 48 giờ cho BD0001 |
| 08-queue, 09-issued | Hàng đợi của nhan đề: lượt ĐANG GIỮ → Phát sách → phiếu mượn mới, hạn 14 ngày |
| 10-reports | Báo cáo 30 ngày: 3 chỉ số, biểu đồ cột sách mượn nhiều và tiền phạt theo tháng |
| 11-dashboard-admin | Trang chủ ADMIN: thêm Thu phạt, Bạn đọc (mẫu), Danh mục (mẫu), Quản lý nhân viên |
| 12-fines, 13-fines-collected | Thu phạt: tổng còn nợ, biểu phạt ba bậc; xác nhận đã thu → khoản rời khỏi "Chưa thu" |
| 14-loans-rotated | Xoay ngang: bộ lọc "Đã trả" vẫn giữ (ảnh chụp trước khi bổ sung phiếu đã trả mẫu, nên danh sách rỗng) |
| 15-loans-returned | Bộ lọc Đã trả sau khi bổ sung phiếu đã trả dựng từ các khoản phạt mẫu |

Kiểm tra tự động: `gradlew testDebugUnitTest` → 13/13 ca đạt (Formatters 3, FinePolicy 3, MockCirculation 7).
