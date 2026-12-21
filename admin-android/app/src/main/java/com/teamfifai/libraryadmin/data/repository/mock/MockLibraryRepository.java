package com.teamfifai.libraryadmin.data.repository.mock;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.teamfifai.libraryadmin.data.dto.BookCopyDto;
import com.teamfifai.libraryadmin.data.dto.BookDetailDto;
import com.teamfifai.libraryadmin.data.dto.BookDto;
import com.teamfifai.libraryadmin.data.dto.CategoryDto;
import com.teamfifai.libraryadmin.data.dto.DataResponse;
import com.teamfifai.libraryadmin.data.dto.DeletedDto;
import com.teamfifai.libraryadmin.data.dto.ErrorResponseDto;
import com.teamfifai.libraryadmin.data.dto.FineDto;
import com.teamfifai.libraryadmin.data.dto.IssueResultDto;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.LoginDataDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;
import com.teamfifai.libraryadmin.data.dto.ReportDtos;
import com.teamfifai.libraryadmin.data.dto.ReservationDto;
import com.teamfifai.libraryadmin.data.dto.ReturnResultDto;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.session.SessionManager;
import com.teamfifai.libraryadmin.util.FinePolicy;
import com.teamfifai.libraryadmin.util.Formatters;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Chế độ DEMO: đọc bản sao contracts/fixtures (v1.1.0, phản hồi thật của backend) trong assets, giữ
 * trạng thái trong bộ nhớ. Cho mượn áp cùng thứ tự kiểm tra như backend; lưu thông tuần 13 (trả, gia hạn,
 * đặt trước, phạt) chạy qua {@link MockCirculation} với cùng luật của policies.json.
 */
public class MockLibraryRepository implements LibraryRepository {
    private static final long DELAY_MS = 350;

    private final Context context;
    private final SessionManager session;
    private final Gson gson = new Gson();
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean loanCreated;
    private MockCirculation circulation;

    /** Một thao tác lưu thông có thể thất bại với lỗi nghiệp vụ. */
    private interface Operation<T> {
        T run(MockCirculation c) throws MockCirculation.Failure;
    }

    public MockLibraryRepository(Context context) {
        this.context = context.getApplicationContext();
        this.session = new SessionManager(this.context);
    }

    @Override
    public void login(String email, String matKhau, Callback<LoginDataDto> callback) {
        JsonObject ids = readJson("demo-ids.json").getAsJsonObject();
        for (JsonElement element : ids.getAsJsonArray("demoAccounts")) {
            JsonObject account = element.getAsJsonObject();
            boolean sameEmail = account.get("email").getAsString()
                .equalsIgnoreCase(email == null ? "" : email.trim());
            if (sameEmail && account.get("matKhau").getAsString().equals(matKhau)) {
                String role = account.get("vaiTro").getAsString().toLowerCase(Locale.US);
                DataResponse<LoginDataDto> fixture = fixture("login-" + role + ".json",
                    new TypeToken<DataResponse<LoginDataDto>>() {}.getType());
                succeed(callback, fixture.data);
                return;
            }
        }
        failWith(callback, 401, "error-401-sai_thong_tin_dang_nhap.json");
    }

    @Override
    public void listBooks(String tuKhoa, int page, int pageSize, Callback<PageResponse<BookDto>> callback) {
        if (!authorized(callback)) return;
        PageResponse<BookDto> all = fixture(loanCreated ? "books-after-loan.json" : "books-before-loan.json",
            new TypeToken<PageResponse<BookDto>>() {}.getType());
        List<BookDto> filtered = new ArrayList<>();
        for (BookDto book : all.data) {
            if (matches(tuKhoa, book.nhanDe, book.tacGia)) filtered.add(book);
        }
        succeed(callback, paginate(filtered, page, pageSize));
    }

    @Override
    public void getBook(String sachId, Callback<BookDetailDto> callback) {
        if (!authorized(callback)) return;
        BookDetailDto detail = currentDetail();
        if (!detail.id.equals(sachId)) {
            failWith(callback, 404, null);
            return;
        }
        succeed(callback, detail);
    }

    @Override
    public void listReaders(String tuKhoa, int page, int pageSize, Callback<PageResponse<ReaderDto>> callback) {
        if (!authorized(callback)) return;
        List<ReaderDto> filtered = new ArrayList<>();
        for (ReaderDto reader : currentReaders()) {
            if (matches(tuKhoa, reader.maThe, reader.hoTen, reader.lopKhoa)) filtered.add(reader);
        }
        succeed(callback, paginate(filtered, page, pageSize));
    }

    @Override
    public void createLoan(String banDocId, String banSachId, Callback<LoanDto> callback) {
        if (!authorized(callback)) return;
        if (banDocId == null || banSachId == null) {
            failWith(callback, 400, "error-400-du_lieu_khong_hop_le.json");
            return;
        }
        ReaderDto reader = null;
        for (ReaderDto r : currentReaders()) if (r.id.equals(banDocId)) reader = r;
        BookCopyDto copy = null;
        for (BookCopyDto c : currentDetail().banSach) if (c.id.equals(banSachId)) copy = c;
        if (reader == null || copy == null) {
            failWith(callback, 404, null);
            return;
        }
        String today = Formatters.dateVn(new Date());
        if ("KHOA".equals(reader.trangThai)) {
            failWith(callback, 409, "error-409-ban_doc_bi_khoa.json");
        } else if (reader.hanThe.compareTo(today) < 0) {
            failWith(callback, 409, "error-409-the_het_han.json");
        } else if (reader.tienPhatConNo != null && reader.tienPhatConNo > 0) {
            failWith(callback, 409, "error-409-con_no_phat.json");
        } else if (reader.soDangMuon >= reader.gioiHanMuon) {
            failWith(callback, 409, "error-409-vuot_gioi_han_muon.json");
        } else if (!copy.isAvailable()) {
            failWith(callback, 409, "error-409-ban_sach_khong_san_sang.json");
        } else {
            DataResponse<LoanDto> response = fixture("create-loan-response.json",
                new TypeToken<DataResponse<LoanDto>>() {}.getType());
            loanCreated = true;
            LoanDto staffView = gson.fromJson(gson.toJson(response.data), LoanDto.class);
            staffView.maThe = reader.maThe;
            staffView.hoTen = reader.hoTen;
            staffView.viTriKe = copy.viTriKe;
            circulation().addLoan(staffView);
            succeed(callback, response.data);
        }
    }

    // ---- Tuần 13: lưu thông ----

    @Override
    public void listLoans(String trangThai, String tuKhoa, int page, int pageSize,
                          Callback<PageResponse<LoanDto>> callback) {
        if (!authorized(callback)) return;
        succeed(callback, paginate(circulation().loans(trangThai, tuKhoa), page, pageSize));
    }

    @Override
    public void returnLoan(String phieuMuonId, String tinhTrang, Callback<ReturnResultDto> callback) {
        perform(callback, c -> c.returnLoan(phieuMuonId, tinhTrang));
    }

    @Override
    public void renewLoan(String phieuMuonId, Callback<LoanDto> callback) {
        perform(callback, c -> c.renew(phieuMuonId));
    }

    @Override
    public void listReservations(String sachId, String tuKhoa, int page, int pageSize,
                                 Callback<PageResponse<ReservationDto>> callback) {
        if (!authorized(callback)) return;
        succeed(callback, paginate(circulation().reservations(sachId, tuKhoa), page, pageSize));
    }

    @Override
    public void issueReservation(String datTruocId, Callback<IssueResultDto> callback) {
        perform(callback, c -> c.issue(datTruocId));
    }

    @Override
    public void cancelReservation(String datTruocId, Callback<ReservationDto> callback) {
        perform(callback, c -> c.cancel(datTruocId));
    }

    @Override
    public void listFines(Boolean daThu, String tuKhoa, int page, int pageSize,
                          Callback<PageResponse<FineDto>> callback) {
        if (!authorized(callback)) return;
        succeed(callback, paginate(circulation().fines(daThu, tuKhoa), page, pageSize));
    }

    @Override
    public void collectFine(String phatId, Callback<FineDto> callback) {
        perform(callback, c -> c.collect(phatId));
    }

    // ---- Báo cáo: fixture chụp từ backend, không lọc theo khoảng ngày ở chế độ DEMO ----

    @Override
    public void reportHotBooks(String tu, String den, int gioiHan, Callback<List<ReportDtos.HotBook>> callback) {
        if (!authorized(callback)) return;
        DataResponse<List<ReportDtos.HotBook>> response = fixture("report-hot-books.json",
            new TypeToken<DataResponse<List<ReportDtos.HotBook>>>() {}.getType());
        List<ReportDtos.HotBook> rows = response.data;
        succeed(callback, new ArrayList<>(rows.subList(0, Math.min(gioiHan, rows.size()))));
    }

    @Override
    public void reportOverdue(String tu, String den, Callback<ReportDtos.Overdue> callback) {
        if (!authorized(callback)) return;
        DataResponse<ReportDtos.Overdue> response = fixture("report-overdue.json",
            new TypeToken<DataResponse<ReportDtos.Overdue>>() {}.getType());
        succeed(callback, response.data);
    }

    @Override
    public void reportUnborrowed(int page, int pageSize, Callback<PageResponse<ReportDtos.Unborrowed>> callback) {
        if (!authorized(callback)) return;
        PageResponse<ReportDtos.Unborrowed> response = fixture("report-unborrowed.json",
            new TypeToken<PageResponse<ReportDtos.Unborrowed>>() {}.getType());
        succeed(callback, response);
    }

    @Override
    public void reportFines(String tu, String den, Callback<ReportDtos.Fines> callback) {
        if (!authorized(callback)) return;
        DataResponse<ReportDtos.Fines> response = fixture("report-fines.json",
            new TypeToken<DataResponse<ReportDtos.Fines>>() {}.getType());
        succeed(callback, response.data);
    }

    private <T> void perform(Callback<T> callback, Operation<T> operation) {
        if (!authorized(callback)) return;
        try {
            succeed(callback, operation.run(circulation()));
        } catch (MockCirculation.Failure failure) {
            AppError error = new AppError(failure.status, failure.code, failure.getMessage());
            main.postDelayed(() -> callback.onError(error), DELAY_MS);
        }
    }

    /**
     * Trạng thái ban đầu theo kịch bản demo (demo-ids.json → week13): 3 phiếu quá hạn lâu nhất,
     * phiếu quá hạn 12 ngày của nhan đề demo (trả = 37.000đ), lịch sử đã trả của cùng bạn đọc,
     * hàng đợi 5 lượt của một nhan đề, lượt DANG_CHO của BD0001 trên nhan đề demo, 3 khoản phạt chưa thu.
     */
    private MockCirculation circulation() {
        if (circulation != null) return circulation;
        List<LoanDto> loans = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        PageResponse<LoanDto> overdue = fixture("loans-overdue.json", new TypeToken<PageResponse<LoanDto>>() {}.getType());
        for (LoanDto loan : overdue.data) if (seen.add(loan.id)) loans.add(loan);
        DataResponse<ReturnResultDto> returned = fixture("return-loan-response.json",
            new TypeToken<DataResponse<ReturnResultDto>>() {}.getType());
        LoanDto demo = returned.data.phieu; // trước khi trả: đang mượn, chưa ghi phạt
        demo.traLuc = null;
        demo.trangThai = "DANG_MUON";
        if (seen.add(demo.id)) loans.add(demo);
        PageResponse<LoanDto> history = fixture("my-history.json", new TypeToken<PageResponse<LoanDto>>() {}.getType());
        for (LoanDto loan : history.data) {
            if (!seen.add(loan.id) || loan.isOpen()) continue;
            loan.maThe = demo.maThe; // lịch sử của chính bạn đọc có phiếu demo
            loan.hoTen = demo.hoTen;
            loans.add(loan);
        }
        List<ReservationDto> reservations = new ArrayList<>();
        PageResponse<ReservationDto> queue = fixture("reservation-queue.json",
            new TypeToken<PageResponse<ReservationDto>>() {}.getType());
        reservations.addAll(queue.data);
        DataResponse<ReservationDto> waiting = fixture("create-reservation-response.json",
            new TypeToken<DataResponse<ReservationDto>>() {}.getType());
        reservations.add(waiting.data);
        PageResponse<FineDto> unpaid = fixture("fines-unpaid.json", new TypeToken<PageResponse<FineDto>>() {}.getType());
        // Mỗi khoản phạt mẫu là một phiếu đã trả trễ: dựng lại phiếu để bộ lọc "Đã trả" có dữ liệu khớp màn Thu phạt.
        for (FineDto fine : unpaid.data) {
            if (fine.phieuMuonId == null || !seen.add(fine.phieuMuonId)) continue;
            LoanDto loan = new LoanDto();
            loan.id = fine.phieuMuonId;
            loan.banDocId = fine.banDocId;
            loan.nhanDe = fine.nhanDe;
            loan.maCaBiet = fine.maCaBiet;
            loan.hanTra = fine.hanTra;
            Date due = Formatters.parseUtc(fine.hanTra);
            loan.muonLuc = due == null ? null
                : Formatters.isoUtc(new Date(due.getTime() - FinePolicy.LOAN_DURATION_HOURS * 3_600_000L));
            loan.traLuc = fine.traLuc;
            loan.soNgayQuaHan = fine.soNgayQuaHan;
            loan.tienPhat = fine.soTien;
            loan.trangThai = "DA_TRA";
            loan.maThe = fine.maThe;
            loan.hoTen = fine.hoTen;
            loans.add(loan);
        }
        // Phạt của phiếu demo (đã đặt lại thành đang mượn) bỏ đi để trả lần nữa không sinh hai khoản cho một phiếu.
        List<FineDto> fines = new ArrayList<>();
        for (FineDto fine : unpaid.data) if (!demo.id.equals(fine.phieuMuonId)) fines.add(fine);
        circulation = new MockCirculation(loans, reservations, fines, Date::new);
        return circulation;
    }

    private BookDetailDto currentDetail() {
        DataResponse<BookDetailDto> response = fixture("book-detail.json",
            new TypeToken<DataResponse<BookDetailDto>>() {}.getType());
        BookDetailDto detail = response.data;
        if (loanCreated) {
            DataResponse<LoanDto> loan = fixture("create-loan-response.json",
                new TypeToken<DataResponse<LoanDto>>() {}.getType());
            for (BookCopyDto copy : detail.banSach) {
                if (copy.id.equals(loan.data.banSachId) && copy.isAvailable()) {
                    copy.trangThai = "DANG_MUON";
                    detail.soBanRanh--;
                }
            }
        }
        return detail;
    }

    private List<ReaderDto> currentReaders() {
        PageResponse<ReaderDto> response = fixture("readers.json",
            new TypeToken<PageResponse<ReaderDto>>() {}.getType());
        if (loanCreated) {
            DataResponse<LoanDto> loan = fixture("create-loan-response.json",
                new TypeToken<DataResponse<LoanDto>>() {}.getType());
            for (ReaderDto reader : response.data) {
                if (reader.id.equals(loan.data.banDocId)) reader.soDangMuon++;
            }
        }
        return response.data;
    }

    // ---- Tuần 15: chế độ DEMO không có máy chủ nên không ghi danh mục; báo rõ thay vì giả thành công ----

    @Override
    public void listCategories(Callback<List<CategoryDto>> callback) {
        if (!authorized(callback)) return;
        succeed(callback, new ArrayList<>());
    }

    private <T> void readOnly(Callback<T> callback) {
        AppError error = new AppError(409, "CHE_DO_DEMO",
            "Chế độ DEMO chỉ đọc. Hãy dùng bản nối máy chủ để thêm, sửa, xóa.");
        main.postDelayed(() -> callback.onError(error), DELAY_MS);
    }

    @Override
    public void saveCategory(String id, Map<String, Object> body, Callback<CategoryDto> callback) {
        readOnly(callback);
    }

    @Override
    public void deleteCategory(String id, Callback<DeletedDto> callback) {
        readOnly(callback);
    }

    @Override
    public void saveBook(String id, Map<String, Object> body, Callback<BookDetailDto> callback) {
        readOnly(callback);
    }

    @Override
    public void deleteBook(String id, Callback<DeletedDto> callback) {
        readOnly(callback);
    }

    @Override
    public void saveCopy(String sachId, String id, Map<String, Object> body, Callback<BookCopyDto> callback) {
        readOnly(callback);
    }

    @Override
    public void deleteCopy(String id, Callback<DeletedDto> callback) {
        readOnly(callback);
    }

    @Override
    public void saveReader(String id, Map<String, Object> body, Callback<ReaderDto> callback) {
        readOnly(callback);
    }

    @Override
    public void deleteReader(String id, Callback<DeletedDto> callback) {
        readOnly(callback);
    }

    private <T> boolean authorized(Callback<T> callback) {
        String token = session.getToken();
        if (token == null || !token.startsWith("MOCK_TOKEN_")) {
            failWith(callback, 401, "error-401-token_khong_hop_le.json");
            return false;
        }
        if (!SessionManager.isStaffRole(session.getVaiTro())) {
            failWith(callback, 403, "error-403-khong_co_quyen.json");
            return false;
        }
        return true;
    }

    private static boolean matches(String keyword, String... fields) {
        if (keyword == null || keyword.trim().isEmpty()) return true;
        String needle = keyword.trim().toLowerCase(Locale.ROOT);
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(needle)) return true;
        }
        return false;
    }

    private static <T> PageResponse<T> paginate(List<T> items, int page, int pageSize) {
        PageResponse<T> result = new PageResponse<>();
        int from = Math.min(items.size(), (page - 1) * pageSize);
        int to = Math.min(items.size(), from + pageSize);
        result.data = new ArrayList<>(items.subList(from, to));
        result.meta = new PageResponse.Meta();
        result.meta.page = page;
        result.meta.pageSize = pageSize;
        result.meta.total = items.size();
        return result;
    }

    private <T> void succeed(Callback<T> callback, T value) {
        main.postDelayed(() -> callback.onSuccess(value), DELAY_MS);
    }

    private <T> void failWith(Callback<T> callback, int status, String fixtureName) {
        AppError error;
        if (fixtureName == null) {
            error = new AppError(status, "KHONG_TIM_THAY", "Không tìm thấy tài nguyên.");
        } else {
            ErrorResponseDto dto = fixture(fixtureName, ErrorResponseDto.class);
            error = new AppError(status, dto.error.code, dto.error.message);
        }
        main.postDelayed(() -> callback.onError(error), DELAY_MS);
    }

    private <T> T fixture(String name, Type type) {
        return gson.fromJson(readJson("fixtures/" + name), type);
    }

    private JsonElement readJson(String assetPath) {
        try (Reader reader = new InputStreamReader(context.getAssets().open(assetPath), StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, JsonElement.class);
        } catch (IOException e) {
            throw new IllegalStateException("Thiếu fixture " + assetPath, e);
        }
    }
}
