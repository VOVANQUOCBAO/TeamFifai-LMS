# Bằng chứng Flutter tuần 13 — 05/12/2026

Mã nguồn P4 trên member4/flutter. Các ảnh có hậu tố mock là ảnh chụp APK chạy trong Android emulator API 37.2 x86_64, 1080×1920; không phải bằng chứng backend live.

## Kiểm tra tự động và build

| Lệnh | Kết quả |
|---|---|
| python contracts/verify_contracts.py | Contract 1.0.0: OK |
| flutter analyze | No issues found |
| flutter test | 31 đạt, 0 lỗi |
| flutter build apk --debug --dart-define=APP_MODE=mock | Thành công |
| flutter build apk --debug --dart-define=APP_MODE=live --dart-define=API_BASE_URL=https://teamfifai-lms-api.onrender.com/api/v1/ | Thành công |

20 test cũ được giữ; assertion số card hết bản rảnh được giới hạn vào sách Dế Mèn vì catalog mới nhiều sách. 10 unit test mới kiểm tra API PATCH/DELETE/204, route/schema, trường nullable, mutation mock, lỗi nghiệp vụ, múi giờ và lịch thông báo. Một widget test đi qua đặt trước → hủy → hoàn tác → gia hạn → phạt/lịch sử → Back hệ thống.

## Ảnh và thao tác Android

| Ảnh | Nội dung đã quan sát |
|---|---|
| [01](01-login-mock.png) | Đăng nhập mock, nhãn DEMO |
| [02](02-catalog-mock.png) | Tra cứu catalog |
| [03](03-detail-mock.png) | Chi tiết, ảnh dự phòng, vị trí kệ và bản sách |
| [04](04-reservations-mock.png) | Đặt thành công, hàng đợi và đếm ngược giữ sách |
| [05](05-cancel-undo-mock.png) | Hủy thành công, nút Hoàn tác; thao tác lại tạo lượt mới thành công |
| [06](06-renewed-loan-mock.png) | Gia hạn từ 08/12 đến 15/12; Đã gia hạn 1/1, không còn nút gia hạn |
| [07](07-fines-mock.png) | Tổng nợ 9.000 đ, phân biệt đã thu/chưa thu |
| [08](08-history-mock.png) | Lịch sử trả và số ngày quá hạn |
| [09](09-overdue-notification-mock.png) | Thông báo quá hạn thật trong notification shade Android, dữ liệu mock |

[android-reminders.json](android-reminders.json): plugin lưu 3 lịch sau gia hạn, đúng timezone; kiểm tra trực tiếp kho scheduled_notifications của app debug. Sau logout số lịch là 0. Nút Back Android từ chi tiết về catalog đã xác minh trên APK cuối. Chưa kiểm thử điện thoại vật lý, Doze kéo dài hoặc chờ đến các ngày tương lai.

## Live chưa nghiệm thu

[live-probe.json](live-probe.json) ghi lần kiểm tra chỉ đọc; health và login timeout sau 90 giây mỗi request. Không thực hiện mutation trên server. Không kết luận các API mới đã deploy hay chưa từ timeout này. Cần P2 khôi phục/xác nhận backend và phát hành contracts v1.1.0 trước khi nghiệm thu liên thông.
