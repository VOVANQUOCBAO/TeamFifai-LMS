# BIÊN BẢN SPRINT REVIEW — ĐỒ ÁN INT4211

**Nhóm:** TeamFifai **Mã đề:** 21 **Tên hệ thống:** Hệ thống quản lý thư viện trường học

**Sprint số:** 4 (tuần 14–15) **Từ ngày:** 07/12/2026 **Đến ngày:** 21/12/2026

**Thời gian họp:** 8h00 ngày 27/12/2026 (Chủ nhật) **Hình thức:** online

**Có mặt:** Võ Văn Quốc Bảo, Nguyễn Đức Quang, Võ Anh Lộc, Huỳnh Triệu Hào (4/4) **Vắng:** không

> Số liệu trong biên bản lấy từ nhánh `main` ngày 21/12/2026 (commit `f5ea07e`). Phần để trống điền tại buổi họp.

---

## 1. Cam kết đầu sprint và kết quả

Cam kết lấy từ mục "Còn mở" của [tích hợp tuần 13](integration/tuan-13.md) và từ việc đối chiếu đề bài đầu tuần 15.

| # | Việc đã cam kết | Người làm | Trạng thái | Bằng chứng (commit / PR / ảnh màn hình) |
|---|---|---|---|---|
| 1 | Chạy luồng demo chính trên giao diện hai app (không chỉ gọi API) | P2 | Dở | Chạy trọn 10 bước trên máy ảo ngày 21/12, có video `TeamFifai-Demo-Tuan15.mp4`. Video quay với server tạm cùng code, chưa quay trên Render. Chưa có thành viên khác chạy lại |
| 2 | Quản lý danh mục gọi API thật: sách, bản sách theo mã cá biệt, bạn đọc kèm tài khoản, phân loại (backend + Android) | P2 | Dở | `322ceba`, `ae04682`, `f2892f7`, đã merge vào `main` ở `f5ea07e`; 42/42 test backend đạt. Chưa có thành viên khác chạy thử trên máy mình |
| 3 | Flutter lọc sách theo phân loại, hiện tên phân loại | P2 | Dở | `03b7cf4`, đã merge `main`; `flutter analyze` sạch, 31/31 test. Chưa có thành viên khác chạy thử |
| 4 | Hai APK release đã ký | P2 | Dở | Cấu hình ký ở `ae04682`, `03b7cf4`; hai APK đã cài và chạy trên máy ảo. Chưa thử trên điện thoại thật |
| 5 | Ảnh bìa sách trên bản deploy | P1 | Chưa | Thiếu `SUPABASE_URL`, `SUPABASE_SERVICE_KEY` trên Render |
| 6 | Điền tên, tỷ lệ đóng góp trong bảng phân công | P2 | Dở | Bản nháp số liệu thật ở [PhanCong.md](PhanCong.md), chờ cả nhóm chốt tỷ lệ và ký |
| 7 | Báo cáo PDF 20–35 trang | P2 tổng hợp, cả nhóm viết | Chưa | — |

> Quy ước: "Xong" chỉ được ghi khi mã đã **merge vào nhánh `main`** và chạy được
> trên máy của ít nhất một thành viên khác. Chạy được trên máy người viết không tính.
> Vì vậy các việc 2–4 đã merge nhưng vẫn ghi "Dở" cho tới khi một thành viên khác chạy thử.

## 2. Demo đã trình bày

| Thứ tự | Tính năng | Chạy trên | Ai bấm | Kết quả |
|---|---|---|---|---|
| 1 | Đăng nhập ADMIN, trang chủ theo vai trò | App Admin (Android) | | Đạt / Lỗi |
| 2 | Thêm sách và bản sách theo mã cá biệt | App Admin (Android) | | Đạt / Lỗi |
| 3 | Bạn đọc thấy ngay sách vừa thêm | App Client (Flutter) | | Đạt / Lỗi |
| 4 | Cho mượn → bạn đọc thấy phiếu và hạn trả | Admin → Client | | Đạt / Lỗi |
| 5 | Đặt trước → nhận trả quá hạn → phạt bậc thang → giữ 48 giờ | Client → Admin → Client | | Đạt / Lỗi |
| 6 | Thu phạt, báo cáo có biểu đồ | App Admin (Android) | | Đạt / Lỗi |

**Backend đang chạy tại:** `https://teamfifai-lms-api.onrender.com/health`

**Lần gọi API thành công gần nhất lúc:** 14h10 ngày 21/12/2026 (`/health` trả `database: ok`)

## 3. Số liệu sprint

| Chỉ số | Giá trị |
|---|---|
| Số commit của cả nhóm trong sprint (07/12–21/12, trên `main`) | 11, trong đó 9 commit thường và 2 commit merge |
| Số commit của từng người trong sprint | Bảo: 9 / Quang: 0 / Lộc: 0 / Hào: 0 |
| Số commit toàn kỳ, không tính merge (đề yêu cầu ≥ 15) | Bảo: 33 / Hào: 24 / Lộc: 14 / Quang: 11 |
| Số Pull Request đã merge (toàn kỳ) | 8, đều của Lộc ở tuần 9–11. Sprint này: 0, các nhánh được gộp trực tiếp |
| Số issue đang mở | 0 |
| Số màn hình đã xong / tổng số dự kiến | Android: 17 / 17 Activity · Flutter: 6 màn và khung điều hướng (đề yêu cầu tối thiểu 6 mỗi app) |
| Số endpoint API đã xong / tổng số dự kiến | 39 / 39 (37 đường dẫn `/api/v1` và 2 đường dẫn health), danh sách ở [api.md](api.md) |

## 4. Việc chưa xong và lý do

| Việc | Lý do thật (không viết "không đủ thời gian") | Hướng xử lý | Hạn mới |
|---|---|---|---|
| Các việc 2–4 chưa được người khác chạy thử | Toàn bộ code tuần 15 do P2 viết và kiểm trên một máy; sprint không có buổi thử chéo | P1, P3, P4 cài 2 APK release và chạy theo kịch bản demo, ghi kết quả vào mục 2 | 23/12/2026 |
| Video chưa quay trên Render | Không đăng nhập được vào server thật khi tự động quay; video hiện quay với server tạm cùng code | Quay lại trên server thật bằng tài khoản demo, có thuyết minh | Trước bảo vệ 2 ngày |
| Ảnh bìa | Chưa đặt khóa Supabase Storage trên Render; P1 giữ quyền cấu hình | P1 đặt biến môi trường, tạo bucket `anh-bia`, thử tải 1 ảnh | 24/12/2026 |
| Báo cáo PDF | Sprint ưu tiên làm các chức năng bắt buộc còn thiếu (quản lý sách, bạn đọc, phân loại) phát hiện khi đối chiếu đề tuần 15 | Chia mục theo [docs/report/README.md](report/README.md), mỗi người viết phần mình | Trước bảo vệ 3 ngày |
| Quang và Lộc chưa đủ 15 commit | (người liên quan tự ghi lý do) | Mỗi người tự commit phần việc còn lại bằng tài khoản của mình, qua Pull Request | Trước bảo vệ |
| Sprint này không có Pull Request | Nhóm gộp nhánh trực tiếp khi ghép tuần 13 và 15; `main` chưa bật branch protection | Bật branch protection hôm nay; từ nay mọi thay đổi qua PR có 1 người duyệt | 21/12/2026 |

## 5. Vướng mắc cần giảng viên hoặc nhóm khác hỗ trợ

1. Video demo quay bằng máy ảo Android có được chấp nhận thay cho máy thật không?
2. Supabase gói Free tự tạm dừng sau 7 ngày không dùng (đã xảy ra 06/12 và 15/12). Nhóm sẽ kiểm tra lại trước ngày bảo vệ; nếu hôm đó Supabase bị tạm dừng giữa giờ, nhóm có được dùng ảnh chụp dự phòng không?

## 6. Cam kết cho sprint tới

| # | Việc | Người làm | Hạn | Tiêu chí coi là xong |
|---|---|---|---|---|
| 1 | Chạy thử chéo 2 APK release theo kịch bản demo | P1, P3, P4 | 23/12/2026 | Mỗi người chạy đủ 10 bước trên máy mình, ghi Đạt/Lỗi vào mục 2; lỗi gặp phải có issue trên GitHub |
| 2 | Bổ sung commit cho đủ ≥ 15 mỗi người | P1, P3 | Trước bảo vệ | `git shortlog -sn --no-merges main` cho thấy mỗi người ≥ 15, commit đi qua PR có người duyệt |
| 3 | Báo cáo PDF đủ 9 mục, ≥ 25 ca kiểm thử có kết quả thật | Cả nhóm, P2 tổng hợp | Trước bảo vệ 3 ngày | File PDF 20–35 trang trong `docs/report/exports/`, bảng kiểm thử có cột thực tế |
| 4 | Video 5–8 phút có thuyết minh, quay trên server Render | P2 bấm, cả nhóm nói | Trước bảo vệ 2 ngày | Màn hình thấy địa chỉ Render; mỗi thành viên nói ít nhất một đoạn |
| 5 | Tập trọn kịch bản 12 phút hai lần, có bấm giờ | Cả nhóm | Trước bảo vệ 3 ngày | Hai lượt đều ≤ 12 phút, không vấp ở bước nào; ghi thời gian vào [KichBanDemo.md](KichBanDemo.md) |

## 7. Rút kinh nghiệm (mỗi người một câu)

| Thành viên | Việc nên tiếp tục làm | Việc nên dừng lại |
|---|---|---|
| Võ Văn Quốc Bảo (P2) | | |
| Nguyễn Đức Quang (P1) | | |
| Võ Anh Lộc (P3) | | |
| Huỳnh Triệu Hào (P4) | | |

---

**Thư ký:** ………………………… **Nhóm trưởng ký:** …………………………

*Nộp kèm báo cáo đồ án. Mỗi sprint một biên bản, đặt trong thư mục `docs/` của repo.*
