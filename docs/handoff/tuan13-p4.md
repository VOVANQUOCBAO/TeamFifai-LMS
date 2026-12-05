# Bàn giao P4 — Flutter tuần 13

Ngày 05/12/2026. Nhánh: `member4/flutter`.

- Commit mã nguồn + kiểm thử trước tài liệu này: `a3cf5434b6f8fcf133bbba8dc595891c7286ab7e`.
- Commit ứng dụng dùng build APK: `d0ae2b4c14ab4f66a4ea141e34026d1ed49fa38e` (commit tiếp chỉ thêm test/bằng chứng).
- Base main: `b844bb7`. Nhánh tuần 11 được fast-forward lên origin/main trước khi làm; không force-push hoặc mất lịch sử. Fetch cuối xác nhận main chưa đổi.
- Author cấu hình theo người dùng cung cấp: HTrieuHao <trieuhao2005@gmail.com>.

## Đã xong

1. ApiService method tường minh, PATCH/DELETE/204; model và live repository cho endpoint tuần 13; mock mutation đặt/hủy/hoàn tác/gia hạn.
2. Đủ 7 màn nghiệp vụ (Phạt/Lịch sử là 2 tab), NavigationBar và Drawer. Chi tiết có ảnh dự phòng, từng bản/kệ; Navigator trả kết quả và refresh màn trước.
3. Hủy có xác nhận; Hoàn tác 10 giây gửi yêu cầu tạo mới, hiển thị lỗi 409. Gia hạn một lần và cập nhật lịch nhắc. Quá hạn theo ngày Việt Nam; tổng nợ cộng mọi trang chưa thu.
4. Nhắc hạn Android trước 2 ngày, ngày hạn và quá hạn; tránh lặp khi refresh, xóa lịch khi logout, banner dự phòng.
5. Sửa Back hệ thống cho Navigator lồng nhau và SnackBar cũ che nút Hoàn tác.
6. 31/31 test đạt, analyze sạch, APK mock/live build thành công; 9 ảnh emulator.

## Chưa nghiệm thu / chờ P2

- Backend Render timeout ở health và đăng nhập trong probe ngày 05/12; chưa thực hiện mutation nghiệp vụ trên server. Cần nghiệm thu luồng live, các lỗi 409 và hai bạn đọc độc lập khi backend hoạt động.
- Contracts hiện vẫn v1.0.0, chưa có tag v1.1.0. API mới theo tài liệu kế hoạch; cần đối chiếu schema khi P2 phát hành.
- API hiện không cung cấp mã thẻ/lớp/hạn thẻ hoặc endpoint đổi mật khẩu. Màn tài khoản ghi rõ thiếu dữ liệu; không bịa thông tin.
- Chưa thử điện thoại vật lý, Doze kéo dài, chờ lịch nhiều ngày hoặc release ký phát hành. Mock chỉ có một bạn đọc; mutation reset khi tiến trình khởi động lại.

## Cách kiểm và kết quả

Windows; Flutter 3.47.5/Dart 3.13.4, compileSdk 37, AGP 9.1.1; emulator Android API 37.2 x86_64.

```powershell
python contracts/verify_contracts.py
cd client-flutter
flutter pub get
flutter analyze
flutter test
flutter build apk --debug --dart-define=APP_MODE=mock
flutter build apk --debug --dart-define=APP_MODE=live --dart-define=API_BASE_URL=https://teamfifai-lms-api.onrender.com/api/v1/
dart run tool/probe_live.dart
```

Kết quả: Contract 1.0.0 OK; analyze No issues found; 31 passed; hai build thành công. Probe live timeout, không tính pass. Đã thao tác đặt/hủy/hoàn tác/gia hạn trên emulator, nhìn thấy notification thật, kiểm tra 3 lịch sau gia hạn và 0 lịch sau logout. Back Android từ chi tiết về catalog đã đạt trên APK cuối.

APK mỗi build nằm `client-flutter/build/app/outputs/flutter-apk/app-debug.apk`, cần sao chép trước build mode khác. Trên máy bàn giao đã lưu hai file `TeamFifai-Week13-Mock.apk` và `TeamFifai-Week13-Live.apk` trong `C:/Users/Admin/Documents/Codex/2026-11-19/a/outputs/`. Không commit APK lớn; người ghép build lại theo lệnh trên. [Manifest SHA-256](../testing/evidence/p4/tuan13/apk-manifest.json).

[Ảnh và kết quả kiểm thử](../testing/evidence/p4/tuan13/README.md). [Hướng dẫn demo, API và kiến trúc](../../client-flutter/README.md).

## Giới hạn và lưu ý ghép

Notification dùng lịch inexact nên Android có thể trì hoãn; banner vẫn hiển thị hạn. Live không fallback mock. Hai APK cùng package và cài đè nhau; phiên tách theo chế độ. Dữ liệu mock không thay thế dữ liệu server. Build có cảnh báo SDK XML do bộ tool Android khác phiên bản nhưng Gradle kết thúc thành công.

Chỉ sửa client-flutter và tài liệu bằng chứng/bàn giao được giao. Không sửa backend, admin-android, contracts, schema hoặc seed. P2 nhận nhánh để tích hợp; chưa tự merge vào main.
