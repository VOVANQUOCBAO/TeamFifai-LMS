# Luồng demo tuần 13 qua API trên bản deploy

- Ngày chạy: 15/12/2026. Server: `https://teamfifai-lms-api.onrender.com`, code commit `0d7e1ff`.
- Dữ liệu: `seed:all` nạp cùng ngày. Tài khoản demo THU_THU, ADMIN, BAN_DOC (BD0001).
- Cách chạy: script Node gọi thẳng API, không qua giao diện app. Số đầu dòng là bước trong kịch bản; `+` là ca kiểm thêm.
- Dùng nhan đề "Quê nội" để giữ nguyên cặp demo chính (`week13` trong `contracts/demo-ids.json`).

| Kết quả | Ca | Thực tế |
|---|---|---|
| Đạt | 0 khong token | 401 |
| Đạt | 0 BAN_DOC goi API quan tri | 403 |
| Đạt | 1 thu thu cho BD0001 muon BS0001 | 201 phieu 5bf529bc-7bc0-4c66-9f54-dbccebcd255b |
| Đạt | 2 ban doc thay phieu | han 2026-12-29T08:03:36Z |
| Đạt | 3 chi tiet sach het ban, co vi tri ke | ranh 0, ke A1-03,A1-03 |
| Đạt | 3 dat khi con ban ranh bi chan | 409 SACH_CON_BAN_RANH |
| Đạt | 3 dat truoc, vi tri 1 | luot 91e8b897-766f-40d4-9b29-858b9a0f5731 |
| Đạt | 6 ban doc huy duoc |  |
| Đạt | 3 dat lai sau khi huy | luot 6caa6720-d4f3-48f9-8840-05b7abd832ab |
| Đạt | 7 phat khi chua toi luot bi chan | DAT_TRUOC_CHUA_GIU |
| Đạt | 4 nhan tra qua han, phat bac thang | 12 ngay = 37000; 3ng=6000 + 7ng=21000 + 2ng=10000; phat 7cc6c1d4-d9a2-4821-9d68-c198734d6e31 |
| Đạt | 5 giu ban cho BD0001 | {"datTruocId":"6caa6720-d4f3-48f9-8840-05b7abd832ab","banDocId":"20000000-0000-4000-8000-000000000001","maThe":"BD0001","hoTen":"Bạn đọc Demo","giuDenLuc":"2026-12-17T08:03:50Z"} |
| Đạt | 6 ban doc thay Dang giu, 48 gio | giu den 2026-12-17T08:03:50Z (48.00 gio), ban BS0006 |
| Đạt | 7 phat sach, luot DA_NHAN | phieu 43196cf1-e1df-4e0f-8016-f99a4913c6de |
| Đạt | + ban doc gia han 7 ngay | 2027-01-05T08:03:58Z |
| Đạt | + gia han lan 2 bi chan | GIA_HAN_KHONG_DUOC |
| Đạt | + thu phat |  |
| Đạt | + thu lai bi chan | PHAT_DA_THU |
| Đạt | 8 bao cao sach-hot | [{"sachId":"30000000-0000-4000-8000-000000000003","nhanDe":"Quê nội","tacGia":"Võ Quảng","soLuotMuon":3},{"sachId":"3a000000-0000-4000-8000-000000000054","nhanDe":"Văn họ |
| Đạt | 8 bao cao qua-han | {"tongPhieu":124,"soQuaHan":27,"tyLeQuaHan":0.2177,"soDangMuon":73,"dsQuaHan":[{"phieuMuonId":"7a000000-0000-4000-8000-000000000068","nhanDe":"Quản lý thời gian — Câu hỏi |
| Đạt | 8 bao cao tien-phat | {"tongPhat":759000,"daThu":552000,"chuaThu":207000,"soPhat":43,"theoThang":[{"thang":"2026-11","soTien":514000},{"thang":"2026-12","soTien":245000}]} |
| Đạt | 8 bao cao chua-muon | [{"sachId":"30000000-0000-4000-8000-000000000005","nhanDe":"Hoàng tử bé","tacGia":"Antoine de Saint-Exupéry","soBan":2}] total=102 |
| Đạt | don dep: tra BS0001 | 5bf529bc-7bc0-4c66-9f54-dbccebcd255b |
| Đạt | don dep: tra sach 003 | 43196cf1-e1df-4e0f-8016-f99a4913c6de |
| Đạt | don dep: BD0001 khong con phieu mo |  |
| Đạt | sach demo 296 con nguyen | |  |

Dữ liệu để lại: phiếu quá hạn của BD0006 đã trả và đã thu 37.000đ; hai phiếu thử của BD0001 đã trả; một lượt đặt trước đã hủy.

Ca hết 48 giờ (job chuyển `HET_HAN`, nhường người kế) kiểm bằng test tự động số 14 trên PostgreSQL cục bộ, chưa chạy trên bản deploy.
