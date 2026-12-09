package com.teamfifai.libraryadmin.data.repository.mock;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import com.teamfifai.libraryadmin.data.dto.FineDto;
import com.teamfifai.libraryadmin.data.dto.IssueResultDto;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.ReservationDto;
import com.teamfifai.libraryadmin.data.dto.ReturnResultDto;
import com.teamfifai.libraryadmin.util.Formatters;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/** Chế độ DEMO phải chạy cùng luật với backend: phạt theo ngày lịch VN, giữ 48 giờ, nhường lượt, 409. */
public class MockCirculationTest {
    private static final String SACH = "sach-1";
    private Date now;
    private MockCirculation circulation;

    @Before
    public void setUp() {
        // 10:00 giờ VN ngày 13/12; hạn trả 17:00 giờ VN ngày 01/12 → quá hạn 12 ngày lịch.
        now = Formatters.parseUtc("2026-12-13T03:00:00Z");
        List<LoanDto> loans = new ArrayList<>();
        loans.add(loan("p-qua-han", "bd-1", "2026-12-01T10:00:00Z"));
        loans.add(loan("p-dung-han", "bd-2", "2026-12-20T03:00:00Z"));
        List<ReservationDto> queue = new ArrayList<>();
        queue.add(reservation("d-1", "bd-3", "2026-12-02T01:00:00Z"));
        queue.add(reservation("d-2", "bd-4", "2026-12-03T01:00:00Z"));
        circulation = new MockCirculation(loans, queue, Collections.<FineDto>emptyList(), () -> now);
    }

    @Test
    public void traTreTinhPhatBacThangVaGiuBanChoNguoiDauHang() throws Exception {
        assertEquals(1, circulation.loans("QUA_HAN", null).size());
        ReturnResultDto result = circulation.returnLoan("p-qua-han", "TOT");
        assertEquals(12, result.phat.soNgayQuaHan);
        assertEquals(37000, result.phat.soTien);
        assertEquals(3, result.phat.chiTiet.size());
        assertNotNull(result.giuCho);
        assertEquals("d-1", result.giuCho.datTruocId);
        assertEquals("2026-12-15T03:00:00Z", result.giuCho.giuDenLuc);
        assertEquals(1, circulation.fines(false, null).size());
        assertEquals(0, circulation.loans("QUA_HAN", null).size());
    }

    @Test
    public void banHongKhongGiuChoNguoiDatTruoc() throws Exception {
        ReturnResultDto result = circulation.returnLoan("p-qua-han", "HONG");
        assertNull(result.giuCho);
        assertEquals("DANG_CHO", circulation.reservations(SACH, null).get(0).trangThai);
    }

    @Test
    public void traLanHaiBiTuChoi() throws Exception {
        circulation.returnLoan("p-dung-han", "TOT");
        expectFailure("PHIEU_DA_TRA", () -> circulation.returnLoan("p-dung-han", "TOT"));
    }

    @Test
    public void khongGiaHanKhiQuaHanHoacCoNguoiDat() {
        expectFailure("GIA_HAN_KHONG_DUOC", () -> circulation.renew("p-qua-han"));
        expectFailure("GIA_HAN_KHONG_DUOC", () -> circulation.renew("p-dung-han"));
    }

    @Test
    public void huyLuotDangGiuThiNguoiKeTiepDuocGiu() throws Exception {
        circulation.returnLoan("p-qua-han", "TOT");
        expectFailure("DAT_TRUOC_CHUA_GIU", () -> circulation.issue("d-2"));
        circulation.cancel("d-1");
        List<ReservationDto> active = circulation.reservations(SACH, null);
        assertEquals(1, active.size());
        assertEquals("d-2", active.get(0).id);
        assertEquals("DANG_GIU", active.get(0).trangThai);

        IssueResultDto issued = circulation.issue("d-2");
        assertEquals("bd-4", issued.phieuMuon.banDocId);
        assertEquals("2026-12-27T03:00:00Z", issued.phieuMuon.hanTra); // 336 giờ
        assertEquals("DA_NHAN", issued.datTruoc.trangThai);
    }

    @Test
    public void luotGiuQua48GioThanhHetHan() throws Exception {
        circulation.returnLoan("p-qua-han", "TOT");
        now = new Date(now.getTime() + 48 * 3_600_000L);
        List<ReservationDto> active = circulation.reservations(SACH, null);
        assertEquals("d-2", active.get(0).id);
        assertEquals("DANG_GIU", active.get(0).trangThai);
        expectFailure("DAT_TRUOC_HET_HAN", () -> circulation.issue("d-1"));
    }

    @Test
    public void thuPhatHaiLanBiTuChoi() throws Exception {
        circulation.returnLoan("p-qua-han", "TOT");
        String id = circulation.fines(false, null).get(0).id;
        FineDto paid = circulation.collect(id);
        assertEquals("2026-12-13T03:00:00Z", paid.thuLuc);
        expectFailure("PHAT_DA_THU", () -> circulation.collect(id));
    }

    private interface Call {
        void run() throws MockCirculation.Failure;
    }

    private static void expectFailure(String code, Call call) {
        try {
            call.run();
            fail("Phải bị từ chối với " + code);
        } catch (MockCirculation.Failure e) {
            assertEquals(code, e.code);
            assertEquals(409, e.status);
        }
    }

    private static LoanDto loan(String id, String banDocId, String hanTra) {
        LoanDto l = new LoanDto();
        l.id = id;
        l.banDocId = banDocId;
        l.banSachId = "ban-" + id;
        l.sachId = SACH;
        l.nhanDe = "Nhan đề thử";
        l.maCaBiet = "BS-" + id;
        l.muonLuc = "2026-11-17T10:00:00Z";
        l.hanTra = hanTra;
        l.trangThai = "DANG_MUON";
        l.maThe = "MT-" + banDocId;
        l.hoTen = "Bạn đọc " + banDocId;
        return l;
    }

    private static ReservationDto reservation(String id, String banDocId, String datLuc) {
        ReservationDto r = new ReservationDto();
        r.id = id;
        r.sachId = SACH;
        r.nhanDe = "Nhan đề thử";
        r.banDocId = banDocId;
        r.maThe = "MT-" + banDocId;
        r.hoTen = "Bạn đọc " + banDocId;
        r.trangThai = "DANG_CHO";
        r.datLuc = datLuc;
        r.coTheHuy = true;
        return r;
    }
}
