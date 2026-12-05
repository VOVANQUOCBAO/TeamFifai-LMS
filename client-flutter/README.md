# TeamFifai Library — Flutter Client tuần 13

Ứng dụng bạn đọc: đăng nhập, tra cứu, chi tiết sách, đang mượn/gia hạn, đặt trước/hủy/hoàn tác, nợ phạt và lịch sử. Drawer có thông tin tài khoản và đăng xuất.

## Trạng thái bàn giao ngày 05/12/2026

- Flutter analyze sạch; 31/31 test đạt (20 test cũ + 11 test mới).
- APK debug mock và live đều build thành công. Luồng mock được chạy trên Android emulator API 37.2, x86_64.
- Backend Render bị timeout ở health và đăng nhập trong lần kiểm tra ngày 05/12. Chưa nghiệm thu end-to-end API tuần 13 trên server.
- `contracts/` hiện vẫn v1.0.0, chưa có tag v1.1.0. API mới triển khai theo tài liệu phân công tuần 13. Không sửa backend hoặc contracts.
- [Bằng chứng kiểm thử](../docs/testing/evidence/p4/tuan13/README.md), [bàn giao P4](../docs/handoff/tuan13-p4.md).

## Chạy và build

Môi trường đã dùng: Flutter 3.47.5, Dart 3.13.4, Android compileSdk 37, AGP 9.1.1. Giữ pubspec.lock; cần Android SDK 37 và JDK tương thích Gradle wrapper. Package: `com.teamfifai.teamfifai_client`.

Trong thư mục client-flutter:

```powershell
flutter pub get
flutter analyze
flutter test
flutter run --dart-define=APP_MODE=mock
flutter build apk --debug --dart-define=APP_MODE=mock
# Sao chép build/app/outputs/flutter-apk/app-debug.apk trước lần build tiếp theo.
flutter build apk --debug --dart-define=APP_MODE=live --dart-define=API_BASE_URL=https://teamfifai-lms-api.onrender.com/api/v1/
```

APK debug đầu ra: `build/app/outputs/flutter-apk/app-debug.apk`. Hai chế độ cùng applicationId nên cài đè nhau. Mock có nhãn DEMO, dữ liệu nghiệp vụ thay đổi trong bộ nhớ và được reset khi khởi động lại tiến trình. Ngày giữ/gia hạn mẫu dịch theo thời điểm chạy để luôn có trường hợp hợp lệ. Live không tự chuyển sang dữ liệu mẫu khi lỗi.

Tài khoản demo công khai từ assets/demo-ids.json: `bandoc@thuviendemo.test` / `DemoLib!4211`. Chỉ BAN_DOC được đăng nhập. Phiên lưu riêng theo chế độ và backend; 401 hoặc JWT hết hạn đưa về đăng nhập, đóng các route riêng tư và xóa lịch nhắc.

## API và kiến trúc

Widget → LibraryRepository → LiveLibraryRepository/MockLibraryRepository. ApiService nhận method tường minh GET/POST/PATCH/DELETE, bearer, timeout 90 giây, UTF-8 và response DELETE 204. JSON giữ tên camelCase, envelope data/meta/error; lỗi 409 hiển thị nguyên message của backend.

| Method | Endpoint tương đối /api/v1/ | Công dụng |
|---|---|---|
| POST | auth/dang-nhap | Đăng nhập |
| GET | sach | Tìm kiếm, phân trang |
| GET | sach/{id} | Thông tin và từng bản sách/vị trí kệ |
| POST | dat-truoc | Body sachId, tạo lượt đặt |
| GET | dat-truoc/cua-toi | Hàng đợi, thời gian giữ |
| DELETE | dat-truoc/{id} | Hủy lượt đặt |
| GET | ban-doc/toi/dang-muon | Phiếu đang mượn |
| PATCH | phieu-muon/{id}/gia-han | Body {}, gia hạn |
| GET | ban-doc/toi/lich-su | Lịch sử đã trả |
| GET | ban-doc/toi/phat | Phạt đã/chưa thu |

PagedList dùng ListView.builder, kéo tải lại, cuộn tải trang sau và nút Xem thêm, có loading/empty/error/retry. Chi tiết trả kết quả `reserved` qua Navigator để danh sách trước tự tải lại. Hủy có xác nhận; Hoàn tác 10 giây gọi POST mới, không khôi phục vị trí cũ. Tổng nợ cộng tất cả trang chưa thu; không tự tính biểu phí thay server. Hạn hiển thị theo Asia/Ho_Chi_Minh; quá hạn tính theo ngày lịch Việt Nam.

## Nhắc hạn Android

Dùng flutter_local_notifications 23.0.4 và timezone 0.11.2; bật desugaring và receiver khôi phục lịch sau boot. Xin quyền POST_NOTIFICATIONS; nếu không hỗ trợ/bị từ chối, app vẫn có banner hạn trả. Đồng bộ khi đăng nhập, trở lại foreground, tải lại phiếu và sau gia hạn. Lịch cũ được thay thế; ID ổn định theo người dùng/phiếu/loại nhắc. Nhắc trước 2 ngày, đúng hạn và đầu ngày quá hạn; quá hạn đã qua được hiển thị một lần trong phiên lưu, tránh lặp mỗi lần refresh. Logout xóa lịch và trạng thái đã nhắc.

Dùng inexactAllowWhileIdle: Android có thể trì hoãn theo tiết kiệm pin. Chưa thử chờ nhiều ngày hoặc trên điện thoại vật lý. Đã xác minh notification quá hạn thực sự xuất hiện, ba lịch tương lai được lưu và logout đưa số lịch về 0. Mốc tương lai được unit-test, không thay đổi đồng hồ hệ thống để giả lập bằng chứng.

## Kịch bản demo

1. Mock: đăng nhập, mở Dế Mèn → xem ảnh dự phòng/bản sách/kệ → Đặt trước → Xác nhận.
2. Tab Đặt trước: xem hàng đợi, sách đang giữ và đếm ngược. Hủy Dế Mèn → Hoàn tác trong 10 giây, thấy lượt mới.
3. Đang mượn: phiếu Dế Mèn quá hạn; phiếu Tôi thấy hoa vàng có Gia hạn. Xác nhận → hạn tăng 7 ngày, hiện Đã gia hạn 1/1.
4. Drawer → Phạt và lịch sử: tổng chưa thu 9.000 đ, khoản đã thu không cộng; chuyển tab lịch sử.
5. Đăng xuất: không còn lịch nhắc, không quay lại dữ liệu riêng tư bằng Back.
6. Để chạy live, dùng lệnh build ở trên và backend đã deploy các endpoint tuần 13. Probe chỉ đọc: `dart run tool/probe_live.dart` (không in token).

## Việc còn chờ tích hợp

- P2 cung cấp contracts v1.1.0 và backend hoạt động để kiểm tra schema thực, các lỗi 409, tính độc lập giữa hai bạn đọc và toàn bộ kịch bản chung.
- API đăng nhập hiện không trả mã thẻ/lớp/hạn thẻ: màn tài khoản báo chưa có dữ liệu. Không có endpoint đổi mật khẩu đã thống nhất nên chưa hiển thị chức năng này.
- Mock chỉ có một bạn đọc và không lưu mutation qua lần khởi động app; dùng live để nghiệm thu dữ liệu thật.
- APK debug chưa phải release ký phát hành.
