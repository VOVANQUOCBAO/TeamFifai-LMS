package com.teamfifai.libraryadmin.data.dto;

/** Lượt đặt trước theo nhan đề (contracts v1.1.0 · Reservation). */
public class ReservationDto {
    public String id;
    public String sachId;
    public String nhanDe;
    public String tacGia;
    public String banDocId;
    public String maThe;
    public String hoTen;
    /** Vị trí trong hàng đợi (1 = đầu); 0 khi không còn DANG_CHO */
    public int thuTu;
    /** DANG_CHO | DANG_GIU | DA_NHAN | HET_HAN | DA_HUY */
    public String trangThai;
    public String datLuc;
    /** Có từ khi được giữ bản */
    public String giuDenLuc;
    public String banSachId;
    public String maCaBiet;
    public String viTriKe;
    public boolean coTheHuy;

    public boolean isHeld() {
        return "DANG_GIU".equals(trangThai);
    }

    public boolean isWaiting() {
        return "DANG_CHO".equals(trangThai);
    }
}
