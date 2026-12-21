# BẢNG PHÂN CÔNG VÀ ĐÓNG GÓP — ĐỒ ÁN INT4211

**Nhóm:** TeamFifai **Mã đề:** 21 **Repo:** https://github.com/VOVANQUOCBAO/TeamFifai-LMS

> Số commit lấy từ nhánh `main` ngày 21/12/2026 (commit `f5ea07e`) bằng lệnh
> `git shortlog -sn --no-merges main`, không tính commit merge. Cột **Tỷ lệ** và **Ký xác nhận** do cả nhóm thống nhất rồi điền tay; số commit chỉ là một căn cứ, không tự suy ra tỷ lệ.

## 1. Ai làm gì

| Vai trò | Họ tên | MSSV | GitHub | Phạm vi | Việc chính đã làm |
|---|---|---|---|---|---|
| P1 — Backend nền tảng | Nguyễn Đức Quang | 231A290025 | `NguyenDucQuang` | `backend/` (config, db, auth, catalog, readers, storage), CSDL, dữ liệu mẫu | Khung backend, đăng nhập JWT + bcrypt, tra cứu sách và bạn đọc, dữ liệu mẫu 300 nhan đề / 700 bản / 200 bạn đọc, bốn báo cáo, API ảnh bìa, workflow job |
| P2 — Backend nghiệp vụ, nhóm trưởng | Võ Văn Quốc Bảo | 231A290036 | `VOVANQUOCBAO` | Lưu thông, tích hợp, deploy, tài liệu | Mượn / trả / gia hạn, phạt bậc thang, đặt trước và giữ 48 giờ, thu phạt, job; deploy Render + Supabase; ghép các nhánh tuần 11, 13, 15; làm thay các màn Android lưu thông tuần 13 (DEC-008); tuần 15: API và màn quản lý sách, bản sách, bạn đọc, phân loại, lọc phân loại trên Flutter, ký APK release |
| P3 — Android Admin | Võ Anh Lộc | 231A290093 | `voanhloc2005-cpu` | `admin-android/` | Use case, ma trận quyền, wireframe, danh mục màn hình (8 PR tuần 9–11); khung project Java/XML; màn đăng nhập, danh sách sách, cho mượn tuần 11 |
| P4 — Flutter Client | Huỳnh Triệu Hào | 231A290088 | `HTrieuHao` | `client-flutter/` | Toàn bộ app bạn đọc: đăng nhập, tra cứu, chi tiết và vị trí kệ, đang mượn, gia hạn, đặt trước + hủy có Hoàn tác, phạt và lịch sử, nhắc hạn trên máy; 31 test Flutter |

## 2. Số commit (không tính merge)

| Người | Tổng | W45 (02–08/11) | W46 | W47 (16–22/11) | W48 | W49 (30/11–06/12) | W50 | W51–52 (14–21/12) | Thư mục sửa nhiều nhất |
|---|---|---|---|---|---|---|---|---|---|
| Võ Văn Quốc Bảo (P2) | **33** | 4 | 1 | 5 | 0 | 14 | 0 | 9 | `admin-android/`, `contracts/`, `backend/src` |
| Huỳnh Triệu Hào (P4) | **24** | 0 | 0 | 18 | 0 | 6 | 0 | 0 | `client-flutter/` |
| Võ Anh Lộc (P3) | **14** ⚠ | 10 | 0 | 3 | 0 | 1 | 0 | 0 | `admin-android/`, `docs/design/` |
| Nguyễn Đức Quang (P1) | **11** ⚠ | 1 | 0 | 3 | 0 | 7 | 0 | 0 | `backend/src`, `contracts/`, `backend/database/` |

⚠ Chưa đạt mức tối thiểu **15 commit** của đề. Đề cũng yêu cầu commit **rải đều 8 tuần**: tuần 48 và 50 cả nhóm không có commit.

Pull Request đã merge: 8, đều của Võ Anh Lộc (#1–#8, tuần 9–11). Các lần ghép tuần 11, 13, 15 do P2 gộp nhánh trực tiếp, chưa qua PR.

## 3. Tỷ lệ đóng góp và xác nhận

| Người | Tỷ lệ nhóm thống nhất | Ký xác nhận |
|---|---|---|
| Nguyễn Đức Quang (P1) | ……… % | |
| Võ Văn Quốc Bảo (P2) | ……… % | |
| Võ Anh Lộc (P3) | ……… % | |
| Huỳnh Triệu Hào (P4) | ……… % | |
| **Tổng** | **100 %** | |

Ngày thống nhất: ……/……/2026

## 4. Kiểm lại số liệu

```powershell
git -C "D:\lập trình di động\TeamFifai-LMS" shortlog -sn --no-merges main
```

Hoặc trên GitHub: **Insights → Contributors**.
