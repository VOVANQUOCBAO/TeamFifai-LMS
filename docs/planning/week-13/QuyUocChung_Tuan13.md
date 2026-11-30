# Quy ước chung v1.1.0 — Tuần 13, đề 21

Bản này thay cho quy ước v1.0.0 của tuần 11. Đọc cùng [bản tổng hợp tuần 13](00_TongHop_Tuan13.md); khi hai chỗ khác nhau, bản tổng hợp là nguồn chuẩn.

## Cách làm

Người 2 là người điều phối, viết nghiệp vụ lưu thông và là người ghép hệ thống. Người 1, 3, 4 làm xong phần được giao, commit và push lên nhánh GitHub riêng. Người 2 nhận ba nhánh, ghép mã nguồn, chạy lại kiểm thử, deploy và chốt mốc.

Không ai phải chờ người khác viết code trước:

- Cả bốn người nhận **cùng một bộ `contracts/` v1.1.0** trong gói này ngay từ đầu.
- Phần dùng API chưa có thì phát triển và kiểm bằng **fixture**; tiêu chí "chạy thật" chỉ nghiệm thu sau khi ghép.
- Mỗi người một thư mục, một nhánh, một bộ file — chi tiết ở mục "Phạm vi sửa".

## Phạm vi tuần 13

Mốc tuần 13 theo PDF (mục D.3): **bản chạy được — cả hai app gọi API thật và demo được luồng nghiệp vụ chính**. Tuần 12–13 đồng thời là giai đoạn làm *điểm nhấn kỹ thuật* của đề 21: phân biệt SÁCH và BẢN SÁCH, đặt trước theo nhan đề, giữ bản vừa trả cho người đầu hàng đợi 48 giờ, phạt quá hạn theo biểu phạt bậc thang.

Bốn gói việc (chi tiết trong bản tổng hợp và file của từng người):

| Người | Gói việc |
|---|---|
| 1 — Quang | Dữ liệu mẫu 300 nhan đề / 700 bản / 200 bạn đọc, ảnh bìa Supabase Storage, bốn báo cáo, hạ tầng gọi job |
| 2 — Bảo | Hợp đồng v1.1.0, trả sách + phạt bậc thang, gia hạn, đặt trước/giữ 48 giờ/phát sách, thu phạt, job, ghép hệ thống |
| 3 — Lộc | Android: phiếu mượn, nhận trả, hàng đợi, thu phạt, báo cáo có biểu đồ, phân quyền hai vai trò |
| 4 — Hào | Flutter: chi tiết sách + vị trí kệ, đặt trước, hàng đợi của tôi, gia hạn, phạt/lịch sử, nhắc hạn trên máy |

## Công nghệ theo PDF

| Phần | Công nghệ |
|---|---|
| Android Admin | Android Studio, Java + XML, minSdk 24; Retrofit 2 + Gson |
| Flutter Client | Flutter 3.35+, Dart 3; gói `http`; `shared_preferences` |
| Backend | Node.js 20 + Express 4, JavaScript, `pg` và SQL thuần |
| Xác thực | JWT tự phát hành + bcrypt |
| CSDL | PostgreSQL trên Supabase |
| Ảnh/tệp | Supabase Storage |
| Deploy | Render Web Service |
| Mã nguồn | Một repo GitHub chung, nhánh riêng từng người |

Không tự đổi stack, không tự đổi phiên bản thư viện chính. Cần thêm dependency thì báo người 2 trước.

## Bộ chung duy nhất

**Trạng thái phiên bản:** gói phát cho bốn người đang chứa `contracts/` **v1.0.0** (bản tuần 11 đang chạy trên repo). Người 2 phát hành **v1.1.0** lên `main` trong ngày đầu (tag `contract-v1.1.0`) với 17 đường dẫn, 8 mã lỗi và số nghiệp vụ mới. Trước khi có tag đó, mọi người code theo **mục 5 của `00_TongHop_Tuan13.md`** — bản đặc tả rút gọn nhưng đủ trường, đủ mã lỗi. Sau khi người 2 phát hành: `git fetch origin && git rebase origin/main` để lấy đúng bộ file, không tự chép tay.

```text
contracts/
  openapi.yaml       # nguồn chuẩn của mọi giao tiếp HTTP, v1.1.0
  database.md        # cấu trúc 10 bảng (tuần 13 KHÔNG đổi bảng)
  policies.json      # phiên bản, vai trò, trạng thái, số nghiệp vụ (48 giờ, bậc phạt…)
  demo-ids.json      # ID/tài khoản mẫu thống nhất
  fixtures/          # JSON mẫu: dùng cho UI ở chế độ mock và cho test
  manifest.json      # checksum để phát hiện sửa ngoài quy trình
  verify_contracts.py
```

- `openapi.yaml` là chuẩn của giao tiếp; `docs/api.md` và README chỉ giải thích.
- Fixture minh họa schema đã chốt, **không thay thế** dữ liệu thật khi nghiệm thu.
- Không tự sửa `contracts/`. Muốn đổi tên trường, thêm mã lỗi hay đổi số nghiệp vụ: báo người 2, người 2 tăng phiên bản và thông báo cả nhóm trong ngày.

## Phạm vi sửa

| Người | Được sửa | Không được sửa |
|---|---|---|
| 1 | `backend/database/seeds/platform/`, `backend/scripts/`, `backend/src/modules/reports/`, `backend/src/modules/storage/`, `backend/docs/api.md`, `.github/workflows/`, `render.yaml` | mọi module khác, `contracts/`, hai app |
| 2 | `contracts/`, `docs/`, `backend/src/modules/{loans,reservations,fines,jobs}/`, `backend/src/app.js`, `backend/seed.sql`, `backend/tests/` | `reports/`, `storage/`, `database/seeds/platform/`, hai app (trừ khi tích hợp, phải báo) |
| 3 | `admin-android/` | `backend/`, `client-flutter/`, `contracts/`, `docs/` |
| 4 | `client-flutter/` | `backend/`, `admin-android/`, `contracts/`, `docs/` |

Chỗ giáp ranh đã gán trước, không tự quyết:

- `backend/src/app.js`: người 2 giữ dòng mount `loans/reservations/fines`; người 1 thêm **2 dòng** mount `reports/storage` ngay dưới. Không xoá dòng của nhau.
- `backend/package.json`: người 1 giữ (script seed + dependency). Người 2 cần dependency mới thì báo.
- `backend/seed.sql`: người 2 sửa; người 1 chỉ thêm file trong `database/seeds/platform/`.
- `docs/planning/`: người 2 giữ.

## Quy ước dữ liệu và kết nối

- `API_BASE_URL` của hai app kết thúc bằng `/api/v1/`, ví dụ `https://teamfifai-lms-api.onrender.com/api/v1/`. Endpoint trong app là `sach`, `phieu-muon`, `dat-truoc` — không lặp `/api/v1`.
- `/health` nằm ngoài `/api/v1`. Mọi endpoint khác ở dưới `/api/v1`.
- Xác thực: `Authorization: Bearer <token>`; JWT có `sub = nguoi_dung.id`, `vaiTro`, `exp` (24 giờ ở môi trường demo). Quyền luôn kiểm ở backend; ẩn nút ở app không tính là phân quyền.
- DB snake_case, JSON camelCase; UUID là chuỗi; **thời điểm** là ISO 8601 UTC (`2026-12-01T03:00:00Z`), **ngày** là `YYYY-MM-DD` theo giờ Việt Nam; tiền là số nguyên VNĐ.
- Danh sách trả `data` là mảng + `meta { page, pageSize, total }`; mặc định `page=1`, `pageSize=20`, tối đa 100.
- Lỗi trả `{ "error": { "code": "...", "message": "..." } }`; `message` là câu tiếng Việt hiển thị được nguyên văn trên app.
- Các lệnh ghi dùng `PATCH`/`DELETE` với body `{}` khi không có dữ liệu — body chứa trường lạ phải trả 400 như tuần 11.
- SÁCH là nhan đề (`sach`); BẢN SÁCH là cuốn cụ thể (`ban_sach`). **Mượn theo bản**, **đặt trước theo nhan đề**. `POST /phieu-muon` nhận `banSachId`, `POST /dat-truoc` nhận `sachId`.
- Thứ tự khóa trong mọi transaction: `sach → ban_doc → dat_truoc → phieu_muon → ban_sach`. Chỉ lấy khóa mình cần, nhưng lấy nhiều thì theo đúng thứ tự này.
- Job hệ thống dùng header `x-job-secret` so với biến `JOB_SECRET`; không dùng JWT, không log secret.

## Tuần này không đổi cấu trúc bảng

Schema 10 bảng hiện tại đã đủ cho trả, gia hạn, đặt trước và phạt (`ban_sach.trang_thai` có `GIU_CHO`; `dat_truoc` có `trang_thai` và `giu_den_luc`; `phat` có `UNIQUE phieu_muon_id`). Mọi ràng buộc được thực thi bằng transaction và khóa hàng, **không bằng DDL**.

Nếu buộc phải thêm cột/index: người 2 gửi yêu cầu bằng văn bản (file hoặc tin nhắn nhóm), người 1 thêm vào `schema.sql` và chạy trên Supabase, cả nhóm ghi vào `docs/decisions.md`. Không ai tự ALTER bảng trên DB chung.

## Hai chế độ của app

Mỗi app có một interface repository và hai cài đặt `mock`/`live`:

- `mock` đọc bản sao fixture trong `assets/`, không gọi mạng, giao diện hiện nhãn `DEMO`.
- `live` gọi HTTP thật; gặp 501 hoặc lỗi thì hiện thông điệp đúng, **không âm thầm chuyển sang dữ liệu giả**.

Android đọc Gradle property `appMode`/`apiBaseUrl`; Flutter đọc `--dart-define APP_MODE`/`API_BASE_URL`. Người 3/4 bàn giao **cả hai** cài đặt; người 2 chỉ đổi cấu hình rồi build lại, không viết lại DTO/hay form.

Mọi màn hình mới phải chạy được ở `mock` trước (dữ liệu mẫu do chính mình tạo từ JSON trong file task), sau đó chuyển sang `live` khi API trả 200. Ghi ngày chuyển trong bàn giao.

## Handoff bắt buộc của người 1, 3, 4

Push nhánh riêng và tạo `docs/handoff/tuan13-pN.md` gồm:

- tên nhánh và commit hash của **commit code** được bàn giao (commit handoff ghi hash của commit trước đó);
- phạm vi đã xong và phạm vi chưa xong (nói rõ, không đánh dấu hoàn thành khi chưa có bằng chứng);
- lệnh build/chạy đã dùng, cấu hình cần đặt;
- kết quả kiểm thử thật (số ca đạt/không đạt, ngày chạy, môi trường);
- vị trí APK/ảnh chụp nếu có; API/module còn chờ người 2;
- danh sách lỗi đã biết và cách né.

## Commit

- Mỗi người dùng tài khoản GitHub riêng, `user.email` đúng tài khoản. Commit hộ hoặc commit dưới tên người khác là vi phạm quy định môn (PDF E.3).
- Tuần này tối thiểu **3 commit có ý nghĩa** mỗi người: code chính, kiểm thử/bằng chứng, tài liệu bàn giao. Cả đồ án cần ít nhất 15 commit/người rải đều 8 tuần.
- Thông điệp mô tả việc đã làm (`feat(android): nhan tra sach, hien tien phat bac thang`), không dùng `update`, `fix`, `abc`.
- Không commit `.env`, mật khẩu DB, `JWT_SECRET`, `SUPABASE_SERVICE_KEY`, khóa ký app.
