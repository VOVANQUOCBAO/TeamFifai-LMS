# Android Admin — TeamFifai Thư viện (tuần 13)

App cho ADMIN và THỦ THƯ. Java + XML, minSdk 24, Retrofit 2 + Gson. Gói `com.teamfifai.libraryadmin`, TAG log `TEAMFIFAI_ADMIN`. Hợp đồng: `contracts/` v1.1.0.

## Tám màn hình (tuần 11: 1–3, tuần 13: 4–8 + trang chủ)

| # | Màn hình | API | Ghi chú |
|---|---|---|---|
| 1 | Đăng nhập (`ui/auth/LoginActivity`) | `POST /auth/dang-nhap` | Kiểm tra form; chỉ ADMIN/THU_THU được vào; token lưu SharedPreferences, gắn `Bearer` tự động |
| — | Trang chủ (`ui/dashboard/DashboardActivity`) | `GET /bao-cao/qua-han`, `/bao-cao/tien-phat` | Ba chỉ số nhanh (chạm để mở danh sách), chức năng theo vai trò |
| 2 | Danh sách sách (`ui/catalog/books/BooksActivity`) | `GET /sach` | RecyclerView #1, tìm kiếm, phân trang khi cuộn, kéo để tải lại, số bản rảnh |
| 3 | Cho mượn (`ui/loans/CreateLoanActivity`) | `GET /sach/{id}`, `GET /ban-doc`, `POST /phieu-muon` | Chọn bản RANH + TOT và bạn đọc; hạn trả do backend tính; menu **Hàng đợi** của nhan đề |
| 4 | Phiếu mượn (`ui/loans/LoansActivity`) | `GET /phieu-muon?trangThai=&tuKhoa=`, `PATCH /phieu-muon/{id}/gia-han` | RecyclerView #2 (`LoanAdapter`, `item_loan.xml`); chip Tất cả/Đang mượn/Quá hạn/Đã trả; chi tiết có Nhận trả, Gia hạn (xác nhận trước), Hàng đợi |
| 5 | Nhận trả (`ui/loans/ReturnActivity`) | `PATCH /phieu-muon/{id}/tra` | Tình trạng Tốt/Hỏng/Mất; hộp thoại xác nhận; khóa nút khi gửi; kết quả đọc lại được: số ngày quá hạn, phạt kèm cách tính từng bậc (`chiTiet`), bản giữ 48 giờ cho người đặt |
| 6 | Hàng đợi đặt trước (`ui/reservations/ReservationsActivity`) | `GET /dat-truoc?sachId=`, `POST /dat-truoc/{id}/nhan`, `DELETE /dat-truoc/{id}` | Lượt DANG_GIU đứng đầu; **Phát sách** tạo phiếu mượn; **Hủy lượt** → backend giữ bản cho người kế |
| 7 | Thu phạt (`ui/fines/FinesActivity`) | `GET /phat?daThu=`, `PATCH /phat/{id}/thu`, `GET /bao-cao/tien-phat` | Chưa thu/Đã thu/Tất cả, tổng còn nợ, biểu phạt ba bậc (bảng tĩnh từ `policies.json` vì chưa có `GET /bieu-phat`) |
| 8 | Báo cáo (`ui/reports/ReportsActivity`) | 4 API `/bao-cao/*` | 30/90 ngày; tỷ lệ quá hạn, số phiếu quá hạn, phạt còn nợ; biểu đồ cột tự vẽ (`BarChartView`, Canvas, không thêm thư viện) cho sách mượn nhiều và tiền phạt theo tháng; 5 sách chưa ai mượn |

Mọi màn có trạng thái đang tải / rỗng / lỗi + Thử lại; lỗi mạng và lỗi nghiệp vụ 409 hiện thông điệp khác nhau. 401 (token sai/hết hạn) và tài khoản bị khóa tự đăng xuất. Thao tác ghi khóa lại đến khi xong (chặn bấm lặp) và tải lại danh sách từ backend, không tự sửa số trên UI. Bộ lọc và từ khóa nằm trong ViewModel nên xoay màn hình không mất.

## Vai trò → màn hình

| Màn hình | ADMIN | THU_THU |
|---|---|---|
| Sách · Cho mượn, Phiếu mượn · Nhận trả, Hàng đợi, Báo cáo | có | có |
| Thu phạt | có | không hiện trên menu |
| Bạn đọc (mẫu), Danh mục (mẫu) — dữ liệu cục bộ, không ghi máy chủ | có | không |
| Quản lý nhân viên (chỉ thông báo: chưa có API trong tuần 13) | có | không |

**Ẩn menu chỉ là trải nghiệm; backend mới là nơi chặn quyền.** Mọi API quản trị kiểm `choPhep('ADMIN','THU_THU')` ở server, token `BAN_DOC` gọi vào vẫn nhận 403 (đã có test backend).

## Kiến trúc

```text
config/AppConfig            appMode + apiBaseUrl từ BuildConfig
data/dto/*                  DTO đúng tên trường OpenAPI v1.1.0
data/api/LibraryApi         interface Retrofit
data/repository/LibraryRepository     interface mà Activity dùng
  ├─ live/LiveLibraryRepository       Retrofit + OkHttp, map lỗi {"error":{code,message}}
  └─ mock/MockLibraryRepository       đọc assets/fixtures (bản sao contracts/fixtures)
       └─ MockCirculation             trả/gia hạn/đặt trước/phạt trong bộ nhớ, cùng luật policies.json
session/SessionManager      token theo phạm vi mode+URL (token mock không dùng ở live)
util/FinePolicy             bản sao biểu phạt bậc thang để viết câu giải thích; live dùng số tiền backend trả
ui/common/                  StaffActivity, PagedListViewModel, ListScreen, RowAdapter, Ui (dùng chung)
ui/…                        Activity + ViewModel
```

## Build

Chạy trong `admin-android/` bằng JDK 17+ (JBR của Android Studio dùng được). Gradle 9.1, AGP 9.0, compileSdk 36.

```powershell
# Mock (mặc định, có nhãn DEMO)
.\gradlew.bat assembleDebug
# Live: chỉ cần tham số, không sửa Java/XML
.\gradlew.bat assembleDebug -PappMode=live -PapiBaseUrl=https://<backend>.onrender.com/api/v1/
```

`apiBaseUrl` phải kết thúc bằng `/api/v1/`. APK ở `app/build/outputs/apk/debug/app-debug.apk`.

**Lưu ý Windows:** Android Gradle Plugin không build được khi đường dẫn thư mục có dấu tiếng Việt (ví dụ `D:\lập trình di động\…`). Hãy clone repo vào đường dẫn không dấu, ví dụ `D:\code\TeamFifai-LMS`.

Tài khoản mock: `thuthu@thuviendemo.test` hoặc `admin@thuviendemo.test`, mật khẩu `DemoLib!4211` (chỉ dữ liệu demo).

## Kiểm tra

```powershell
.\gradlew.bat testDebugUnitTest   # 13 ca: Formatters, FinePolicy (tiền phạt và câu giải thích), MockCirculation (phạt theo ngày VN, giữ 48 giờ, nhường lượt, 409)
```

Ảnh chạy thử chế độ DEMO trên emulator (tuần 13): `docs/testing/evidence/p2/android-week13/`.
