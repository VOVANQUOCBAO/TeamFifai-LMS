package com.teamfifai.libraryadmin.data.repository.mock;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.data.dto.FineDto;
import com.teamfifai.libraryadmin.data.dto.IssueResultDto;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.ReservationDto;
import com.teamfifai.libraryadmin.data.dto.ReturnResultDto;
import com.teamfifai.libraryadmin.util.FinePolicy;
import com.teamfifai.libraryadmin.util.Formatters;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Lưu thông của chế độ DEMO: giữ phiếu, lượt đặt, khoản phạt trong bộ nhớ và áp đúng luật của
 * backend (contracts/policies.json v1.1.0): phạt lũy tiến theo ngày lịch Việt Nam, trả bản TOT thì
 * giữ 48 giờ cho người đầu hàng đợi, hủy lượt đang giữ thì nhường ngay người kế tiếp, phát sách
 * kiểm nợ phạt. Không phụ thuộc Android để kiểm thử bằng JUnit. Live không dùng lớp này.
 */
final class MockCirculation {
    /** Lỗi nghiệp vụ mô phỏng phản hồi {error:{code,message}} của backend. */
    static final class Failure extends Exception {
        final int status;
        final String code;

        Failure(int status, String code, String message) {
            super(message);
            this.status = status;
            this.code = code;
        }
    }

    interface Clock {
        Date now();
    }

    private static final long HOUR = 3_600_000L;

    private final List<LoanDto> loans;
    private final List<ReservationDto> reservations;
    private final List<FineDto> fines;
    private final Clock clock;
    private final Gson gson = new Gson();

    MockCirculation(List<LoanDto> loans, List<ReservationDto> reservations, List<FineDto> fines, Clock clock) {
        this.loans = new ArrayList<>(loans);
        this.reservations = new ArrayList<>(reservations);
        this.fines = new ArrayList<>(fines);
        this.clock = clock;
        for (LoanDto loan : this.loans) refreshOpenLoan(loan);
        renumber();
    }

    // ---- Phiếu mượn ----

    List<LoanDto> loans(String trangThai, String keyword) {
        for (LoanDto loan : loans) refreshOpenLoan(loan);
        List<LoanDto> result = new ArrayList<>();
        for (LoanDto loan : loans) {
            boolean status = trangThai == null
                || ("DANG_MUON".equals(trangThai) && loan.isOpen())
                || ("QUA_HAN".equals(trangThai) && loan.isOverdue())
                || ("DA_TRA".equals(trangThai) && !loan.isOpen());
            if (status && matches(keyword, loan.maThe, loan.hoTen, loan.maCaBiet, loan.nhanDe)) result.add(copy(loan));
        }
        // Phiếu mở theo hạn trả sớm nhất, rồi phiếu đã trả mới nhất (như GET /phieu-muon).
        result.sort(Comparator.<LoanDto, Boolean>comparing(l -> !l.isOpen())
            .thenComparing(l -> l.isOpen() ? l.hanTra : invert(l.traLuc)));
        return result;
    }

    void addLoan(LoanDto loan) {
        refreshOpenLoan(loan);
        loans.add(0, copy(loan));
    }

    ReturnResultDto returnLoan(String id, String tinhTrang) throws Failure {
        LoanDto loan = findLoan(id);
        if (!loan.isOpen()) throw new Failure(409, "PHIEU_DA_TRA", "Phiếu này đã được trả trước đó.");
        Date now = clock.now();
        int days = overdueDays(loan.hanTra, now);
        loan.traLuc = Formatters.isoUtc(now);
        loan.trangThai = "DA_TRA";
        loan.soNgayQuaHan = days;
        loan.tienPhat = FinePolicy.amount(days);

        ReturnResultDto result = new ReturnResultDto();
        if (days > 0) {
            ReturnResultDto.Fine fine = new ReturnResultDto.Fine();
            fine.id = UUID.randomUUID().toString();
            fine.soNgayQuaHan = days;
            fine.soTien = loan.tienPhat;
            fine.chiTiet = FinePolicy.breakdown(days);
            result.phat = fine;
            fines.add(0, fineOf(loan, fine));
        }
        boolean good = tinhTrang == null || "TOT".equals(tinhTrang);
        if (good) {
            ReservationDto head = headOfQueue(loan.sachId);
            if (head != null) {
                hold(head, loan.banSachId, loan.maCaBiet, loan.viTriKe, now);
                ReturnResultDto.Hold hold = new ReturnResultDto.Hold();
                hold.datTruocId = head.id;
                hold.banDocId = head.banDocId;
                hold.maThe = head.maThe;
                hold.hoTen = head.hoTen;
                hold.giuDenLuc = head.giuDenLuc;
                result.giuCho = hold;
            }
        }
        renumber();
        result.phieu = copy(loan);
        return result;
    }

    LoanDto renew(String id) throws Failure {
        LoanDto loan = findLoan(id);
        refreshOpenLoan(loan);
        if (!loan.isOpen()) throw renewRefused("Phiếu đã được trả, không thể gia hạn.");
        if (loan.soNgayQuaHan > 0) throw renewRefused("Phiếu đã quá hạn, vui lòng trả sách tại thư viện.");
        if (loan.soLanGiaHan >= FinePolicy.MAX_RENEWALS) {
            throw renewRefused("Phiếu đã gia hạn tối đa " + FinePolicy.MAX_RENEWALS + " lần.");
        }
        for (ReservationDto r : reservations) {
            if (r.sachId.equals(loan.sachId) && (r.isWaiting() || r.isHeld())) {
                throw renewRefused("Sách đang có bạn đọc khác đặt trước, không thể gia hạn.");
            }
        }
        Date due = Formatters.parseUtc(loan.hanTra);
        loan.hanTra = Formatters.isoUtc(new Date(due.getTime() + FinePolicy.RENEW_EXTRA_DAYS * 24 * HOUR));
        loan.soLanGiaHan++;
        return copy(loan);
    }

    // ---- Đặt trước ----

    List<ReservationDto> reservations(String sachId, String keyword) {
        expireHolds();
        List<ReservationDto> result = new ArrayList<>();
        for (ReservationDto r : reservations) {
            boolean active = r.isHeld() || r.isWaiting();
            if (active && (sachId == null || sachId.equals(r.sachId))
                && matches(keyword, r.maThe, r.hoTen, r.nhanDe)) {
                result.add(copy(r));
            }
        }
        // DANG_GIU trước, rồi DANG_CHO theo vị trí (như GET /dat-truoc).
        result.sort(Comparator.<ReservationDto, Boolean>comparing(r -> !r.isHeld())
            .thenComparing(r -> r.datLuc).thenComparing(r -> r.id));
        return result;
    }

    IssueResultDto issue(String id) throws Failure {
        expireHolds();
        ReservationDto r = findReservation(id);
        if ("HET_HAN".equals(r.trangThai)) {
            throw new Failure(409, "DAT_TRUOC_HET_HAN", "Lượt giữ sách đã quá 48 giờ và đã hết hạn.");
        }
        if (!r.isHeld() && !r.isWaiting()) throw finished();
        if (r.isWaiting()) {
            throw new Failure(409, "DAT_TRUOC_CHUA_GIU", "Chưa tới lượt: chưa có bản sách nào được giữ cho bạn đọc này.");
        }
        for (FineDto f : fines) {
            if (!f.daThu && r.banDocId.equals(f.banDocId)) {
                throw new Failure(409, "CON_NO_PHAT", "Bạn đọc còn nợ phạt chưa thanh toán.");
            }
        }
        Date now = clock.now();
        LoanDto loan = new LoanDto();
        loan.id = UUID.randomUUID().toString();
        loan.banDocId = r.banDocId;
        loan.banSachId = r.banSachId;
        loan.sachId = r.sachId;
        loan.nhanDe = r.nhanDe;
        loan.maCaBiet = r.maCaBiet;
        loan.muonLuc = Formatters.isoUtc(now);
        loan.hanTra = Formatters.isoUtc(new Date(now.getTime() + FinePolicy.LOAN_DURATION_HOURS * HOUR));
        loan.trangThai = "DANG_MUON";
        loan.maThe = r.maThe;
        loan.hoTen = r.hoTen;
        loan.viTriKe = r.viTriKe;
        loans.add(0, loan);
        r.trangThai = "DA_NHAN";
        r.coTheHuy = false;
        renumber();

        IssueResultDto result = new IssueResultDto();
        result.phieuMuon = copy(loan);
        result.phieuMuon.maThe = null; // phiếu trong phản hồi phát sách là Loan, không phải StaffLoan
        result.phieuMuon.hoTen = null;
        result.phieuMuon.viTriKe = null;
        result.datTruoc = copy(r);
        return result;
    }

    ReservationDto cancel(String id) throws Failure {
        expireHolds();
        ReservationDto r = findReservation(id);
        if (!r.isHeld() && !r.isWaiting()) throw finished();
        boolean wasHeld = r.isHeld();
        r.trangThai = "DA_HUY";
        r.coTheHuy = false;
        if (wasHeld) passToNext(r);
        renumber();
        return copy(r);
    }

    // ---- Phạt ----

    List<FineDto> fines(Boolean daThu, String keyword) {
        List<FineDto> result = new ArrayList<>();
        for (FineDto f : fines) {
            if ((daThu == null || daThu == f.daThu) && matches(keyword, f.maThe, f.hoTen, f.nhanDe)) {
                result.add(copy(f));
            }
        }
        result.sort(Comparator.<FineDto, Boolean>comparing(f -> f.daThu)
            .thenComparing(f -> invert(f.traLuc)));
        return result;
    }

    FineDto collect(String id) throws Failure {
        for (FineDto f : fines) {
            if (!f.id.equals(id)) continue;
            if (f.daThu) throw new Failure(409, "PHAT_DA_THU", "Khoản phạt này đã được thu trước đó.");
            f.daThu = true;
            f.thuLuc = Formatters.isoUtc(clock.now());
            return copy(f);
        }
        throw notFound();
    }

    // ---- Phần dùng chung ----

    /** Phiếu đang mượn: số ngày quá hạn và tiền phạt tạm tính tới hôm nay. */
    private void refreshOpenLoan(LoanDto loan) {
        if (!loan.isOpen()) return;
        loan.soNgayQuaHan = overdueDays(loan.hanTra, clock.now());
        loan.tienPhat = FinePolicy.amount(loan.soNgayQuaHan);
    }

    private static int overdueDays(String hanTra, Date until) {
        Date due = Formatters.parseUtc(hanTra);
        return due == null ? 0 : Math.max(0, Formatters.vnDayDiff(due, until));
    }

    private ReservationDto headOfQueue(String sachId) {
        ReservationDto head = null;
        for (ReservationDto r : reservations) {
            if (r.isWaiting() && r.sachId.equals(sachId)
                && (head == null || r.datLuc.compareTo(head.datLuc) < 0)) {
                head = r;
            }
        }
        return head;
    }

    private void hold(ReservationDto r, String banSachId, String maCaBiet, String viTriKe, Date now) {
        r.trangThai = "DANG_GIU";
        r.banSachId = banSachId;
        r.maCaBiet = maCaBiet;
        r.viTriKe = viTriKe;
        r.giuDenLuc = Formatters.isoUtc(new Date(now.getTime() + FinePolicy.HOLD_HOURS * HOUR));
        r.coTheHuy = true;
    }

    /** Bản của lượt vừa hủy/hết giữ được giữ ngay cho người DANG_CHO kế tiếp cùng nhan đề. */
    private void passToNext(ReservationDto previous) {
        ReservationDto next = headOfQueue(previous.sachId);
        if (next != null) hold(next, previous.banSachId, previous.maCaBiet, previous.viTriKe, clock.now());
    }

    /** Như job 48 giờ: lượt DANG_GIU quá giuDenLuc thành HET_HAN và nhường bản. */
    private void expireHolds() {
        Date now = clock.now();
        for (ReservationDto r : new ArrayList<>(reservations)) {
            Date until = Formatters.parseUtc(r.giuDenLuc);
            if (r.isHeld() && until != null && !until.after(now)) {
                r.trangThai = "HET_HAN";
                r.coTheHuy = false;
                passToNext(r);
            }
        }
        renumber();
    }

    private void renumber() {
        for (ReservationDto r : reservations) {
            if (!r.isWaiting()) {
                r.thuTu = 0;
                continue;
            }
            int ahead = 0;
            for (ReservationDto q : reservations) {
                if (q.isWaiting() && q.sachId.equals(r.sachId)
                    && (q.datLuc.compareTo(r.datLuc) < 0
                        || (q.datLuc.equals(r.datLuc) && q.id.compareTo(r.id) < 0))) {
                    ahead++;
                }
            }
            r.thuTu = ahead + 1;
        }
    }

    private FineDto fineOf(LoanDto loan, ReturnResultDto.Fine fine) {
        FineDto f = new FineDto();
        f.id = fine.id;
        f.phieuMuonId = loan.id;
        f.banDocId = loan.banDocId;
        f.maThe = loan.maThe;
        f.hoTen = loan.hoTen;
        f.nhanDe = loan.nhanDe;
        f.maCaBiet = loan.maCaBiet;
        f.soNgayQuaHan = fine.soNgayQuaHan;
        f.soTien = fine.soTien;
        f.hanTra = loan.hanTra;
        f.traLuc = loan.traLuc;
        return f;
    }

    private LoanDto findLoan(String id) throws Failure {
        for (LoanDto loan : loans) if (loan.id.equals(id)) return loan;
        throw notFound();
    }

    private ReservationDto findReservation(String id) throws Failure {
        for (ReservationDto r : reservations) if (r.id.equals(id)) return r;
        throw notFound();
    }

    private static Failure renewRefused(String message) {
        return new Failure(409, "GIA_HAN_KHONG_DUOC", message);
    }

    private static Failure finished() {
        return new Failure(409, "DAT_TRUOC_DA_HUY", "Lượt đặt trước đã kết thúc (đã hủy hoặc đã nhận sách).");
    }

    private static Failure notFound() {
        return new Failure(404, "KHONG_TIM_THAY", "Không tìm thấy tài nguyên.");
    }

    static boolean matches(String keyword, String... fields) {
        if (keyword == null || keyword.trim().isEmpty()) return true;
        String needle = keyword.trim().toLowerCase(Locale.ROOT);
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(needle)) return true;
        }
        return false;
    }

    /** Sắp chuỗi ISO giảm dần bằng cách đảo từng chữ số (null xuống cuối). */
    private static String invert(String iso) {
        if (iso == null) return "~";
        StringBuilder out = new StringBuilder(iso.length());
        for (char c : iso.toCharArray()) out.append(Character.isDigit(c) ? (char) ('9' - c + '0') : c);
        return out.toString();
    }

    @SuppressWarnings("unchecked")
    private <T> T copy(T value) {
        return (T) gson.fromJson(gson.toJson(value), value.getClass());
    }
}
