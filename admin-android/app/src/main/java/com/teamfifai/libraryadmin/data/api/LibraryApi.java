package com.teamfifai.libraryadmin.data.api;

import com.teamfifai.libraryadmin.data.dto.BookDetailDto;
import com.teamfifai.libraryadmin.data.dto.BookDto;
import com.teamfifai.libraryadmin.data.dto.CreateLoanRequestDto;
import com.teamfifai.libraryadmin.data.dto.DataResponse;
import com.teamfifai.libraryadmin.data.dto.FineDto;
import com.teamfifai.libraryadmin.data.dto.IssueResultDto;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.LoginDataDto;
import com.teamfifai.libraryadmin.data.dto.LoginRequestDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;
import com.teamfifai.libraryadmin.data.dto.ReportDtos;
import com.teamfifai.libraryadmin.data.dto.ReservationDto;
import com.teamfifai.libraryadmin.data.dto.ReturnResultDto;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Đường dẫn tương đối với API_BASE_URL (kết thúc bằng /api/v1/). Theo contracts/openapi.yaml v1.1.0.
 * Lệnh ghi không có dữ liệu gửi body {} (EmptyRequest); tham số null thì Retrofit bỏ khỏi query.
 */
public interface LibraryApi {
    @POST("auth/dang-nhap")
    Call<DataResponse<LoginDataDto>> login(@Body LoginRequestDto body);

    @GET("sach")
    Call<PageResponse<BookDto>> listBooks(@Query("tuKhoa") String tuKhoa,
                                          @Query("page") int page,
                                          @Query("pageSize") int pageSize);

    @GET("sach/{id}")
    Call<DataResponse<BookDetailDto>> getBook(@Path("id") String sachId);

    @GET("ban-doc")
    Call<PageResponse<ReaderDto>> listReaders(@Query("tuKhoa") String tuKhoa,
                                              @Query("page") int page,
                                              @Query("pageSize") int pageSize);

    @POST("phieu-muon")
    Call<DataResponse<LoanDto>> createLoan(@Body CreateLoanRequestDto body);

    // ---- Tuần 13: lưu thông (người 2) ----

    @GET("phieu-muon")
    Call<PageResponse<LoanDto>> listLoans(@Query("trangThai") String trangThai,
                                          @Query("tuKhoa") String tuKhoa,
                                          @Query("page") int page,
                                          @Query("pageSize") int pageSize);

    /** body {} hoặc {"tinhTrang": "TOT|HONG|MAT"} */
    @PATCH("phieu-muon/{id}/tra")
    Call<DataResponse<ReturnResultDto>> returnLoan(@Path("id") String phieuMuonId, @Body Map<String, String> body);

    @PATCH("phieu-muon/{id}/gia-han")
    Call<DataResponse<LoanDto>> renewLoan(@Path("id") String phieuMuonId, @Body Map<String, String> body);

    @GET("dat-truoc")
    Call<PageResponse<ReservationDto>> listReservations(@Query("sachId") String sachId,
                                                        @Query("tuKhoa") String tuKhoa,
                                                        @Query("page") int page,
                                                        @Query("pageSize") int pageSize);

    @POST("dat-truoc/{id}/nhan")
    Call<DataResponse<IssueResultDto>> issueReservation(@Path("id") String datTruocId,
                                                        @Body Map<String, String> body);

    @HTTP(method = "DELETE", path = "dat-truoc/{id}", hasBody = true)
    Call<DataResponse<ReservationDto>> cancelReservation(@Path("id") String datTruocId,
                                                         @Body Map<String, String> body);

    @GET("phat")
    Call<PageResponse<FineDto>> listFines(@Query("daThu") Boolean daThu,
                                          @Query("tuKhoa") String tuKhoa,
                                          @Query("page") int page,
                                          @Query("pageSize") int pageSize);

    @PATCH("phat/{id}/thu")
    Call<DataResponse<FineDto>> collectFine(@Path("id") String phatId, @Body Map<String, String> body);

    // ---- Tuần 13: báo cáo (người 1) ----

    @GET("bao-cao/sach-hot")
    Call<DataResponse<List<ReportDtos.HotBook>>> reportHotBooks(@Query("tu") String tu,
                                                                @Query("den") String den,
                                                                @Query("gioiHan") int gioiHan);

    @GET("bao-cao/qua-han")
    Call<DataResponse<ReportDtos.Overdue>> reportOverdue(@Query("tu") String tu, @Query("den") String den);

    @GET("bao-cao/chua-muon")
    Call<PageResponse<ReportDtos.Unborrowed>> reportUnborrowed(@Query("page") int page,
                                                               @Query("pageSize") int pageSize);

    @GET("bao-cao/tien-phat")
    Call<DataResponse<ReportDtos.Fines>> reportFines(@Query("tu") String tu, @Query("den") String den);
}
