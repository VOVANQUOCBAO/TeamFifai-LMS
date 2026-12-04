package com.teamfifai.libraryadmin.data.api;

import com.teamfifai.libraryadmin.BuildConfig;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    private static Retrofit retrofit;

    private static AuthApi authApi;
    private static BookApi bookApi;
    private static ReaderApi readerApi;
    private static LoanApi loanApi;

    public static Retrofit get() {
        if (retrofit == null) {
            retrofit = new Retrofit.Builder()
                    .baseUrl(BuildConfig.BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    public static AuthApi getAuthApi() {
        if (authApi == null) {
            authApi = get().create(AuthApi.class);
        }
        return authApi;
    }

    public static BookApi getBookApi() {
        if (bookApi == null) {
            bookApi = get().create(BookApi.class);
        }
        return bookApi;
    }

    public static ReaderApi getReaderApi() {
        if (readerApi == null) {
            readerApi = get().create(ReaderApi.class);
        }
        return readerApi;
    }

    public static LoanApi getLoanApi() {
        if (loanApi == null) {
            loanApi = get().create(LoanApi.class);
        }
        return loanApi;
    }

    private ApiClient() {
    }
}
