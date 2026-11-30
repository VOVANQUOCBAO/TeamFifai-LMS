# Người 3 — Android Admin · Tuần 13

**Gói việc:** hoàn thiện app Admin cho luồng lưu thông thật — danh sách phiếu, nhận trả (kèm phạt), hàng đợi đặt trước, thu phạt, báo cáo có biểu đồ — và phân quyền hai vai trò nhìn thấy chức năng khác nhau.

Hiện app đã có 3 màn gọi API thật (Đăng nhập, Danh sách sách, Cho mượn) và 5 màn prototype đọc dữ liệu demo trong `data/demo/DemoAdminData`. Tuần này **thay các màn prototype bằng dữ liệu thật** và bổ sung 2 màn còn thiếu của luồng chính. Mục tiêu: đủ 10 yêu cầu mục C.1 của PDF và chạy được 6 bước Android trong kịch bản demo chung.

## 0. Phạm vi file

| Được sửa | Không được sửa |
|---|---|
| Toàn bộ `admin-android/` | `backend/`, `client-flutter/`, `contracts/` |
| `data/dto/`, `data/api/LibraryApi`, `data/repository/` (thêm hàm vào interface + cả hai cài đặt) | `docs/api.md`, `docs/business-rules.md` |
| `assets/fixtures/` (bản sao JSON mẫu của bạn) | `app.js`, `schema.sql`, `seed.sql` |

`LibraryRepository` là hợp đồng nội bộ giữa Activity và hai cài đặt mock/live. Thêm hàm mới vào interface thì **phải cài đặt cả `MockLibraryRepository` và `LiveLibraryRepository`**, nếu không app mock sẽ hỏng và mất nhãn DEMO.

## 1. Việc A — DTO + repository cho nghiệp vụ mới (D1)

Thêm DTO đúng tên trường trong hợp đồng (JSON camelCase, `@SerializedName` chỉ khi cần):

```text
LoanDto         id, banDocId, banSachId, nhanDe, maCaBiet, maThe, hoTenBanDoc,
                muonLuc, hanTra, traLuc, soLanGiaHan, soNgayQuaHan, tienPhat, trangThai
ReturnResultDto { phieu: LoanDto, phat: FineDto?, giuCho: HoldDto? }
FineDto         id, phieuMuonId, nhanDe, maThe, hoTen, soNgayQuaHan, soTien, daThu, thuLuc, hanTra, traLuc
HoldDto         datTruocId, hoTen, giuDenLuc
ReservationDto  id, sachId, nhanDe, banDocId, hoTen, maThe, thuTu, trangThai, datLuc, giuDenLuc
```

Hàm mới trong `LibraryRepository` (mock trả từ `assets/fixtures/*.json`, live gọi Retrofit):

| Hàm | API |
|---|---|
| `listLoans(trangThai, tuKhoa, page, pageSize, cb)` | `GET /phieu-muon` |
| `returnLoan(phieuMuonId, cb)` | `PATCH /phieu-muon/{id}/tra` (body `{}`) |
| `listReservations(sachId, cb)` | `GET /dat-truoc?sachId=` |
| `pickupReservation(datTruocId, cb)` | `POST /dat-truoc/{id}/nhan` |
| `cancelReservation(datTruocId, cb)` | `DELETE /dat-truoc/{id}` |
| `listFines(daThu, page, cb)` | `GET /phat?daThu=` |
| `collectFine(phatId, cb)` | `PATCH /phat/{id}/thu` |
| `reportHot(tu, den, cb)` | `GET /bao-cao/sach-hot` |
| `reportOverdue(tu, den, cb)` | `GET /bao-cao/qua-han` |
| `reportNeverBorrowed(cb)` | `GET /bao-cao/chua-muon` |
| `reportFines(tu, den, cb)` | `GET /bao-cao/tien-phat` |

Ghi chú kỹ thuật:

- `PATCH` cần body `{}` — Retrofit: `@PATCH("phieu-muon/{id}/tra") Call<DataResponse<ReturnResultDto>> tra(@Path("id") String id, @Body Map<String,String> body)` với `Collections.emptyMap()`.
- Đọc `ghiChu`/`message` lỗi: dùng `AppError` sẵn có; hiển thị đúng câu từ `error.message` cho 409 (ví dụ lý do không được gia hạn), không tự chế câu.
- 501 không còn xảy ra; nếu gặp thì hiện "Chức năng chưa tích hợp", không báo thành công.

## 2. Việc B — Màn 4: Phiếu mượn (`ui/loans/LoansActivity`)

Thay màn prototype bằng danh sách thật. Đây là **RecyclerView thứ hai** của app (cái thứ nhất là Danh sách sách) — yêu cầu C.1 mục 3.

- `RecyclerView` + `LoanAdapter` + `ViewHolder` có `item_loan.xml`: nhan đề, mã cá biệt, bạn đọc (mã thẻ + tên), hạn trả, số ngày quá hạn (đỏ khi > 0), tiền phạt dự kiến nếu có.
- Bộ lọc trạng thái: `Tất cả` / `Đang mượn` / `Đã trả` (chip hoặc Spinner) + ô tìm theo tên sách/mã thẻ; giữ từ khoá khi xoay.
- Phân trang cuộn (như `BooksActivity`), kéo để tải lại, đủ ba trạng thái: đang tải / rỗng ("Chưa có phiếu nào") / lỗi kèm nút *Thử lại*.
- Bấm một dòng → hộp thoại chi tiết: mã cá biệt, mượn lúc, hạn trả, số lần gia hạn, trạng thái; nút *Nhận trả* (nếu đang mượn), *Gia hạn* (nếu đủ điều kiện), *Hàng đợi của sách này*.
- 401 → tự đăng xuất về Đăng nhập (đã có trong `SessionManager`), 403 → "Bạn không có quyền thực hiện".

## 3. Việc C — Màn 5: Nhận trả và phạt

Một Activity hoặc màn hình trong luồng chi tiết phiếu; nội dung:

1. **Dialog xác nhận** trước khi gửi: "Nhận trả bản BS0042 cho bạn đọc BD0007?" — đây là yêu cầu C.1 mục 6 (xác nhận trước thao tác huỷ/xoá; ở đây là thao tác không hoàn tác được).
2. Gọi `returnLoan`, khoá nút trong lúc gửi (chặn bấm lặp).
3. Thành công → hiển thị: số ngày quá hạn, **số tiền phạt kèm cách tính một dòng** ("4 ngày: 3 × 2.000 + 1 × 3.000 = 9.000đ"), và nếu có `giuCho` thì báo "Đã giữ bản cho bạn đọc … đến 03/12 14:00". Dùng `Toast`/`Snackbar` cho phản hồi ngắn và một vùng kết quả có thể đọc lại (không chỉ Toast biến mất).
4. Thất bại 409 → hiện đúng `message`; dữ liệu đã tải giữ nguyên.
5. Sau khi trả, danh sách phiếu và số bản rảnh của sách phải cập nhật khi quay lại (dùng `onResume` hoặc `ActivityResultLauncher`, không tự giảm số trên UI).

## 4. Việc D — Màn 6: Hàng đợi đặt trước và phát sách

Vào từ chi tiết sách (nút *Hàng đợi*) hoặc từ chi tiết phiếu.

- Danh sách `ReservationDto` theo `thuTu` tăng dần; hiện `#1 Bạn đọc Demo — BD0003 — DANG_GIU — giữ đến 03/12 14:00`.
- Nút **Phát sách** cho lượt `DANG_GIU` → dialog xác nhận → `pickupReservation` → thành công: hiện phiếu mượn mới tạo (hạn trả) và tải lại hàng đợi; 409 `CON_NO_PHAT`/`THE_HET_HAN`/`BAN_DOC_BI_KHOA` → hiện đúng lý do, danh sách không đổi.
- Nút **Huỷ lượt** → dialog xác nhận → `cancelReservation` → Snackbar "Đã huỷ lượt đặt trước" + tải lại; lượt kế tiếp phải hiện là `DANG_GIU` ngay (chứng minh backend nhường đúng người).
- Đủ ba trạng thái; dữ liệu đến từ API thật, không lấy từ `DemoAdminData`.

## 5. Việc E — Màn 7: Thu phạt (`ui/fines/FinesActivity`)

Thay prototype demo bằng dữ liệu thật:

- Danh sách `FineDto` (lọc `Chưa thu` / `Đã thu`), tổng tiền còn nợ ở đầu màn.
- Bấm *Xác nhận đã thu* → dialog xác nhận → `collectFine` → dòng đổi sang "Đã thu" + giờ thu; 409 `PHAT_DA_THU` → thông báo và tải lại.
- Hiện biểu phạt ba bậc ngay trên màn (gọi `GET /bieu-phat` là tuỳ chọn; nếu chưa có thì hiện bảng tĩnh đọc từ `strings.xml`, ghi rõ nguồn).
- Đủ ba trạng thái và xử lý 401/403.

## 6. Việc F — Màn 8: Báo cáo có biểu đồ (yêu cầu C.1 mục 7)

Thay `ReportsActivity` hiện tại (đang chỉ là TextView + số demo) bằng báo cáo thật:

- **Biểu đồ cột** sách mượn nhiều nhất: dùng `/bao-cao/sach-hot?gioiHan=7`.
  - **Khuyến nghị tự vẽ**: một `View` tuỳ biến (`ui/reports/BarChartView`) vẽ bằng `Canvas` — không thêm dependency, không cần mạng để tải thư viện, tránh vỡ build ở Gradle 9. Nếu chọn MPAndroidChart thì phải thêm `maven { url "https://jitpack.io" }` và chấp nhận rủi ro tải thư viện; yêu cầu của PDF cho phép tự vẽ.
- Ba chỉ số phía trên: tỷ lệ quá hạn (`tyLeQuaHan` → phần trăm), số phiếu quá hạn, tổng tiền phạt còn nợ (`/bao-cao/tien-phat`).
- Danh sách ngắn "sách chưa ai mượn" (`/bao-cao/chua-muon`, 5 dòng đầu).
- Chọn khoảng thời gian: `30 ngày` / `90 ngày` (truyền `tu`, `den`), giữ lựa chọn khi xoay.
- Đủ ba trạng thái; DB rỗng thì vẽ biểu đồ trống và ghi "Chưa có dữ liệu" (không văng).

## 7. Việc G — Phân quyền hai vai trò (yêu cầu C.1 mục 2)

- `ADMIN`: thấy toàn bộ, gồm *Thu phạt*, *Báo cáo*, *Bạn đọc*.
- `THU_THU`: thấy *Sách*, *Cho mượn*, *Phiếu mượn*, *Nhận trả*, *Hàng đợi*, *Báo cáo*; **không** thấy mục quản trị tài khoản nhân viên.
- Ẩn menu chỉ là trải nghiệm; backend mới là nơi chặn quyền (PDF mục C.3 quy tắc vàng). Ghi câu này vào `admin-android/README.md` cùng bảng "vai trò → màn hình".
- Đăng nhập `BAN_DOC` tiếp tục bị từ chối như hiện tại.

## 8. Việc H — Ba trạng thái, xoay màn hình, nhãn nhận diện

- Mọi màn mới: `progressBar` khi tải, danh sách rỗng có câu giải thích, lỗi có nút *Thử lại*; lỗi mạng (`onFailure`) khác lỗi nghiệp vụ (409) trong thông điệp.
- Giữ dữ liệu đã nhập/lọc khi xoay: dùng `ViewModel` + `SavedStateHandle` như `BooksViewModel`/`CreateLoanViewModel`. Bộ lọc trạng thái và từ khoá của màn Phiếu mượn là chỗ dễ mất nhất — phải thử xoay.
- Tên app và `TAG` giữ `TEAMFIFAI_ADMIN` (yêu cầu chống sao chép), thêm tiền tố mã nhóm nếu cần.

## 9. Dữ liệu mẫu để làm trước khi có API (mock-first)

Bạn **không chờ** Người 2. Ngay D1, copy JSON mẫu từ `contracts/fixtures/` (hoặc từ mục 5 tài liệu tổng hợp) thành file trong `assets/fixtures/`:

```text
assets/fixtures/loans.json            # 4 phiếu: 2 đang mượn (1 quá hạn 12 ngày → 37.000đ), 2 đã trả
assets/fixtures/reservations.json     # 3 lượt: #1 DANG_GIU, #2 DANG_CHO, #3 DANG_CHO
assets/fixtures/fines.json            # 2 khoản: 1 chưa thu, 1 đã thu
assets/fixtures/report-hot.json       # 7 nhan đề
assets/fixtures/report-overdue.json   # tyLeQuaHan 0.185
assets/fixtures/report-fines.json     # theoThang 3 tháng
```

Mock và live dùng chung Activity; chỉ khác `AppConfig.appMode`. Chuyển sang live khi API trả 200 thật, và ghi lại ngày chuyển.

## 10. Bằng chứng và commit

`docs/testing/evidence/p3/`: ảnh chụp 4 màn mới ở **chế độ live** (hoặc mock nếu API chưa xong, ghi rõ), ảnh xoay màn hình giữ bộ lọc, log `adb logcat -s TEAMFIFAI_ADMIN`, ảnh biểu đồ, kết quả `assembleDebug` cả mock và live.

```text
feat(android): danh sach phieu muon that voi RecyclerView va bo loc
feat(android): nhan tra sach, hien so ngay qua han va tien phat bac thang
feat(android): hang doi dat truoc, phat sach va huy luot co xac nhan
feat(android): bao cao co bieu do cot tu API bao cao that
feat(android): phan quyen ADMIN va THU_THU tren menu va dieu huong
```

Lệnh build (thư mục không dấu, nhớ truyền tham số — không sửa Java/XML để đổi môi trường):

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat assembleDebug -PappMode=live -PapiBaseUrl=https://teamfifai-lms-api.onrender.com/api/v1/
```

Build debug APK để mở được trên emulator; bản release và ký APK thuộc tuần 15.

## 11. Điều kiện nghiệm thu

- [ ] Đủ **8 màn** hình (Đăng nhập, Sách, Cho mượn, Phiếu mượn, Nhận trả, Hàng đợi, Thu phạt, Báo cáo) — vượt mức 6 màn của PDF.
- [ ] Ít nhất **2 màn dùng RecyclerView + Adapter + ViewHolder** (Sách, Phiếu mượn).
- [ ] Form Cho mượn vẫn kiểm tra hợp lệ đầy đủ; mọi thao tác huỷ/xoá/nhận trả có **dialog xác nhận**.
- [ ] **Biểu đồ** báo cáo vẽ từ dữ liệu thật của `/bao-cao/sach-hot`.
- [ ] Cả ba trạng thái tải/xong/lỗi ở mọi màn mới; tắt Wi-Fi → báo lỗi mạng, không văng.
- [ ] Xoay màn hình ở màn Phiếu mượn (đang lọc) và màn Cho mượn (đang chọn) → không mất dữ liệu.
- [ ] `ADMIN` và `THU_THU` thấy menu khác nhau; gọi API quản trị bằng token `BAN_DOC` vẫn bị 403 từ backend.
- [ ] Không còn màn nào đọc `DemoAdminData` trong luồng chính (chỉ giữ nếu có màn phụ, và ghi rõ là demo).
- [ ] Ít nhất 3 commit bằng tài khoản `voanhloc2005-cpu`.

## 12. Rủi ro

| Rủi ro | Phương án |
|---|---|
| Đường dẫn có dấu tiếng Việt làm AGP 9 từ chối build | Clone/copy sang thư mục không dấu (`C:\dev\teamfifai`) để build; đã ghi trong `docs/integration/README.md` |
| Jitpack lỗi mạng khi thêm MPAndroidChart | Dùng `BarChartView` tự vẽ bằng `Canvas` — không dependency |
| API mới chưa xong | Làm mock trước theo mục 9; chuyển live từng màn, không chờ |
| Màn Nhận trả cần hiển thị cách tính phạt nhưng backend chỉ trả tổng tiền | Hiển thị tổng + một dòng "3 × 2.000 + 1 × 3.000"; nếu cần chi tiết từng bậc thì đề nghị Người 2 thêm trường `chiTietPhat` — chỉ sau khi cả hai đồng ý, ghi vào hợp đồng |
| Quá nhiều màn trong 5 ngày | Thứ tự ưu tiên: Phiếu mượn → Nhận trả → Hàng đợi → Báo cáo → Thu phạt; Thu phạt có thể làm sau cùng nhưng phải xong trước D6 |
