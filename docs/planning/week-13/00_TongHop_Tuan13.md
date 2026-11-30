# Kế hoạch tuần 13 — bản chạy được và điểm nhấn kỹ thuật

**Trạng thái:** kế hoạch giao việc. Chưa có mục nào được đánh dấu hoàn thành; chỉ đánh dấu khi có bằng chứng thật (commit, ảnh chụp, kết quả kiểm thử).

Mốc tuần 13 theo PDF đề tài (mục D.3): **bản chạy được — cả hai app gọi API thật và demo được luồng nghiệp vụ chính**. Tuần 12–13 cũng là giai đoạn làm *điểm nhấn kỹ thuật* của đề 21, phần tạo khác biệt giữa 7 và 9 điểm: **phân biệt SÁCH (nhan đề) với BẢN SÁCH (mã cá biệt), giữ bản vừa trả cho người đầu hàng đợi trong 48 giờ, và phạt quá hạn theo biểu phạt bậc thang**.

## 1. Xuất phát điểm sau tuần 11

Đã có, có bằng chứng trong [báo cáo tích hợp tuần 11](../../integration/README.md):

- Backend deploy thật: `https://teamfifai-lms-api.onrender.com` · `/health` 200 · Supabase 10 bảng, `schema.sql` + `seed.sql` chạy lại được.
- 6 API thật: đăng nhập, danh sách sách, chi tiết sách (kèm bản + vị trí kệ), danh sách bạn đọc, cho mượn (transaction + khóa + đủ mã lỗi 409), phiếu đang mượn của tôi.
- Android 3 màn, Flutter 3 màn đều gọi API thật ở chế độ `live`; `npm test` 14/14, `flutter analyze` sạch.

Còn thiếu so với mốc tuần 13 (đây là toàn bộ nội dung tuần này):

| Thiếu | Ai làm tuần 13 |
|---|---|
| Trả sách, tính phạt bậc thang, gia hạn | Người 2 |
| Đặt trước theo nhan đề, hàng đợi, giữ 48 giờ, phát sách cho người đặt | Người 2 |
| Thu phạt; job hết giữ | Người 2 |
| Bốn báo cáo nghiệp vụ | Người 1 (xem ghi chú ở mục 3) |
| Dữ liệu mẫu đủ số lượng (300 nhan đề / 700 bản / 200 bạn đọc) | Người 1 |
| Ảnh bìa từ Supabase Storage | Người 1 |
| Android: màn phiếu mượn, trả sách, hàng đợi, báo cáo có biểu đồ, phân quyền 2 vai trò | Người 3 |
| Flutter: chi tiết sách + vị trí kệ, đặt trước, vị trí hàng đợi, gia hạn, phạt, nhắc hạn trên máy | Người 4 |

## 2. Nguyên tắc để bốn việc chạy song song, không ai phải chờ ai

Bốn gói việc dưới đây **cắt theo thư mục và theo đầu ra**, không cắt theo thời điểm. Một người phải làm xong cả gói mà không cần người khác đẩy code trước, nhờ sáu quy tắc sau.

1. **Hợp đồng có trước, code theo sau.** Người 2 phát hành `contracts/` v1.1.0 (đường dẫn API, JSON mẫu, mã lỗi) **trong 24 giờ đầu**. Bản đặc tả rút gọn nằm ngay trong tài liệu của từng người (mục 5), nên nếu hợp đồng chậm thì Người 3 và Người 4 vẫn dựng được giao diện với dữ liệu mẫu mà không phải hỏi lại.
2. **Mock trước, live sau.** Hai app đã có sẵn hai cài đặt `mock` và `live` của cùng một interface repository. Mỗi màn hình mới phải chạy được ở `mock` bằng dữ liệu mẫu **do chính người làm tự tạo từ JSON trong tài liệu của mình**, rồi mới chuyển sang `live`. Không có màn hình nào bị chặn vì backend chưa xong.
3. **Không đổi cấu trúc bảng trong tuần này.** Schema hiện tại đã đủ cho trả, gia hạn, đặt trước và phạt (`ban_sach.trang_thai` có `GIU_CHO`, `dat_truoc` có `trang_thai` + `giu_den_luc`, `phat` có `UNIQUE phieu_muon_id`). Mọi ràng buộc của tuần 13 được thực thi bằng transaction và khóa hàng, không bằng DDL. Nếu buộc phải thêm cột, Người 2 gửi yêu cầu, Người 1 thêm trong ngày và cả nhóm ghi vào `decisions.md`.
4. **Mỗi file một chủ.** Không ai sửa file của người khác; chỗ giáp ranh đã được gán trước ở mục 3. Ngoại lệ duy nhất: Người 2 sửa `admin-android/` hoặc `client-flutter/` khi tích hợp, và phải ghi rõ trong commit + báo người sở hữu.
5. **Nhánh riêng, không đẩy thẳng `main`.** Người 1 → `member1/backend`; Người 3 → `member3/android`; Người 4 → `member4/flutter`; Người 2 → `member2/integration` (nhánh đang giữ bản deploy). Chỉ Người 2 hợp nhất vào `main` và gắn tag `week13-demo`.
6. **Đổi JSON là đổi hợp đồng.** Muốn đổi tên trường, thêm enum hay mã lỗi, phải nói trong nhóm **trước khi push**; Người 2 cập nhật `contracts/` + `docs/api.md` trong cùng ngày. Không tự thêm trường ở app rồi mặc định backend sẽ trả.

## 3. Bốn gói việc độc lập

| Người | Gói việc tuần 13 | Thư mục được sửa | Đầu ra bàn giao | Người kiểm chéo |
|---|---|---|---|---|
| **1 — Nguyễn Đức Quang** (`NguyenDucQuang`) | Dữ liệu mẫu đủ số lượng, ảnh bìa Supabase Storage, bốn báo cáo, hạ tầng gọi job | `backend/database/`, `backend/scripts/`, `backend/src/modules/reports/`, `backend/src/modules/storage/`, `backend/docs/api.md`, `.github/workflows/`, `render.yaml` | `seed` 300/700/200 chạy lại được; 4 endpoint `/bao-cao/*` + JSON; bucket ảnh bìa; job gọi tự động mỗi 10 phút | Người 2 review SQL + quyền; Người 3 kiểm biểu đồ báo cáo |
| **2 — Võ Văn Quốc Bảo** (`VOVANQUOCBAO`) | Chủ hợp đồng v1.1.0, toàn bộ lưu thông còn lại (trả, gia hạn, đặt trước, giữ 48 giờ, phạt, job), ghép hệ thống | `contracts/`, `docs/`, `backend/src/modules/loans/`, `reservations/`, `fines/`, `jobs/`, `backend/src/app.js`, `backend/seed.sql`, `backend/tests/` | 12 endpoint mới + job; 400 phiếu/40 đặt trước; bản deploy đã ghép 3 nhánh, tag `week13-demo` | Người 1 review transaction/khóa; Người 3 và 4 nghiệm thu API |
| **3 — Lộc** (`voanhloc2005-cpu`) | Android: 4 màn còn thiếu của luồng lưu thông + báo cáo có biểu đồ + phân quyền 2 vai trò | `admin-android/` | Phiếu đang mượn, Nhận trả, Hàng đợi/phát sách, Báo cáo biểu đồ; mock + live | Người 2 kiểm API; Người 4 kiểm luồng xuyên hai app |
| **4 — Hào** (`HTrieuHao`) | Flutter: chi tiết sách, đặt trước, hàng đợi của tôi, gia hạn, phạt, nhắc hạn trên máy | `client-flutter/` | 4 màn mới + thông báo nhắc hạn; mock + live | Người 2 kiểm API; Người 3 kiểm luồng xuyên hai app |

**Ghi chú về bốn báo cáo:** theo [OWNERSHIP](../../OWNERSHIP.md) báo cáo thuộc Người 2. Tuần 13 chuyển tạm sang Người 1 vì đây là bốn câu truy vấn đọc trên đúng các bảng Người 1 đang giữ (`sach`, `ban_sach`, `ban_doc`, `phieu_muon`, `phat`), không dùng chung một dòng code nào với transaction lưu thông của Người 2; đổi lại Người 2 đủ thời gian cho trả/giữ 48 giờ/phạt và việc ghép hệ thống. Người 1 cập nhật lại dòng này trong `docs/OWNERSHIP.md` khi bắt đầu.

## 4. Kịch bản demo chung (một luồng, cả bốn người cùng phải đạt)

Đây là thứ được chấm ở mốc tuần 13 và là nội dung video demo. Không ai được "đạt" nếu luồng này đứt ở phần mình.

1. **Thủ thư (Android)** đăng nhập, tra cứu một nhan đề còn bản rảnh, cho bạn đọc `BD0001` mượn bản `BS0001`.
2. **Bạn đọc (Flutter)** đăng nhập đúng tài khoản của `BD0001`, mở *Đang mượn*, thấy phiếu vừa tạo và hạn trả đúng giờ Việt Nam.
3. **Bạn đọc** tra cứu một nhan đề đã hết bản rảnh, mở chi tiết thấy **vị trí kệ** và **0 bản rảnh**, bấm *Đặt trước* → nhận **vị trí 1 trong hàng đợi**.
4. **Thủ thư** mở phiếu của `BD0001`, bấm *Nhận trả*. Nếu phiếu quá hạn, màn hình hiện **số ngày quá hạn và tiền phạt tính theo biểu phạt bậc thang**; bản sách chuyển sang `RANH`.
5. Vì nhan đề đó có hàng đợi, backend **giữ bản vừa trả** cho người đứng đầu: bản → `GIU_CHO`, lượt đặt → `DANG_GIU`, `giuDenLuc = lúc trả + 48 giờ`.
6. **Bạn đọc** mở *Đặt trước của tôi*, thấy trạng thái "Đã giữ cho bạn", **giờ hết giữ**, và hủy được (hủy xong hàng đợi nhường người kế tiếp).
7. **Thủ thư** bấm *Phát sách cho người đặt* → tạo phiếu mượn trong cùng một transaction, lượt đặt thành `DA_NHAN`.
8. **Thủ thư** mở *Báo cáo*: sách mượn nhiều nhất (biểu đồ), tỷ lệ quá hạn, tổng tiền phạt.

Nếu hết 48 giờ mà chưa phát: job chuyển lượt đặt sang `HET_HAN`, bản về `RANH` và nhường cho người kế tiếp — phải chứng minh được bằng cách chỉnh `giu_den_luc` trong DB rồi gọi job, không cần chờ 2 ngày.

## 5. Hợp đồng API v1.1.0 (nguồn chuẩn cho cả bốn người)

Quy ước giữ nguyên như v1.0.0: prefix `/api/v1`, UUID dạng string, DB snake_case / JSON camelCase, thành công `{data}`, danh sách thêm `meta.page/pageSize/total`, lỗi `{error:{code,message}}`, thời điểm là UTC ISO 8601 (`2026-12-01T03:00:00Z`), ngày là `YYYY-MM-DD` theo giờ Việt Nam, tiền là số nguyên VNĐ.

| # | Endpoint | Quyền | Ai làm | Dùng ở đâu |
|---|---|---|---|---|
| 1 | `GET /phieu-muon?trangThai=&tuKhoa=&page=&pageSize=` | ADMIN, THU_THU | 2 | Android: danh sách phiếu |
| 2 | `PATCH /phieu-muon/:id/tra` | ADMIN, THU_THU | 2 | Android: nhận trả + phạt |
| 3 | `PATCH /phieu-muon/:id/gia-han` | ADMIN, THU_THU, BAN_DOC (chỉ phiếu của mình) | 2 | Android + Flutter: gia hạn |
| 4 | `POST /dat-truoc` `{sachId}` | BAN_DOC | 2 | Flutter: đặt trước |
| 5 | `GET /dat-truoc/cua-toi` | BAN_DOC | 2 | Flutter: vị trí hàng đợi |
| 6 | `DELETE /dat-truoc/:id` | chủ lượt, THU_THU | 2 | Flutter + Android: hủy |
| 7 | `GET /dat-truoc?sachId=` | ADMIN, THU_THU | 2 | Android: hàng đợi theo nhan đề |
| 8 | `POST /dat-truoc/:id/nhan` | ADMIN, THU_THU | 2 | Android: phát sách cho người đặt |
| 9 | `GET /ban-doc/toi/lich-su` | BAN_DOC | 2 | Flutter: lịch sử mượn |
| 10 | `GET /ban-doc/toi/phat` | BAN_DOC | 2 | Flutter: nợ phạt |
| 11 | `GET /phat?daThu=&banDocId=` | ADMIN, THU_THU | 2 | Android: thu phạt |
| 12 | `PATCH /phat/:id/thu` | ADMIN, THU_THU | 2 | Android: xác nhận đã thu |
| 13 | `POST /internal/jobs/thu-vien` (header `x-job-secret`) | hệ thống | 2 | Job hết giữ 48 giờ |
| 14 | `GET /bao-cao/sach-hot?tu=&den=&gioiHan=` | ADMIN, THU_THU | 1 | Android: biểu đồ |
| 15 | `GET /bao-cao/qua-han?tu=&den=` | ADMIN, THU_THU | 1 | Android: tỷ lệ quá hạn |
| 16 | `GET /bao-cao/chua-muon` | ADMIN, THU_THU | 1 | Android: sách chưa ai mượn |
| 17 | `GET /bao-cao/tien-phat?tu=&den=` | ADMIN, THU_THU | 1 | Android: tổng tiền phạt |

Mã lỗi mới (thêm vào `contracts/`):

| Mã | HTTP | Khi nào |
|---|---|---|
| `PHIEU_DA_TRA` | 409 | Trả một phiếu đã trả |
| `GIA_HAN_KHONG_DUOC` | 409 | Quá hạn, đã gia hạn hết lượt, sách có người đặt trước, hoặc thẻ hết hạn |
| `SACH_CON_BAN_RANH` | 409 | Đặt trước khi vẫn còn bản rảnh |
| `DA_CO_DAT_TRUOC` | 409 | Đã có một lượt đang chờ cho cùng nhan đề |
| `DAT_TRUOC_HET_HAN` | 409 | Phát sách cho lượt đã hết hạn giữ |
| `DAT_TRUOC_CHUA_GIU` | 409 | Phát sách khi lượt còn `DANG_CHO`, chưa tới lượt giữ |
| `DAT_TRUOC_DA_HUY` | 409 | Hủy/phát một lượt đã hủy hoặc đã nhận |
| `PHAT_DA_THU` | 409 | Thu lại khoản đã thu |

## 6. Số nghiệp vụ chốt cho tuần 13

Bổ sung vào `contracts/policies.json` (v1.1.0). Đây là **quy ước của nhóm**, không phải con số PDF bắt buộc — trừ 48 giờ và nhắc trước 2 ngày là yêu cầu của đề.

| Tham số | Giá trị | Ghi chú |
|---|---|---|
| `loanDurationHours` | 336 (14 ngày) | Giữ nguyên tuần 11 |
| `maxRenewals` / `renewExtraDays` | 1 lần / +7 ngày | Từ chối nếu sách có người đặt trước hoặc phiếu đã quá hạn |
| `holdHours` | 48 | Giữ bản vừa trả cho người đầu hàng đợi |
| `defaultBorrowLimit` | 3 | Giữ nguyên |
| `fineTiers` | 1–3 ngày: 2.000đ/ngày · 4–10: 3.000đ/ngày · ≥11: 5.000đ/ngày | Bậc thang lũy tiến: mỗi ngày tính theo bậc chứa nó. 12 ngày = 3×2.000 + 7×3.000 + 2×5.000 = 37.000đ |
| `overdueDayRule` | `max(0, ngày(trả) − ngày(hạn))` theo `Asia/Ho_Chi_Minh` | Trả trong đúng ngày hạn = 0 ngày quá hạn |
| `reservationOrder` | FIFO theo `dat_luc`, hòa thì theo `id` | Vị trí hiển thị 1-based |
| `maxReservationsPerReader` | 1 lượt đang chờ cho mỗi nhan đề | Thực thi bằng khóa hàng `sach`, không thêm index |

## 7. Lịch bảy ngày (30/11 – 06/12/2026)

Hạn nộp chính thức lấy theo LMS; bảng này là nhịp nội bộ để không dồn vào ngày cuối.

| Ngày | Người 1 | Người 2 | Người 3 | Người 4 |
|---|---|---|---|---|
| **D1 30/11** | Script sinh dữ liệu, chạy thử DB trống | Phát hành `contracts/` v1.1.0 + `docs/api.md` + tag; khung router | Dựng DTO + repository mở rộng + 2 màn mock | Dựng model + repository mở rộng + 2 màn mock |
| **D2 01/12** | Seed 300/700/200 trên Supabase | `PATCH .../tra` + phạt bậc thang + test | Màn Phiếu đang mượn (RecyclerView) | Màn Chi tiết sách + Đặt trước |
| **D3 02/12** | Bốn `/bao-cao/*` | Gia hạn + đặt trước/hàng đợi + giữ 48 giờ | Màn Nhận trả (nối live API 2) | Màn Đặt trước của tôi + đếm ngược |
| **D4 03/12** | Ảnh bìa Storage | Phạt + job hết giữ + seed lưu thông | Màn Hàng đợi/phát sách | Gia hạn + Phạt/lịch sử |
| **D5 04/12** | GH Action gọi job, hoàn thiện bằng chứng | Test concurrency, deploy lại Render | Báo cáo có biểu đồ + phân quyền vai trò | Nhắc hạn trên máy + `flutter analyze` sạch |
| **D6 05/12** | Chạy lại checklist DB | Ghép 3 nhánh, deploy, chạy kịch bản mục 4 trên bản live, tag `week13-demo` | Nghiệm thu trên emulator với bản live | Nghiệm thu trên emulator với bản live |
| **D7 06/12** | Sửa lỗi cuối phần mình | Cập nhật `docs/integration/`, README, video | Quay phần Android của video | Quay phần Flutter của video |

## 8. Điều kiện nghiệm thu cuối tuần 13

- [ ] Cả 8 bước của kịch bản mục 4 chạy được trên **bản deploy Internet**, không phải localhost.
- [ ] `GET /health` 200; gọi API cần đăng nhập không kèm token → 401; gọi API quản trị bằng token bạn đọc → 403.
- [ ] `schema.sql` + `seed.sql` chạy lại từ DB trống không lỗi; dữ liệu mẫu đạt 300 nhan đề / 700 bản / 200 bạn đọc / 400 phiếu (có quá hạn) / 40 lượt đặt trước.
- [ ] Bốn báo cáo trả đúng số liệu và có thể đối chiếu bằng một câu SQL trong Supabase SQL Editor.
- [ ] Android: 6 màn trở lên, ít nhất 2 RecyclerView, 1 biểu đồ thật, dialog xác nhận trước khi hủy/xóa, đủ ba trạng thái tải/xong/lỗi, không mất dữ liệu khi xoay màn hình.
- [ ] Flutter: 6 màn trở lên, 2 `ListView.builder` từ API, form + validator, SnackBar có Hoàn tác khi hủy đặt trước, `flutter analyze` không lỗi, kiểm tra `mounted` sau mỗi `await`.
- [ ] Không đổi cấu trúc bảng so với tuần 11 (hoặc đã ghi rõ lý do trong `decisions.md`).
- [ ] `python contracts/verify_contracts.py` → `Contract 1.1.0: OK`.
- [ ] Mỗi người có ít nhất 3 commit có ý nghĩa trong tuần, bằng tài khoản GitHub riêng.
- [ ] Bảng phân công trong `docs/planning/assignment.md` đã điền tên thật và tỷ lệ; `docs/OWNERSHIP.md` đã điền tên.

## 9. Rủi ro và phương án

| Rủi ro | Dấu hiệu | Phương án |
|---|---|---|
| Người 2 ôm quá nhiều, trễ API 2 (trả sách) — chặn cả hai app | Hết D2 chưa có `PATCH .../tra` chạy trên Render | Người 2 làm đúng thứ tự D2: trả → gia hạn → đặt trước → phạt → job. Nếu D4 vẫn chưa xong, Người 3 dựng xong UI từ mock và chuyển live sau; không ai chờ |
| Ghép ba nhánh sinh conflict lớn | Conflict ở `app.js`, `schema.sql`, `pubspec`/`build.gradle` | Không ai sửa file của người khác (mục 2.4); Người 2 ghép trên nhánh riêng, chạy `verify_contracts.py` + `npm test` trước khi merge `main` |
| Render free ngủ, demo bị chờ 1 phút | Lần gọi đầu chậm | GH Action ping `/health` mỗi 10 phút (Người 1) + gọi thử 3 phút trước khi demo |
| Supabase tạm dừng sau 7 ngày không dùng | Query báo lỗi kết nối | Người 1 kiểm tra trước D6; job ping đã giữ dự án hoạt động |
| 48 giờ không thể chờ để chứng minh | Không có gì để quay video | Chỉnh `giu_den_luc` về quá khứ bằng SQL rồi gọi job; ghi rõ trong báo cáo kiểm thử |
| Số liệu báo cáo lệch với dữ liệu thật | Hai người báo hai con số | Mọi ca kiểm thử báo cáo phải kèm câu SQL đối chiếu trong `docs/testing/evidence/p1/` |

## 10. Theo dõi commit

Quy định cả đồ án: **ít nhất 15 commit có ý nghĩa mỗi người, bằng tài khoản riêng, rải đều** (PDF mục E.3). Tuần này mỗi người tối thiểu 3 commit: một cho phần code chính, một cho kiểm thử/bằng chứng, một cho tài liệu bàn giao. Không tách giả một thay đổi thành nhiều commit, không commit rỗng.

Người 2 kiểm lịch sử trước khi hợp nhất:

```powershell
git log --format='%an %s' --since='2026-11-30' origin/member1/backend origin/member3/android origin/member4/flutter
```

Nếu một người chưa có commit nào tính đến D5, Người 2 báo trực tiếp trong nhóm thay vì tự làm hộ phần đó.

## 11. Tài liệu của từng người

- [Người 1 — Backend nền tảng](<01_Nguoi1_BackendNenTang_Tuan13.md>)
- [Người 2 — Backend nghiệp vụ và tích hợp](<02_Nguoi2_BackendNghiepVu_Tuan13.md>)
- [Người 3 — Android Admin](<03_Nguoi3_AndroidAdmin_Tuan13.md>)
- [Người 4 — Flutter Client](<04_Nguoi4_FlutterClient_Tuan13.md>)

Nguồn: tài liệu môn `DoAn_INT4211_QuanLyThuVienTruongHoc.pdf` (mục C, D.3, Đề 21) và `DoAn_CuoiKy_GioiThieu_INT4211.pdf` (lịch nộp 8 tuần); [danh mục nguồn của nhóm](../../references.md); [kế hoạch tuần 9](../week-09/00_TongHop_Tuan9.md).
