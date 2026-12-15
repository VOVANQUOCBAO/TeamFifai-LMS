# Tích hợp tuần 13 — Người 2

Mục tiêu tuần 13: hai app gọi API thật, demo được luồng nghiệp vụ chính (mượn → quá hạn → trả → phạt → giữ chỗ 48 giờ → thu phạt → báo cáo). Nhánh `member2/integration`, hợp đồng `contracts` 1.1.0. Tuần 11 xem [README.md](README.md).

## 1. Đã ghép và làm thêm

| Phần | Nội dung | Commit chính |
|---|---|---|
| Backend (P1 + P2) | Trả sách kèm tình trạng bản, phạt bậc thang lũy tiến, gia hạn 1 lần +7 ngày, đặt trước theo nhan đề, giữ 48 giờ và nhường lượt, phát sách từ hàng đợi, thu phạt, 4 báo cáo, job nhắc hạn/hết giữ chỗ | `377f6e8`, `3805509`, `d074aaf` |
| Seed cuối kỳ | 280 nhan đề, 660 bản, 190 bạn đọc (P1); 400 phiếu, 90 phạt, 40 lượt đặt trước (P2) | `9a3c105`, `e728a0d` |
| Deploy | Render kiểm `/health/live`, `/health` vẫn kiểm DB (DEC-007) | `fd129cb` |
| Android (P2 làm thay P3, DEC-008) | Trang chủ theo vai trò, Phiếu mượn, Nhận trả, Hàng đợi, Thu phạt, Báo cáo có biểu đồ | `86fa64a`, `e4c0814`, `64cd954` |
| Flutter (P4) | Đặt trước, hủy và hoàn tác, gia hạn, phạt, lịch sử | đã có trên nhánh |

## 2. Kết quả kiểm thử có thật (06/12/2026)

| Kiểm tra | Kết quả |
|---|---|
| Backend `npm test` (PostgreSQL cục bộ) | 35/35 đạt |
| `python contracts/verify_contracts.py` | Contract 1.1.0: OK, 24 path |
| Android unit test (`FinePolicyTest`, `MockCirculationTest`, `Formatters`) | 13/13 đạt |
| Android chế độ DEMO trên emulator | Đủ 5 màn và trang chủ hai vai trò, 14 ảnh trong [`docs/testing/evidence/p2/android-week13`](../testing/evidence/p2/android-week13/README.md) |
| Flutter `flutter test` | 31/31 đạt |
| Flutter `flutter analyze` | No issues found (chạy từ bản sao ở thư mục không dấu; trong thư mục có dấu, analyzer báo `FormatException`) |
| Build APK | Android mock và live (`-PappMode=live -PapiBaseUrl=https://teamfifai-lms-api.onrender.com/api/v1/`) đều đạt |

### Gọi thẳng API đã deploy (sau khi Supabase chạy lại)

| Ca | Kết quả |
|---|---|
| `GET /health` · `GET /health/live` | 200 `database: ok` · 200 |
| ADMIN: `/sach`, `/ban-doc`, `/phieu-muon` (cả lọc `QUA_HAN`, `DA_TRA`), `/dat-truoc`, `/phat?daThu=false` | 200 |
| ADMIN: 4 báo cáo `sach-hot`, `qua-han`, `chua-muon`, `tien-phat` | 200 |
| BAN_DOC: `/ban-doc/toi/dang-muon`, `/lich-su`, `/phat`, `/dat-truoc/cua-toi` | 200 |
| Phạt tạm tính trên phiếu quá hạn | 1, 2, 3, 16 ngày → 2.000, 4.000, 6.000, 57.000đ, khớp biểu phạt |

### Luồng demo 8 bước qua API trên bản deploy (15/12/2026)

26/26 kiểm tra đạt, sau khi nạp dữ liệu cuối kỳ. Chi tiết và ID: [bằng chứng](../testing/evidence/p2/demo-api-live-2026-12-15.md). Đây là gọi thẳng API, **chưa phải** thao tác trên giao diện hai app.

## 3. Còn mở

- Chạy luồng demo trên giao diện hai app với bản deploy, chụp ảnh minh chứng live.
- Ảnh bìa: đặt `SUPABASE_URL`, `SUPABASE_SERVICE_KEY` trên Render, tạo bucket `anh-bia`.
- Gắn tag `week13-demo` trên `main` sau khi demo trên app đạt.
- Điền tên và tỷ lệ trong `docs/OWNERSHIP.md`, `docs/planning/assignment.md`; APK và video trong `docs/submission/artifacts.md`.

## 4. Luồng demo đề xuất

1. Android, đăng nhập THỦ THƯ: trang chủ hiện số phiếu đang mượn, quá hạn.
2. Flutter, BAN_DOC: đặt trước một nhan đề đã hết bản rảnh.
3. Android → Phiếu mượn → lọc **Quá hạn** → chọn phiếu của nhan đề đó → **Nhận trả** → màn kết quả hiện phạt và cách tính từng bậc, kèm dòng "Đã giữ bản cho … đến … (48 giờ)".
4. Flutter: lượt đặt trước chuyển sang **Đang giữ**, thấy hạn nhận.
5. Android → Hàng đợi → **Phát sách** cho người đang được giữ → phiếu mới.
6. Android, ADMIN → Thu phạt → **Xác nhận đã thu** → tổng còn nợ giảm.
7. Flutter: mục Phạt của bạn đọc thấy khoản đã thu.
8. Android → Báo cáo 30/90 ngày: sách mượn nhiều, tiền phạt, sách chưa ai mượn.

Lần đầu mở trong ngày, mở `/health` trước một phút để Render thức dậy.
