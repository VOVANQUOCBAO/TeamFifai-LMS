# KỊCH BẢN DEMO — BẢO VỆ ĐỒ ÁN INT4211 (12 phút)

**Nhóm:** TeamFifai **Đề số:** 21 **Tên hệ thống:** Hệ thống quản lý thư viện trường học

> Viết kịch bản này ra giấy và **tập ít nhất hai lần** trước buổi bảo vệ.
> Nhóm nào demo vấp gần như luôn là nhóm chưa từng chạy thử trọn vẹn một lượt.
>
> Cột "Người nói" là **đề xuất theo phần mỗi người đã code**, để ai bị hỏi code cũng đang nói đúng phần của mình. Nhóm sửa nếu cần.
> Bản demo ngắn 8 phút cho buổi Lab A15: [demo/kich-ban-tuan-15.md](demo/kich-ban-tuan-15.md).

## Chuẩn bị trước khi vào phòng

| # | Việc | Ai lo | Xong? |
|---|---|---|---|
| 1 | Backend đã **thức**: mở https://teamfifai-lms-api.onrender.com/health 5 phút trước giờ, thấy `"database":"ok"` | P2 | |
| 2 | Supabase chưa bị tạm dừng: vào dashboard project, nếu thấy Paused thì bấm **Resume project**, chờ vài phút rồi mở lại `/health` | P1 | |
| 3 | Dữ liệu mẫu đã nạp: 300 nhan đề, 700 bản, 200 bạn đọc, khoảng 400 phiếu, 40 lượt đặt trước, đều có tiếng Việt có dấu | P1 | ✔ (nạp 15/12/2026) |
| 4 | Hai máy sẵn sàng: máy 1 chạy app Admin (Android), máy 2 chạy app Client (Flutter) | P3, P4 | |
| 5 | Cả hai app cài bản **release** (`TeamFifai-Admin.apk`, `TeamFifai-Client.apk`), không chạy từ Android Studio | P3, P4 | |
| 6 | Đăng nhập sẵn: máy 1 `admin@thuviendemo.test`, máy 2 `bandoc@thuviendemo.test` (mật khẩu trong README) | P3, P4 | |
| 7 | Mạng dự phòng: phát 4G từ điện thoại, đã thử hai app chạy qua 4G | P2 | |
| 8 | Slide mở sẵn; tab GitHub repo; tab Supabase bảng `nguoi_dung`; Cursor mở sẵn các tệp ở mục "Câu hỏi hội đồng" | P2 | |
| 9 | Tắt thông báo trên máy chiếu và hai điện thoại (Do Not Disturb) | Cả nhóm | |
| 10 | Ảnh chụp dự phòng cho từng bước demo (hoặc video demo) mở sẵn trong một thư mục | P2 | |

**Dữ liệu dùng khi demo — chỉ dùng được một lần trên dữ liệu thật:** sách mới `Demo Flutter`, bản `BS0701`, kệ `D1-01`; bạn đọc `BD0001`; nhan đề đã mượn hết `Tra cứu di sản — Nhập môn` với phiếu quá hạn bản `BS0316`. Lỡ tập trên dữ liệu thật thì đổi sang `BS0702` và một phiếu khác trong bộ lọc **Quá hạn**.

## Dàn bài 12 phút

| Phút | Nội dung | Người nói (đề xuất) | Màn hình chiếu |
|---|---|---|---|
| 0–1 | **Bài toán:** "Hệ thống giúp thư viện trường quản lý sách theo từng bản, mượn – trả – đặt trước – phạt, và giúp sinh viên tra cứu, đặt trước, theo dõi hạn trả trên điện thoại." | P2 | Slide 1–2 |
| 1–2 | **Kiến trúc:** App Admin (Android Java) và App Client (Flutter) cùng gọi một REST API Node.js + Express trên Render; một CSDL PostgreSQL trên Supabase, 10 bảng có khóa ngoại; JWT + bcrypt; quyền kiểm tra ở backend. | P1 | Slide kiến trúc |
| 2–6 | **Demo app Admin:** đăng nhập ADMIN, trang chủ theo vai trò → Quản lý sách → **Thêm sách** (bấm Lưu khi trống để thấy báo lỗi, xoay màn hình không mất dữ liệu) → **Thêm bản** `BS0701` kệ `D1-01` → **Sách · Cho mượn** cho `BD0001` | P3 | Máy 1 |
| 6–9 | **Demo app Client:** tìm `Demo Flutter` → thấy đúng cuốn vừa tạo, vị trí kệ → tab **Đang mượn** thấy phiếu và hạn trả → tìm `di sản`, mở **Tra cứu di sản — Nhập môn** → **Đặt trước**, thấy thứ tự trong hàng đợi | P4 | Máy 2 |
| 9–10 | **Điểm nhấn của đề:** máy 1 → Phiếu mượn → tìm `BS0316` → **Nhận trả** → phạt bậc thang hiện từng bậc, bản vừa trả được **giữ 48 giờ** cho người đầu hàng → máy 2 tab Đặt trước thấy "Sách đã sẵn sàng" | P2 | Hai máy |
| 10–11 | **Phân công và số commit** từng người | P2 | `git shortlog -sn --no-merges main`, [PhanCong.md](PhanCong.md) |
| 11–12 | **Hạn chế và hướng phát triển** (nói thật): chưa có ảnh bìa trên bản deploy; cho mượn chọn từ danh sách, chưa quét mã bằng camera; chưa có màn quản lý nhân viên và đăng ký trên app Client; Render gói Free ngủ sau 15 phút. Hướng phát triển: quét mã vạch, thông báo đẩy khi sách đặt trước sẵn sàng, gợi ý sách cùng phân loại | P1 | Slide cuối |

## Quy tắc demo

1. **Đi một mạch từ Admin sang Client.** Tạo dữ liệu ở app Admin rồi mở app Client
   cho thấy nó hiện ra — đó là bằng chứng duy nhất rằng hai app thật sự dùng chung
   một backend. Chiếu hai app rời nhau không chứng minh được gì.
2. **Không demo tính năng chưa chắc chắn.** Thà trình bày 5 tính năng chạy mượt
   còn hơn 10 tính năng trong đó có 2 cái crash.
3. **Có sẵn ảnh chụp màn hình dự phòng** cho mọi bước. Mạng hỏng thì chuyển sang
   ảnh và nói tiếp, không đứng im sửa mã.
4. **Đừng đọc mã trên máy chiếu.** Chỉ mở mã khi hội đồng hỏi, và biết trước
   tệp nào nằm ở đâu (bảng dưới).
5. **Mỗi thành viên nói ít nhất một lượt** — hội đồng chấm điểm cá nhân.

## Câu hỏi hội đồng hay hỏi — chuẩn bị trước câu trả lời

| Câu hỏi | Trả lời ngắn | Mở ra cho xem |
|---|---|---|
| Mật khẩu lưu thế nào? | Băm bằng bcrypt ở backend, CSDL chỉ chứa chuỗi băm, API không bao giờ trả mật khẩu về | Supabase → bảng `nguoi_dung`, cột `mat_khau_hash` bắt đầu bằng `$2b$`; mã: `backend/src/modules/auth/routes.js` dòng 26 (`bcrypt.compare`), `backend/src/modules/readers/manage.js` dòng 41 (`bcrypt.hash`) |
| Gõ dấu nháy đơn vào ô tìm kiếm thì sao? | Truy vấn dùng tham số `$1`, không nối chuỗi | Gõ `O'Brien` vào ô tìm sách ngay tại chỗ, app trả "không tìm thấy" chứ không lỗi; mã: `backend/src/modules/catalog/routes.js` dòng 26 |
| Ai được gọi API xóa? | Chỉ ADMIN; kiểm tra ở middleware backend, không chỉ ẩn nút | `backend/src/middleware/auth.js` dòng 35 (`choPhep`), `backend/src/modules/catalog/manage.js` dòng 74 (`DELETE /sach/:id` chỉ ADMIN); gọi bằng token BAN_DOC trả 403 |
| Hai thủ thư cho mượn cùng một bản cùng lúc? | Transaction khóa dòng `SELECT … FOR UPDATE`, thêm unique index một phiếu mở cho mỗi bản; có test hai request đồng thời chỉ tạo được 1 phiếu | `backend/src/modules/loans/index.js` dòng 50, `backend/schema.sql` dòng 67, `backend/tests/integration/loans.test.js` dòng 181 |
| Giữ 48 giờ hoạt động thế nào? | Khi trả bản tốt, máy chủ lấy người đầu hàng đợi của nhan đề, giữ bản đó tới `now + 48h`; job chuyển lượt quá hạn sang `HET_HAN` rồi nhường người kế tiếp | `backend/src/modules/reservations/service.js` dòng 38 (`giuBanChoNguoiDauHang`) |
| Phạt bậc thang tính ra sao? | Ngày 1–3: 2.000đ, ngày 4–10: 3.000đ, từ ngày 11: 5.000đ mỗi ngày; đếm theo ngày lịch Việt Nam | `backend/src/modules/fines/tinh-phat.js` dòng 15 |
| Dữ liệu tiếng Việt có dấu hiển thị thế nào? | Toàn bộ dữ liệu mẫu có dấu | Mở danh sách sách trên app Client |
| Người nào làm phần nào? | Theo bảng phân công | `git shortlog -sn --no-merges main` hoặc GitHub Insights → Contributors |
| Ba người làm chung một tệp thì giải quyết xung đột ra sao? | **Chuyện thật tuần 13:** nhánh Android của P3 tách từ bản cũ trước tích hợp tuần 11 (chậm hơn `main` 52 commit, gọi API localhost). Ghép thẳng sẽ làm vỡ bản build nối server. Nhóm ghép bằng chiến lược `ours` để giữ commit của P3 trong lịch sử, P2 làm lại các màn còn thiếu trên kiến trúc chung và báo P3. Bài học: kéo `main` về nhánh của mình thường xuyên | `git show 3dd5ac2` |
| App mất mạng thì sao? | Hiện thông báo lỗi rõ ràng và nút Thử lại, không văng | Bật chế độ máy bay rồi kéo làm mới danh sách; mã: Android `AppError.java` dòng 37, Flutter `lib/shared/widgets/library_ui.dart` dòng 66 (`FailureView`) |

## Tập thử

| Lượt | Ngày | Thời gian | Vấp ở bước nào |
|---|---|---|---|
| 1 | ……/……/2026 | …… phút | |
| 2 | ……/……/2026 | …… phút | |

## Chấm thử trong nhóm trước buổi bảo vệ

Cho một thành viên **không viết phần đó** đóng vai hội đồng và chấm theo thang
điểm trong đề bài. Phần nào dưới 70% thì sửa trước, đừng để hội đồng phát hiện.
