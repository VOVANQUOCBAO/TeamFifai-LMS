# Database contract v1.1.0

1.1.0 (tuần 13) không đổi bảng/cột của 1.0.0; chỉ chốt cách nghiệp vụ lưu thông dùng các bảng đã có (mục 4, 6–10) và bộ seed cuối kỳ.

Người 1 triển khai toàn bộ schema này trước khi bàn giao. Người 2 dùng trực tiếp để làm nghiệp vụ, không phải chờ bổ sung các bảng chính. Mọi bảng dùng id UUID PRIMARY KEY; FK thật; timestamp nghiệp vụ là TIMESTAMPTZ. Các cột không ghi nullable mặc định NOT NULL; mặc định ID mới do DB/backend tạo, không dùng UUID cố định của seed cho dữ liệu mới.

## 1. nguoi_dung

id UUID; email TEXT UNIQUE (chuẩn hóa trim + lowercase trước ghi/tìm); mat_khau_hash TEXT; ho_ten TEXT; vai_tro TEXT CHECK trong ADMIN/THU_THU/BAN_DOC; trang_thai TEXT CHECK trong HOAT_DONG/KHOA.

JWT sub tham chiếu id bảng này. Backend sau xác thực đặt req.nguoiDung.id và req.nguoiDung.vaiTro. Token thiếu/hết hạn/sai chữ ký bị 401; tài khoản khóa bị chặn. Không có API cho người dùng công khai tự nâng vai trò.

## 2. phan_loai

id UUID; ma TEXT UNIQUE; ten TEXT.

## 3. sach

id UUID; nhan_de TEXT; tac_gia TEXT; nxb TEXT nullable; nam_xb INTEGER nullable CHECK 0..9999 khi có; isbn TEXT UNIQUE nullable; phan_loai_id UUID FK phan_loai; anh_bia TEXT nullable.

Không lưu tổng số bản rảnh làm con số nhập tay. API tính từ ban_sach: trang_thai=RANH và tinh_trang=TOT. Tìm kiếm theo nhan đề/tác giả; lọc phan_loai_id.

## 4. ban_sach

id UUID; sach_id UUID FK sach; ma_ca_biet TEXT UNIQUE; vi_tri_ke TEXT; tinh_trang TEXT CHECK TOT/HONG/MAT; trang_thai TEXT CHECK RANH/DANG_MUON/GIU_CHO/HONG.

Chỉ cho mượn khi tinh_trang=TOT và trang_thai=RANH (phát sách đặt trước thì nhận đúng bản GIU_CHO của lượt đó). Đổi trạng thái lưu thông do service loans/reservations của người 2 sở hữu; API danh mục không tùy tiện ghi đè bản đang mượn.

Vòng đời: RANH → DANG_MUON (mượn) → RANH (trả, tinh_trang TOT) → GIU_CHO (có người chờ nhan đề) → DANG_MUON (phát sách) hoặc RANH (hết 48 giờ/hủy, không còn ai chờ). Trả với tinh_trang HONG/MAT → trang_thai HONG, không giữ cho ai.

## 5. ban_doc

id UUID; nguoi_dung_id UUID UNIQUE FK nguoi_dung; ma_the TEXT UNIQUE; ho_ten TEXT; lop_khoa TEXT; han_the DATE; trang_thai TEXT CHECK BINH_THUONG/KHOA; gioi_han_muon INTEGER CHECK >0, mặc định demo 3.

han_the còn hạn nếu >= ngày hiện tại tại Asia/Ho_Chi_Minh. Số phiếu đang mở là số phieu_muon có trang_thai=DANG_MUON và tra_luc IS NULL. Không xóa người dùng/bạn đọc nếu đang được lịch sử tham chiếu.

## 6. phieu_muon

id UUID; ban_doc_id UUID FK ban_doc; ban_sach_id UUID FK ban_sach; muon_luc TIMESTAMPTZ; han_tra TIMESTAMPTZ; tra_luc TIMESTAMPTZ nullable; so_lan_gia_han INTEGER >=0 mặc định 0; trang_thai TEXT CHECK DANG_MUON/DA_TRA.

CHECK han_tra > muon_luc. DANG_MUON đi với tra_luc IS NULL, DA_TRA đi với tra_luc IS NOT NULL; tra_luc không trước muon_luc. Tạo partial UNIQUE index trên ban_sach_id WHERE trang_thai='DANG_MUON' AND tra_luc IS NULL, để không có hai phiếu đang mở cùng một bản.

Tạo index cho ban_doc_id/trang_thai và han_tra. Mọi transaction lưu thông khóa theo một thứ tự chung: sach → ban_doc → dat_truoc → phieu_muon → ban_sach (cho mượn: ban_doc rồi ban_sach); mọi truy vấn transaction dùng cùng client. Vi phạm UNIQUE do cạnh tranh được ánh xạ thành 409, không trả raw SQL.

## 7. bieu_phat

id UUID; so_ngay_tu INTEGER >=1; so_ngay_den INTEGER nullable, nếu có phải >= so_ngay_tu; tien_moi_ngay INTEGER >=0.

Tuần 13 seed 3 bậc (policies.fineTiers): ngày 1–3: 2.000đ/ngày; ngày 4–10: 3.000đ/ngày; từ ngày 11: 5.000đ/ngày. Tính LŨY TIẾN: mỗi ngày quá hạn lấy đơn giá của bậc chứa ngày đó (4 ngày = 9.000đ, 10 ngày = 27.000đ, 12 ngày = 37.000đ). Backend đọc bảng này lúc tính, một hàm duy nhất `backend/src/modules/fines/tinh-phat.js`; đổi biểu phạt = sửa bảng, không sửa code.

## 8. phat

id UUID; phieu_muon_id UUID UNIQUE FK phieu_muon; so_ngay_qua_han INTEGER >=0; so_tien INTEGER >=0; da_thu BOOLEAN mặc định false; thu_luc TIMESTAMPTZ nullable.

Dư nợ là SUM(so_tien) của các hàng da_thu=false theo phieu_muon.ban_doc_id. API bạn đọc trả giá trị 0 nếu không có nợ. Khoản đã thu không tính vào dư nợ.

Hàng phat được tạo trong transaction trả sách khi so_ngay_qua_han > 0 (policies.overdueDayRule: chênh lệch ngày lịch Việt Nam giữa tra_luc và han_tra). Thu phạt: da_thu=true, thu_luc=now(); thu lần hai → 409 PHAT_DA_THU.

## 9. dat_truoc

id UUID; sach_id UUID FK sach; ban_doc_id UUID FK ban_doc; ban_sach_id UUID nullable FK ban_sach; dat_luc TIMESTAMPTZ; trang_thai TEXT CHECK DANG_CHO/DANG_GIU/DA_NHAN/DA_HUY/HET_HAN; giu_den_luc TIMESTAMPTZ nullable.

DANG_GIU cần ban_sach_id và giu_den_luc. Chỉ bản của nhan đề tương ứng được giữ.

Vòng đời: DANG_CHO → DANG_GIU (có bản TOT về RANH: giu_den_luc = lúc giữ + 48 giờ) → DA_NHAN (phát sách) hoặc HET_HAN (quá giu_den_luc; job/lần đọc kế tiếp dọn, bản nhường người kế). DANG_CHO/DANG_GIU → DA_HUY (bạn đọc hoặc thủ thư hủy). Mỗi bạn đọc tối đa 1 lượt còn hiệu lực (DANG_CHO/DANG_GIU) trên một nhan đề; chỉ được đặt khi nhan đề không còn bản RANH + TOT. dat_luc dùng clock_timestamp() để hai lượt đặt đồng thời có thứ tự đúng thứ tự lấy khóa. Vị trí hàng đợi là giá trị tính từ các lượt DANG_CHO theo dat_luc rồi id, không là cột thu_tu cập nhật thủ công. Đây là lựa chọn thiết kế rõ ràng của nhóm cho gợi ý bảng trong đề.

## 10. nhat_ky_thu_vien

id UUID; loai_su_kien TEXT; ban_doc_id UUID nullable FK ban_doc; ban_sach_id UUID nullable FK ban_sach; phieu_muon_id UUID nullable FK phieu_muon; thoi_diem TIMESTAMPTZ; nguoi_thuc_hien UUID FK nguoi_dung.

loai_su_kien: CHO_MUON, TRA_SACH, GIA_HAN, DAT_TRUOC, GIU_CHO_DAT_TRUOC, HUY_DAT_TRUOC, PHAT_SACH_DAT_TRUOC, HET_HAN_GIU_CHO, THU_PHAT. Ghi nhật ký trong cùng transaction với nghiệp vụ, không ghi thành công trước khi nghiệp vụ có thể commit. Việc do job hệ thống làm (hết giữ, giữ cho người kế) ghi nguoi_thuc_hien = ADMIN hoạt động đầu tiên.

## Seed và ranh giới

Tối thiểu cho bộ demo tuần 11: 20 nhan đề, 40 bản, 10 bạn đọc. Bộ cuối kỳ (`npm run db:seed:all`): 300 nhan đề, 700 bản, 200 bạn đọc, 400 phiếu (70 đang mượn, 15 quá hạn), 90 khoản phạt, 40 lượt đặt; nhan đề kịch bản demo tuần 13 ở demo-ids.json → week13. Giữ ID/tài khoản trong demo-ids.json. Bạn đọc đầu tiên có thẻ còn hạn, không nợ, chưa có phiếu đang mở; bản BS0001 RANH. BS0002 cùng nhan đề đang được người thứ hai mượn. Chuẩn bị người thẻ hết hạn, khóa, nợ phạt và người sát giới hạn để kiểm thử.

Seed hạn thẻ và phiếu demo theo ngày chạy, không phụ thuộc ngày trong JSON fixture. Fixture chỉ phục vụ hình dạng dữ liệu và giao diện. Mật khẩu fixture là tài khoản demo do người 1 tạo, không phải bí mật hệ thống thật.

Người 1 cung cấp schema.sql + seed.sql và migration khởi đầu có thể dựng lại DB trống; không được tự động xóa DB đang dùng khi backend khởi động. Người 2 thêm migration nếu cần chỉnh index/ràng buộc, giữ tương thích API/ID cũ.
