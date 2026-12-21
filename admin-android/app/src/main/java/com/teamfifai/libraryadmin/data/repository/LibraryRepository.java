package com.teamfifai.libraryadmin.data.repository;

import com.teamfifai.libraryadmin.data.dto.BookCopyDto;
import com.teamfifai.libraryadmin.data.dto.BookDetailDto;
import com.teamfifai.libraryadmin.data.dto.BookDto;
import com.teamfifai.libraryadmin.data.dto.CategoryDto;
import com.teamfifai.libraryadmin.data.dto.DeletedDto;
import com.teamfifai.libraryadmin.data.dto.FineDto;
import com.teamfifai.libraryadmin.data.dto.IssueResultDto;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.LoginDataDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;
import com.teamfifai.libraryadmin.data.dto.ReportDtos;
import com.teamfifai.libraryadmin.data.dto.ReservationDto;
import com.teamfifai.libraryadmin.data.dto.ReturnResultDto;

import java.util.List;
import java.util.Map;

/** Activity chỉ biết interface này; mock và live là hai cài đặt thay thế được. */
public interface LibraryRepository {
    /** Kết quả bất đồng bộ; luôn được gọi trên main thread. */
    interface Callback<T> {
        void onSuccess(T value);

        void onError(AppError error);
    }

    void login(String email, String matKhau, Callback<LoginDataDto> callback);

    void listBooks(String tuKhoa, int page, int pageSize, Callback<PageResponse<BookDto>> callback);

    void getBook(String sachId, Callback<BookDetailDto> callback);

    void listReaders(String tuKhoa, int page, int pageSize, Callback<PageResponse<ReaderDto>> callback);

    void createLoan(String banDocId, String banSachId, Callback<LoanDto> callback);

    // ---- Tuần 13 ----

    /** trangThai: null (tất cả) | DANG_MUON | QUA_HAN | DA_TRA */
    void listLoans(String trangThai, String tuKhoa, int page, int pageSize, Callback<PageResponse<LoanDto>> callback);

    /** tinhTrang: TOT | HONG | MAT (bản không TOT thì không giữ cho người đặt) */
    void returnLoan(String phieuMuonId, String tinhTrang, Callback<ReturnResultDto> callback);

    void renewLoan(String phieuMuonId, Callback<LoanDto> callback);

    /** sachId null: mọi lượt còn hiệu lực của mọi nhan đề */
    void listReservations(String sachId, String tuKhoa, int page, int pageSize,
                          Callback<PageResponse<ReservationDto>> callback);

    void issueReservation(String datTruocId, Callback<IssueResultDto> callback);

    void cancelReservation(String datTruocId, Callback<ReservationDto> callback);

    /** daThu null: cả hai */
    void listFines(Boolean daThu, String tuKhoa, int page, int pageSize, Callback<PageResponse<FineDto>> callback);

    void collectFine(String phatId, Callback<FineDto> callback);

    /** tu/den: yyyy-MM-dd theo giờ Việt Nam, null = mặc định của backend */
    void reportHotBooks(String tu, String den, int gioiHan, Callback<List<ReportDtos.HotBook>> callback);

    void reportOverdue(String tu, String den, Callback<ReportDtos.Overdue> callback);

    void reportUnborrowed(int page, int pageSize, Callback<PageResponse<ReportDtos.Unborrowed>> callback);

    void reportFines(String tu, String den, Callback<ReportDtos.Fines> callback);

    // ---- Tuần 15: quản lý danh mục; id null = thêm mới ----

    void listCategories(Callback<List<CategoryDto>> callback);

    void saveCategory(String id, Map<String, Object> body, Callback<CategoryDto> callback);

    void deleteCategory(String id, Callback<DeletedDto> callback);

    void saveBook(String id, Map<String, Object> body, Callback<BookDetailDto> callback);

    void deleteBook(String id, Callback<DeletedDto> callback);

    void saveCopy(String sachId, String id, Map<String, Object> body, Callback<BookCopyDto> callback);

    void deleteCopy(String id, Callback<DeletedDto> callback);

    void saveReader(String id, Map<String, Object> body, Callback<ReaderDto> callback);

    void deleteReader(String id, Callback<DeletedDto> callback);
}
