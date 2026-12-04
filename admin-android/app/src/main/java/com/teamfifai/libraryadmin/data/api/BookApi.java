
package com.teamfifai.libraryadmin.data.api;

import com.teamfifai.libraryadmin.data.dto.ApiResponse;
import com.teamfifai.libraryadmin.data.dto.BookDto;
import com.teamfifai.libraryadmin.data.dto.BookDetailDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface BookApi {

    @GET("api/v1/sach")
    Call<ApiResponse<List<BookDto>>> getBooks(
            @Header("Authorization") String token,
            @Query("tuKhoa") String keyword,
            @Query("phanLoai") String categoryId,
            @Query("page") int page,
            @Query("pageSize") int pageSize
    );

    @GET("api/v1/sach/{id}")
    Call<ApiResponse<BookDetailDto>> getBookDetail(
            @Header("Authorization") String token,
            @Path("id") String bookId
    );
}
