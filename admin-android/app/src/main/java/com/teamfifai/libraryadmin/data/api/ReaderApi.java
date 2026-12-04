package com.teamfifai.libraryadmin.data.api;

import com.teamfifai.libraryadmin.data.dto.ApiResponse;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Query;

public interface ReaderApi {

    @GET("api/v1/ban-doc")
    Call<ApiResponse<List<ReaderDto>>> getReaders(
            @Header("Authorization") String token,
            @Query("tuKhoa") String keyword,
            @Query("page") int page,
            @Query("pageSize") int pageSize
    );
}
