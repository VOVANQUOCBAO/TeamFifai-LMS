package com.teamfifai.libraryadmin.ui.catalog.manage;

import android.app.Application;

import androidx.annotation.NonNull;

import com.teamfifai.libraryadmin.data.dto.BookDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;

/** GET /sach cho màn quản lý nhan đề. */
public class ManageBooksViewModel extends PagedListViewModel<BookDto> {
    public ManageBooksViewModel(@NonNull Application application) {
        super(application);
    }

    @Override
    protected void fetchPage(State<BookDto> s, String keyword, int page, int pageSize,
                             LibraryRepository.Callback<PageResponse<BookDto>> callback) {
        repository.listBooks(keyword, page, pageSize, callback);
    }
}
