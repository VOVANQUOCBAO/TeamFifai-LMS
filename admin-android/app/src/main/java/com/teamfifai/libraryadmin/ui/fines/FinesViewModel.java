package com.teamfifai.libraryadmin.ui.fines;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.teamfifai.libraryadmin.data.dto.FineDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.dto.ReportDtos;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.ui.common.Notice;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;
import com.teamfifai.libraryadmin.util.Formatters;

/** Màn 7: GET /phat?daThu= (filter "false" | "true" | null) và PATCH /phat/{id}/thu; tổng từ /bao-cao/tien-phat. */
public class FinesViewModel extends PagedListViewModel<FineDto> {
    private final MutableLiveData<ReportDtos.Fines> totals = new MutableLiveData<>();

    public FinesViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<ReportDtos.Fines> totals() {
        return totals;
    }

    @Override
    protected void fetchPage(State<FineDto> s, String keyword, int page, int pageSize,
                             LibraryRepository.Callback<PageResponse<FineDto>> callback) {
        if (page == 1) loadTotals();
        Boolean daThu = s.filter == null ? null : Boolean.valueOf(s.filter);
        repository.listFines(daThu, keyword, page, pageSize, callback);
    }

    private void loadTotals() {
        repository.reportFines(null, null, new LibraryRepository.Callback<ReportDtos.Fines>() {
            @Override
            public void onSuccess(ReportDtos.Fines value) {
                totals.setValue(value);
            }

            @Override
            public void onError(AppError error) {
                totals.setValue(null); // danh sách vẫn hiện; ô tổng ghi "chưa tải được"
            }
        });
    }

    public void collect(FineDto fine) {
        this.<FineDto>perform(cb -> repository.collectFine(fine.id, cb),
            paid -> postNotice(Notice.ok("Đã thu " + Formatters.vnd(paid.soTien) + " của " + fine.maThe
                + " lúc " + Formatters.vnShort(paid.thuLuc) + ".")));
    }
}
