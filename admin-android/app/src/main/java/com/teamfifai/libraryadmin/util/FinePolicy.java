package com.teamfifai.libraryadmin.util;

import com.teamfifai.libraryadmin.data.dto.ReturnResultDto;

import java.util.ArrayList;
import java.util.List;

/**
 * Bản sao chỉ-đọc của contracts/policies.json v1.1.0 (gia hạn, giữ chỗ, biểu phạt bậc thang).
 * Live luôn dùng số tiền backend trả về; lớp này chỉ dùng cho chế độ DEMO và để viết câu giải thích.
 */
public final class FinePolicy {
    public static final int MAX_RENEWALS = 1;
    public static final int RENEW_EXTRA_DAYS = 7;
    public static final int HOLD_HOURS = 48;
    public static final int LOAN_DURATION_HOURS = 336;

    /** {từ ngày, đến ngày (0 = không giới hạn), đơn giá/ngày} */
    private static final int[][] TIERS = {{1, 3, 2000}, {4, 10, 3000}, {11, 0, 5000}};

    private FinePolicy() {}

    /** Phạt lũy tiến: mỗi ngày quá hạn lấy đơn giá của bậc chứa ngày đó. */
    public static List<ReturnResultDto.Tier> breakdown(int days) {
        List<ReturnResultDto.Tier> result = new ArrayList<>();
        for (int[] tier : TIERS) {
            int from = tier[0];
            int to = tier[1] == 0 ? Integer.MAX_VALUE : tier[1];
            if (days < from) break;
            int end = Math.min(days, to);
            ReturnResultDto.Tier t = new ReturnResultDto.Tier();
            t.tu = from;
            t.den = end;
            t.soNgay = end - from + 1;
            t.tien = (long) t.soNgay * tier[2];
            result.add(t);
        }
        return result;
    }

    public static long amount(int days) {
        long total = 0;
        for (ReturnResultDto.Tier t : breakdown(days)) total += t.tien;
        return total;
    }

    /** Bảng biểu phạt để hiện trên màn (nguồn: policies.json v1.1.0, chưa có API GET /bieu-phat). */
    public static String tableText() {
        StringBuilder text = new StringBuilder();
        for (int[] tier : TIERS) {
            if (text.length() > 0) text.append("\n");
            text.append(tier[1] == 0 ? "Từ ngày " + tier[0] : "Ngày " + tier[0] + "–" + tier[1])
                .append(": ").append(Formatters.number(tier[2])).append(" đ/ngày");
        }
        return text.toString();
    }

    /** "12 ngày: 3 × 2.000 + 7 × 3.000 + 2 × 5.000 = 37.000 đ" từ chi tiết bậc backend trả về. */
    public static String explain(int days, List<ReturnResultDto.Tier> tiers, long total) {
        if (days <= 0 || tiers == null || tiers.isEmpty()) return "Trả đúng hạn: không phạt.";
        StringBuilder text = new StringBuilder().append(days).append(" ngày: ");
        for (int i = 0; i < tiers.size(); i++) {
            ReturnResultDto.Tier t = tiers.get(i);
            if (i > 0) text.append(" + ");
            long unit = t.soNgay == 0 ? 0 : t.tien / t.soNgay;
            text.append(t.soNgay).append(" × ").append(Formatters.number(unit));
        }
        return text.append(" = ").append(Formatters.vnd(total)).toString();
    }
}
