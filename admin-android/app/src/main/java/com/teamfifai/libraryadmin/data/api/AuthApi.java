package com.teamfifai.libraryadmin.data.api;

import com.teamfifai.libraryadmin.data.dto.LoginRequestDto;
import com.teamfifai.libraryadmin.data.dto.LoginResponseDto;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface AuthApi {

    @POST("api/v1/auth/dang-nhap")
    Call<LoginResponseDto> dangNhap(
            @Body LoginRequestDto request
    );
}
