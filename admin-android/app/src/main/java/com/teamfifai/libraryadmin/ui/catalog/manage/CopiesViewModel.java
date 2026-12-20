package com.teamfifai.libraryadmin.ui.catalog.manage;

import android.app.Application;

import androidx.annotation.NonNull;

import com.teamfifai.libraryadmin.data.dto.BookCopyDto;
import com.teamfifai.libraryadmin.data.dto.BookDetailDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;

/** Các bản của một nhan đề, lấy từ GET /sach/{id}; scope = sachId. */
public class CopiesViewModel extends PagedListViewModel<BookCopyDto> {
    public CopiesViewModel(@NonNull Application application) {
        super(application);
    }

    @Override
    protected void fetchPage(State<BookCopyDto> s, String keyword, int page, int pageSize,
                             LibraryRepository.Callback<PageResponse<BookCopyDto>> callback) {
        repository.getBook(s.scope, new LibraryRepository.Callback<BookDetailDto>() {
            @Override
            public void onSuccess(BookDetailDto value) {
                PageResponse<BookCopyDto> result = new PageResponse<>();
                result.data = value.banSach;
                result.meta = new PageResponse.Meta();
                result.meta.page = 1;
                result.meta.pageSize = result.data.size();
                result.meta.total = result.data.size();
                callback.onSuccess(result);
            }

            @Override
            public void onError(AppError error) {
                callback.onError(error);
            }
        });
    }
}
