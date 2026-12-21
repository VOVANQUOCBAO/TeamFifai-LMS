# Kịch bản demo tuần 15 (khoảng 7 phút)

## Mở lên trước giờ demo

1. Trước 3 phút: mở https://teamfifai-lms-api.onrender.com/health, chờ hiện `"database":"ok"`. Nếu báo lỗi 500: vào Supabase bấm **Resume project**.
2. Mở máy ảo `TeamFifaiTest` (Android Studio → Device Manager → ▶) hoặc dùng điện thoại đã cài hai APK `TeamFifai-Admin.apk`, `TeamFifai-Client.apk`.
3. App Admin: đăng nhập tài khoản **admin**. App Client: đăng nhập tài khoản **bandoc**, bấm Allow khi hỏi thông báo. Tài khoản và mật khẩu ghi trong README.

## Thao tác và lời nói

| # | Làm | Nói |
|---|---|---|
| 1 | Mở link `/health` | "Hệ thống gồm app Admin viết Java, app bạn đọc viết Flutter, dùng chung một API Node.js trên Render và một CSDL PostgreSQL trên Supabase." |
| 2 | Admin: chỉ trang chủ | "Admin và thủ thư thấy chức năng khác nhau. Quyền được chặn ở máy chủ, gọi sai vai trò sẽ nhận lỗi 403." |
| 3 | Admin → **Quản lý sách** → **Thêm sách**. Bấm Lưu khi để trống, rồi nhập `Demo Flutter`, tác giả, phân loại → Lưu | "Form báo lỗi đúng từng ô. Xoay màn hình cũng không mất dữ liệu." |
| 4 | Tìm `Demo Flutter` → **Bản sách** → **Thêm bản**: mã `BS0701`, kệ `D1-01` → Lưu | "Chúng em tách nhan đề và bản sách. Mượn là mượn một bản cụ thể theo mã cá biệt." |
| 5 | Client: tìm `Demo Flutter` | "Admin vừa thêm thì bạn đọc thấy ngay, vì hai app dùng chung một CSDL." |
| 6 | Admin → **Sách · Cho mượn** → `Demo Flutter` → chọn bản, tìm `BD0001` → **Cho mượn**. Client → **Đang mượn**, bấm Tải lại | "Máy chủ kiểm tra thẻ còn hạn, không bị khóa, không nợ phạt, chưa quá giới hạn. Tất cả nằm trong một transaction nên hai người không mượn trùng một bản." |
| 7 | Client: tìm `di sản`, mở **Tra cứu di sản — Nhập môn** → **Đặt trước** | "Sách hết thì đặt trước theo nhan đề, app cho biết đang đứng thứ mấy." |
| 8 | Admin → **Phiếu mượn · Nhận trả** → tìm `BS0316` → mở phiếu → **Nhận trả** → **Xác nhận nhận trả** | "Phạt bậc thang: ngày 1–3 là 2.000đ, ngày 4–10 là 3.000đ, từ ngày 11 là 5.000đ mỗi ngày. Bản vừa trả được giữ 48 giờ cho người đầu hàng đợi." |
| 9 | Client → **Đặt trước** → Tải lại | "Bạn đọc thấy sách đã sẵn sàng và thời gian giữ còn lại." |
| 10 | Admin → **Thu phạt**, rồi **Báo cáo** | "Thu phạt xong là nợ giảm. Báo cáo có sách mượn nhiều, tỷ lệ quá hạn, tiền phạt và sách chưa ai mượn." |

Bước 4, 7, 8 chỉ làm được **một lần** trên dữ liệu thật. Đừng chạy thử đúng các bước này trước giờ demo; nếu lỡ chạy thử thì đổi `BS0701` thành `BS0702`, và ở bước 8 chọn phiếu khác trong bộ lọc **Quá hạn**.

## Câu hay bị hỏi

- **Vì sao không mượn trùng?** Máy chủ khóa dòng bằng `SELECT ... FOR UPDATE` trong transaction, cộng thêm unique index: mỗi bản chỉ có một phiếu đang mở.
- **Chống SQL injection thế nào?** Mọi truy vấn dùng tham số `$1, $2`, không nối chuỗi người dùng nhập.
- **Mật khẩu lưu ra sao?** Băm bằng bcrypt, API không bao giờ trả về. Đăng nhập trả JWT hạn 24 giờ.
- **Hết 48 giờ không ai lấy thì sao?** Job chuyển lượt đó sang hết hạn rồi giữ cho người kế tiếp.
- **Xóa sách đang có lịch sử?** Máy chủ trả 409 vì khóa ngoại bảo vệ lịch sử mượn.
