# Người 4 — Flutter Client · Tuần 13

**Gói việc:** hoàn thiện app bạn đọc cho luồng thật — tra cứu và chi tiết sách (ảnh bìa, vị trí kệ, bản rảnh), đặt trước theo nhan đề, vị trí hàng đợi và giữ 48 giờ, gia hạn, phạt và lịch sử, nhắc hạn trên máy.

Hiện app có 3 màn gọi API thật (Đăng nhập, Tra cứu sách, Đang mượn), `flutter analyze` sạch, 20 test đạt. Tuần này thêm 4 màn + thông báo nhắc hạn để đủ 10 yêu cầu mục C.2 của PDF và chạy được phần Flutter trong kịch bản demo chung.

## 0. Phạm vi file

| Được sửa | Không được sửa |
|---|---|
| Toàn bộ `client-flutter/` | `backend/`, `admin-android/`, `contracts/` |
| `lib/core/network/api_service.dart` (thêm PATCH/DELETE), `lib/data/repositories/` | `docs/api.md`, `docs/business-rules.md` |
| `pubspec.yaml` (thêm `flutter_local_notifications`, `timezone`), `assets/fixtures/` | `app.js`, `schema.sql`, `seed.sql` |

**Lỗi cần sửa trước tiên:** `ApiService.request` hiện chỉ hỗ trợ `GET` và `POST` (chọn theo `body == null`). Các API tuần 13 dùng `PATCH` (trả, gia hạn, thu phạt) và `DELETE` (huỷ đặt trước). Sửa thành tham số `method` (`GET`, `POST`, `PATCH`, `DELETE`) và cập nhật mọi chỗ gọi; giữ nguyên xử lý lỗi, timeout 90 giây, `utf8.decode(bodyBytes)`.

## 1. Việc A — Model và repository (D1)

Thêm vào `lib/data/models/library_models.dart`, đúng tên trường JSON camelCase:

```text
BookDetail  id, nhanDe, tacGia, nxb, namXb, isbn, anhBia, soBanRanh, banSach: [Copy]
Copy        id, sachId, maCaBiet, viTriKe, tinhTrang, trangThai
Reservation id, sachId, nhanDe, tacGia, thuTu, trangThai, datLuc, giuDenLuc, banSachId, maCaBiet, coTheHuy
Fine        id, phieuMuonId, nhanDe, soNgayQuaHan, soTien, daThu, thuLuc, hanTra, traLuc
Loan        (bổ sung) traLuc, soLanGiaHan, soNgayQuaHan, tienPhat
```

Thêm hàm vào `LibraryRepository` **và cả hai cài đặt** (`MockLibraryRepository` đọc `assets/fixtures/*.json`, `LiveLibraryRepository` gọi API):

| Hàm | API |
|---|---|
| `bookDetail(token, sachId)` | `GET /sach/{id}` |
| `reserve(token, sachId)` | `POST /dat-truoc` |
| `myReservations(token)` | `GET /dat-truoc/cua-toi` |
| `cancelReservation(token, id)` | `DELETE /dat-truoc/{id}` |
| `renewLoan(token, phieuMuonId)` | `PATCH /phieu-muon/{id}/gia-han` |
| `myHistory(token, page)` | `GET /ban-doc/toi/lich-su` |
| `myFines(token, page)` | `GET /ban-doc/toi/phat` |

Giữ nguyên `Null`-an toàn: trường vắng mặt (ví dụ `anhBia`) đọc thành `null`, không ném lỗi.

## 2. Việc B — Màn 4: Chi tiết sách (`features/catalog/screens/book_detail_screen.dart`)

Yêu cầu C.2 mục 1 (Navigator có trả kết quả), mục 8 (ảnh từ URL có `loadingBuilder` và `errorBuilder`), và phần "xem vị trí kệ" của đề.

- Mở từ danh sách sách bằng `Navigator.push<String?>`; trả về `'reserved'` khi đã đặt trước để danh sách hiện SnackBar/tải lại.
- Đầu màn: `Image.network(detail.anhBia ?? '', loadingBuilder: …, errorBuilder: …)` — khi `anhBia == null` hoặc tải lỗi thì hiện icon + chữ "Chưa có ảnh bìa", **không** để khung trống.
- Thông tin: nhan đề, tác giả, NXB/năm, ISBN, phân loại, **số bản rảnh** (nổi bật).
- Danh sách bản (`ListView` lồng trong `Column` + `shrinkWrap`): mã cá biệt, **vị trí kệ**, tình trạng, trạng thái dịch tiếng Việt (`RANH` → "Còn trên kệ", `DANG_MUON` → "Đang mượn", `GIU_CHO` → "Đang giữ cho người đặt trước", `HONG` → "Hỏng").
- Nút **Đặt trước**: chỉ bật khi `soBanRanh == 0`; nếu còn bản thì hiện chú thích "Còn bản rảnh, bạn có thể tới thư viện mượn". Bấm → dialog xác nhận → `reserve` → thành công: SnackBar "Đã đặt trước, bạn đứng thứ N" và trả kết quả về màn trước; 409 (`SACH_CON_BAN_RANH`, `DA_CO_DAT_TRUOC`, `THE_HET_HAN`, `BAN_DOC_BI_KHOA`) → hiện đúng câu `message` từ backend.
- Đủ ba trạng thái: `FutureBuilder` với future gán một lần trong `initState` (không gọi trong `build`), có nút *Thử lại*.

## 3. Việc C — Màn 5: Đặt trước của tôi

Yêu cầu "xem mình đứng thứ mấy trong hàng đợi" và "hủy/hoàn tác" (C.2 mục 6: SnackBar có Hoàn tác).

- `ListView.builder` từ `myReservations`, mỗi dòng: nhan đề, **vị trí hàng đợi `#N`**, trạng thái:
  - `DANG_CHO` → "Đang chờ, bạn thứ N";
  - `DANG_GIU` → "Sách đã sẵn sàng — giữ cho bạn đến `dd/MM HH:mm`" kèm **đồng hồ đếm ngược** cập nhật mỗi phút (tính từ `giuDenLuc`, dừng khi quá hạn);
  - lịch sử ngắn: `DA_NHAN`, `DA_HUY`, `HET_HAN`.
- Nút **Huỷ** (chỉ khi `coTheHuy`) → dialog xác nhận → `cancelReservation` → SnackBar **"Đã huỷ lượt đặt trước" + hành động HOÀN TÁC (10 giây)**: bấm Hoàn tác gọi lại `reserve` cho cùng `sachId`; nếu lúc đó sách đã có bản rảnh thì hiện đúng lỗi `SACH_CON_BAN_RANH`, không giả vờ thành công.
- Kéo để tải lại; đủ ba trạng thái; 401 → về Đăng nhập (đã có trong `SessionController`).

## 4. Việc D — Màn 6: Đang mượn + gia hạn (nâng cấp `loans_screen.dart`)

- Mỗi dòng phiếu: nhan đề, mã cá biệt, **hạn trả** (giờ Việt Nam), số ngày còn lại hoặc **"Quá hạn N ngày"** màu đỏ, tiền phạt nếu có.
- Nút **Gia hạn** (chỉ khi còn hạn và chưa gia hạn) → dialog xác nhận → `renewLoan` → cập nhật hạn trả mới + SnackBar "Đã gia hạn thêm 7 ngày"; 409 `GIA_HAN_KHONG_DUOC` → hiện đúng `message` (ví dụ "Sách đang có người đặt trước nên không thể gia hạn").
- Hiện "Đã gia hạn 1/1" khi đã dùng hết lượt.
- Giữ `RefreshIndicator` và ba trạng thái hiện có.

## 5. Việc E — Màn 7: Phạt và lịch sử

Hai tab trong một `Scaffold` (`TabBar`), mỗi tab là `ListView.builder` từ API riêng:

- **Nợ phạt** (`myFines`): tổng còn nợ ở đầu màn, danh sách khoản phạt (nhan đề, số ngày quá hạn, số tiền, đã thu/chưa thu, ngày thu).
- **Lịch sử mượn** (`myHistory`): phiếu đã trả, mượn lúc → trả lúc, quá hạn hay không.
- Đủ ba trạng thái cho từng tab, phân trang khi cuộn.
- Nếu backend chưa có API lúc bạn làm xong: dùng mock và ghi rõ trong bàn giao, chuyển live khi có.

## 6. Việc F — Khung ứng dụng: Scaffold + Drawer (C.2 mục 5)

Giữ `NavigationBar` 3 mục chính (Tra cứu · Đang mượn · Đặt trước) và thêm **Drawer** với: Phạt và lịch sử, Đổi mật khẩu (nếu có API, nếu không thì bỏ), Thông tin tài khoản (mã thẻ, lớp, hạn thẻ — dữ liệu có thể lấy từ phiên đăng nhập), Đăng xuất. Mục "Phiên bản demo" chỉ hiện ở `mock` như nhãn DEMO hiện tại.

## 7. Việc G — Nhắc hạn trên máy (đề: nhắc trước hạn 2 ngày và nhắc khi đã quá hạn)

- Thêm `flutter_local_notifications` + `timezone`; khởi tạo một lần trong `main()`; xin quyền `POST_NOTIFICATIONS` (Android 13+), khai báo trong `AndroidManifest.xml`.
- Sau mỗi lần tải danh sách đang mượn (và khi mở app), đặt lại lịch thông báo theo từng phiếu:
  - `hanTra − 2 ngày` (nếu còn ở tương lai): "Sắp đến hạn trả: <nhan đề> — hạn dd/MM";
  - `hanTra` (nếu còn ở tương lai): "Hôm nay là hạn trả: <nhan đề>";
  - với phiếu đã quá hạn: một thông báo ngay khi mở app (không lặp mỗi phút).
- Huỷ lịch cũ theo `id` ổn định (băm từ `phieuMuonId`) trước khi đặt lại để không nhân đôi.
- **Phương án dự phòng:** nếu plugin làm vỡ build trên Flutter hiện tại (3.47), bỏ plugin, hiện banner trong app ("Còn 2 ngày đến hạn trả" / "Đã quá hạn N ngày") và ghi rõ giới hạn trong `client-flutter/README.md` + báo cáo. Không được im lặng bỏ yêu cầu.

## 8. Việc H — Chất lượng và kiểm thử

- Kiểm tra `mounted` sau **mọi** `await` trước khi dùng `context` (C.2 mục 9) — đặc biệt ở dialog xác nhận và sau khi `Navigator.pop`.
- Form tìm kiếm/ghi chú (nếu có) dùng `Form` + `validator`, chặn gửi khi chưa hợp lệ.
- `flutter analyze` không còn lỗi (cảnh báo nhỏ chấp nhận được); `flutter test` giữ 20 ca cũ và thêm ca cho màn mới với mock repository (không gọi mạng trong test).
- Viết `client-flutter/README.md` (hiện chưa có): cách chạy mock/live, danh sách màn, bảng màn hình → API, các giới hạn đã biết.

## 9. Dữ liệu mẫu để làm trước khi có API (mock-first)

Ngay D1, tạo `assets/fixtures/` (đọc qua `rootBundle`) với JSON đúng hợp đồng:

```text
book-detail.json        # 1 nhan đề 0 bản rảnh + 1 nhan đề còn bản, có ảnh bìa URL và 3 bản
reservations.json       # 1 DANG_GIU (giuDenLuc = now + 47h), 1 DANG_CHO thuTu 2
history.json            # 3 phiếu đã trả
fines.json              # 2 khoản: 1 chưa thu 9.000đ, 1 đã thu
```

Bạn không chờ Người 2: dựng xong giao diện với mock, chuyển từng màn sang `live` khi API trả 200, ghi ngày chuyển trong bàn giao.

## 10. Bằng chứng và commit

`docs/testing/evidence/p4/`: ảnh 4 màn mới ở chế độ **live** (hoặc ghi rõ màn nào còn mock), ảnh SnackBar có nút Hoàn tác, ảnh thông báo nhắc hạn trên thanh thông báo, log `flutter analyze` (No issues found), `flutter test` (số ca đạt), lệnh build đã dùng.

```text
feat(client): them PATCH va DELETE vao ApiService, model chi tiet sach va dat truoc
feat(client): man chi tiet sach co anh bia, vi tri ke va nut dat truoc
feat(client): dat truoc cua toi voi vi tri hang doi, dem nguoc giu 48 gio va hoan tac
feat(client): gia han phieu muon va man phat, lich su muon
feat(client): nhac han tra truoc 2 ngay bang thong bao cuc bo
docs(client): README cach chay mock/live va bang man hinh - API
```

Lệnh:

```powershell
flutter analyze
flutter test
flutter build apk --debug --dart-define=APP_MODE=live --dart-define=API_BASE_URL=https://teamfifai-lms-api.onrender.com/api/v1/
```

## 11. Điều kiện nghiệm thu

- [ ] Đủ **7 màn** (Đăng nhập, Tra cứu, Chi tiết sách, Đang mượn, Đặt trước của tôi, Phạt, Lịch sử) + Drawer — vượt mức 6 màn của PDF.
- [ ] Ít nhất **2 danh sách `ListView.builder` tải từ API** (Đang mượn, Đặt trước, Phạt, Lịch sử).
- [ ] `Navigator` trả kết quả về màn trước (chi tiết sách → danh sách) và danh sách tự tải lại.
- [ ] Ảnh bìa hiển thị từ URL với `loadingBuilder` + `errorBuilder`; `anhBia == null` không gây lỗi.
- [ ] Huỷ đặt trước có dialog xác nhận + SnackBar **Hoàn tác** hoạt động thật (gọi lại API).
- [ ] Gia hạn hiển thị đúng lý do từ chối 409 từ backend, không tự đoán.
- [ ] Nhắc hạn: thông báo trước 2 ngày + khi quá hạn (hoặc banner dự phòng có ghi chú).
- [ ] `flutter analyze` → No issues found; `flutter test` xanh; đủ ba trạng thái ở mọi màn mới.
- [ ] Ít nhất 3 commit bằng tài khoản `HTrieuHao`.

## 12. Rủi ro

| Rủi ro | Phương án |
|---|---|
| Plugin nhắc hạn làm vỡ build | Làm sau cùng; vỡ thì dùng banner trong app + ghi rõ giới hạn (mục 7) |
| `ApiService` chỉ có GET/POST | Sửa ở D1, cập nhật mọi chỗ gọi, chạy lại 20 test cũ trước khi làm màn mới |
| API đặt trước/gia hạn chưa xong | Mock trước (mục 9), chuyển live từng màn; không sửa backend |
| Đếm ngược giữ 48 giờ tính sai vì lệch múi giờ | Backend trả UTC ISO; đổi sang giờ máy bằng `DateTime.parse(...).toLocal()`, không cộng tay 7 giờ |
| Test widget gọi mạng thật | Mọi test dùng `MockLibraryRepository`; không `http.Client` thật trong test |
