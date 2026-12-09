package com.teamfifai.libraryadmin.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Biểu phạt bậc thang phải khớp contracts/policies.json v1.1.0 (fineExamples) và backend. */
public class FinePolicyTest {
    @Test
    public void tienPhatTheoBacKhopViDuTrongHopDong() {
        assertEquals(0, FinePolicy.amount(0));
        assertEquals(2000, FinePolicy.amount(1));
        assertEquals(6000, FinePolicy.amount(3));
        assertEquals(9000, FinePolicy.amount(4));
        assertEquals(27000, FinePolicy.amount(10));
        assertEquals(32000, FinePolicy.amount(11));
        assertEquals(37000, FinePolicy.amount(12));
    }

    @Test
    public void cauGiaiThichMotDong() {
        assertEquals("12 ngày: 3 × 2.000 + 7 × 3.000 + 2 × 5.000 = 37.000 đ",
            FinePolicy.explain(12, FinePolicy.breakdown(12), 37000));
        assertEquals("4 ngày: 3 × 2.000 + 1 × 3.000 = 9.000 đ",
            FinePolicy.explain(4, FinePolicy.breakdown(4), 9000));
        assertEquals("Trả đúng hạn: không phạt.", FinePolicy.explain(0, FinePolicy.breakdown(0), 0));
    }

    @Test
    public void bangBieuPhatBaBac() {
        assertEquals("Ngày 1–3: 2.000 đ/ngày\nNgày 4–10: 3.000 đ/ngày\nTừ ngày 11: 5.000 đ/ngày",
            FinePolicy.tableText());
    }
}
