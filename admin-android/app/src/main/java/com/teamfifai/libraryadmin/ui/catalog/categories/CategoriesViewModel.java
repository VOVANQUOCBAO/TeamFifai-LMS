package com.teamfifai.libraryadmin.ui.catalog.categories;

import android.app.Application;

import androidx.annotation.NonNull;

import com.teamfifai.libraryadmin.data.dto.CategoryDto;
import com.teamfifai.libraryadmin.data.dto.DeletedDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.ui.common.Notice;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;

import java.util.List;

/** GET /phan-loai và xóa phân loại. */
public class CategoriesViewModel extends PagedListViewModel<CategoryDto> {
    public CategoriesViewModel(@NonNull Application application) {
        super(application);
    }

    @Override
    protected void fetchPage(State<CategoryDto> s, String keyword, int page, int pageSize,
                             LibraryRepository.Callback<PageResponse<CategoryDto>> callback) {
        repository.listCategories(new LibraryRepository.Callback<List<CategoryDto>>() {
            @Override
            public void onSuccess(List<CategoryDto> value) {
                PageResponse<CategoryDto> result = new PageResponse<>();
                result.data = value;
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

    public void delete(CategoryDto c) {
        this.<DeletedDto>perform(cb -> repository.deleteCategory(c.id, cb),
            done -> postNotice(Notice.ok("Đã xóa phân loại “" + c.ten + "”.")));
    }
}
