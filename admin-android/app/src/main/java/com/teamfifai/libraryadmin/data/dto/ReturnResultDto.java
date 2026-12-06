package com.teamfifai.libraryadmin.data.dto;

import java.util.List;

/** Phản hồi PATCH /phieu-muon/{id}/tra: phiếu sau khi trả, khoản phạt (nếu trễ), lượt được giữ (nếu có). */
public class ReturnResultDto {
    public LoanDto phieu;
    /** null khi trả đúng hạn */
    public Fine phat;
    /** null khi không ai chờ nhan đề hoặc bản không TOT */
    public Hold giuCho;

    public static class Fine {
        public String id;
        public int soNgayQuaHan;
        public long soTien;
        public boolean daThu;
        public String thuLuc;
        /** Từng bậc của biểu phạt; tổng tien = soTien */
        public List<Tier> chiTiet;
    }

    public static class Tier {
        public int tu;
        public int den;
        public int soNgay;
        public long tien;
    }

    public static class Hold {
        public String datTruocId;
        public String banDocId;
        public String maThe;
        public String hoTen;
        /** UTC ISO 8601 = lúc trả + 48 giờ */
        public String giuDenLuc;
    }
}
