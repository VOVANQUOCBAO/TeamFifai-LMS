# Chuẩn bị mốc tuần 13

Mốc tuần 13 theo PDF (mục D.3): **bản chạy được — cả hai app gọi API thật, demo được luồng nghiệp vụ chính**. Tuần 12–13 cũng là giai đoạn làm *điểm nhấn kỹ thuật* của đề 21: phân biệt SÁCH / BẢN SÁCH, đặt trước theo nhan đề, giữ bản vừa trả cho người đầu hàng đợi 48 giờ, phạt quá hạn theo biểu phạt bậc thang.

## Gói giao việc cho từng người

Mỗi thành viên tải **một** tệp zip dưới đây và bắt đầu từ `BAT_DAU_TAI_DAY.md` bên trong. Cả bốn gói chứa cùng một bộ `contracts/` (bản v1.0.0 đang chạy trên repo — người 2 bổ sung v1.1.0 trong ngày đầu) và PDF đề tài, chỉ khác file task của người đó.

| Tệp | Người | Nhánh | Nội dung chính |
|---|---|---|---|
| `ThanhVien_1_Backend.zip` | 1 — Nguyễn Đức Quang | `member1/backend` | Dữ liệu mẫu 300/700/200, ảnh bìa Supabase Storage, bốn báo cáo, hạ tầng gọi job |
| `ThanhVien_2_TichHop.zip` | 2 — Võ Văn Quốc Bảo | `member2/integration` | Hợp đồng v1.1.0, trả sách + phạt bậc thang, gia hạn, đặt trước/giữ 48 giờ, thu phạt, job, ghép hệ thống |
| `ThanhVien_3_Android.zip` | 3 — Lộc | `member3/android` | Phiếu mượn, nhận trả, hàng đợi, thu phạt, báo cáo có biểu đồ, phân quyền hai vai trò |
| `ThanhVien_4_Flutter.zip` | 4 — Hào | `member4/flutter` | Chi tiết sách + vị trí kệ, đặt trước, hàng đợi của tôi, gia hạn, phạt/lịch sử, nhắc hạn trên máy |

Trong mỗi zip:

```text
ThanhVien_N_<VaiTro>/
  BAT_DAU_TAI_DAY.md                  # đọc trước, 5 bước
  QuyUocChung_Tuan13.md               # quy ước chung và phạm vi sửa
  00_TongHop_Tuan13.md                # hợp đồng API v1.1.0, số nghiệp vụ, kịch bản demo, lịch 7 ngày
  0X_NguoiX_..._Tuan13.md             # task riêng của người đó
  05_QuyTrinhGitHubVaNghiemThu_Tuan13.md
  contracts/                          # bộ chung, không tự sửa (v1.0.0; người 2 phát hành v1.1.0)
  DoAn_INT4211_QuanLyThuVienTruongHoc.pdf
```

## Đọc trực tiếp trên GitHub

- [Bản tổng hợp tuần 13](00_TongHop_Tuan13.md) — hợp đồng API, số nghiệp vụ chốt, kịch bản demo 8 bước, lịch 7 ngày.
- [Người 1 — Backend nền tảng](01_Nguoi1_BackendNenTang_Tuan13.md)
- [Người 2 — Backend nghiệp vụ và tích hợp](02_Nguoi2_BackendNghiepVu_Tuan13.md)
- [Người 3 — Android Admin](03_Nguoi3_AndroidAdmin_Tuan13.md)
- [Người 4 — Flutter Client](04_Nguoi4_FlutterClient_Tuan13.md)
- [Quy ước chung v1.1.0](QuyUocChung_Tuan13.md)
- [Quy trình GitHub và nghiệm thu](05_QuyTrinhGitHubVaNghiemThu_Tuan13.md)

## Vì sao bốn việc chạy song song được

1. Hợp đồng v1.1.0 phát hành trước; JSON mẫu nằm ngay trong file task của từng người.
2. Mỗi app làm `mock` trước bằng fixture tự tạo, rồi mới chuyển `live` — không ai chờ backend.
3. Tuần này **không đổi cấu trúc bảng**; ràng buộc làm bằng transaction và khóa hàng.
4. Mỗi file một chủ; chỗ giáp ranh (`app.js`, `package.json`, `seed.sql`) đã gán trước.
5. Mỗi người một nhánh mới tách từ `main`; chỉ người 2 hợp nhất.
6. Đổi JSON = đổi hợp đồng: báo trước khi push, người 2 cập nhật `contracts/` trong ngày.

## Trạng thái

Đây là đầu mục lập kế hoạch. Chưa có tác vụ nào được đánh dấu đã hoàn thành; chỉ đánh dấu khi có commit và bằng chứng thật.

## Khi sửa tài liệu giao việc

Các file `.md` trong thư mục này là nguồn chuẩn; zip chỉ là bản đóng gói để phát cho thành viên. Sửa `.md` xong thì đóng gói lại để bốn người đọc đúng một bản:

```powershell
pwsh -File docs/planning/week-13/dong-goi.ps1
```

Script sao chép tài liệu + `contracts/` + PDF vào bốn thư mục tạm rồi nén thành bốn zip cùng tên như bảng trên.
