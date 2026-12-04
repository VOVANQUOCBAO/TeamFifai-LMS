package com.teamfifai.libraryadmin.data.api;

import com.teamfifai.libraryadmin.data.dto.CreateLoanRequestDto;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.ApiResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface LoanApi {

    @POST("api/v1/phieu-muon")
    Call<ApiResponse<LoanDto>> createLoan(
            @Header("Authorization") String token,
            @Body CreateLoanRequestDto request
    );
}
