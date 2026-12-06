package com.teamfifai.libraryadmin.data.dto;

/**
 * Loan / StaffLoan theo contracts v1.1.0. Ba trường cuối (maThe, hoTen, viTriKe) chỉ có
 * trong phản hồi cho thủ thư (GET /phieu-muon, PATCH .../tra); phản hồi khác để null.
 */
public class LoanDto {
    public String id;
    public String banDocId;
    public String banSachId;
    /** Nhan đề của bản; dùng mở hàng đợi GET /dat-truoc?sachId= */
    public String sachId;
    public String nhanDe;
    public String maCaBiet;
    /** UTC ISO 8601 */
    public String muonLuc;
    /** UTC ISO 8601 */
    public String hanTra;
    /** UTC ISO 8601, null khi đang mượn */
    public String traLuc;
    public int soLanGiaHan;
    /** Theo ngày lịch Việt Nam (policies.overdueDayRule), backend tính */
    public int soNgayQuaHan;
    /** Đã trả: khoản phạt đã ghi. Đang mượn: tạm tính tới hôm nay. VNĐ */
    public long tienPhat;
    /** DANG_MUON | DA_TRA */
    public String trangThai;
    public String maThe;
    public String hoTen;
    public String viTriKe;

    public boolean isOpen() {
        return "DANG_MUON".equals(trangThai);
    }

    public boolean isOverdue() {
        return isOpen() && soNgayQuaHan > 0;
    }

    /** Điều kiện app biết trước; backend vẫn kiểm lại (đặt trước, hạn thẻ) và trả 409 nếu không được. */
    public boolean mayRenew(int maxRenewals) {
        return isOpen() && soNgayQuaHan == 0 && soLanGiaHan < maxRenewals;
    }

    public String readerLabel() {
        if (maThe == null) return hoTen == null ? "" : hoTen;
        return hoTen == null ? maThe : maThe + " · " + hoTen;
    }
}
