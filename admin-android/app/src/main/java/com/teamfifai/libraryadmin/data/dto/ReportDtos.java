package com.teamfifai.libraryadmin.data.dto;

import java.util.List;

/** Bốn báo cáo của người 1 (GET /bao-cao/*), contracts v1.1.0. */
public final class ReportDtos {
    private ReportDtos() {}

    /** Một dòng của /bao-cao/sach-hot ({data: [...]}, không có meta). */
    public static class HotBook {
        public String sachId;
        public String nhanDe;
        public String tacGia;
        public int soLuotMuon;
    }

    public static class Overdue {
        public int tongPhieu;
        public int soQuaHan;
        /** 0..1 */
        public double tyLeQuaHan;
        public int soDangMuon;
        public List<OverdueItem> dsQuaHan;
    }

    public static class OverdueItem {
        public String phieuMuonId;
        public String nhanDe;
        public String maThe;
        public String hoTen;
        public String hanTra;
        public int soNgayQuaHan;
        public long tienPhatDuKien;
    }

    /** Một dòng của /bao-cao/chua-muon (có meta). */
    public static class Unborrowed {
        public String sachId;
        public String nhanDe;
        public String tacGia;
        public int soBan;
    }

    public static class Fines {
        public long tongPhat;
        public long daThu;
        public long chuaThu;
        public int soPhat;
        public List<Month> theoThang;
    }

    public static class Month {
        /** yyyy-MM */
        public String thang;
        public long soTien;
    }
}
