package com.teamfifai.libraryadmin.ui.reports;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.dto.ReportDtos;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.data.repository.RepositoryProvider;
import com.teamfifai.libraryadmin.util.Formatters;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Màn 8: bốn báo cáo /bao-cao/* trong khoảng 30 hoặc 90 ngày (giữ lựa chọn khi xoay màn hình). */
public class ReportsViewModel extends AndroidViewModel {
    public static final int HOT_LIMIT = 7;
    public static final int UNBORROWED_SHOWN = 5;

    public static class State {
        public int days = 30;
        public String tu;
        public String den;
        public boolean loading;
        public boolean loaded;
        public AppError error;
        public List<ReportDtos.HotBook> hot = new ArrayList<>();
        public ReportDtos.Overdue overdue;
        public ReportDtos.Fines fines;
        public List<ReportDtos.Unborrowed> unborrowed = new ArrayList<>();
        public int unborrowedTotal;
    }

    private final LibraryRepository repository;
    private final MutableLiveData<State> state = new MutableLiveData<>(new State());
    private int requestId;
    private int pending;

    public ReportsViewModel(@NonNull Application application) {
        super(application);
        repository = RepositoryProvider.get(application);
    }

    public LiveData<State> state() {
        return state;
    }

    public void loadIfNeeded() {
        State s = state.getValue();
        if (!s.loaded && !s.loading) load(s.days);
    }

    public void refresh() {
        load(state.getValue().days);
    }

    public void load(int days) {
        State s = state.getValue();
        int id = ++requestId;
        Date now = new Date();
        s.days = days;
        s.tu = Formatters.daysAgoVn(now, days - 1);
        s.den = Formatters.dateVn(now);
        s.loading = true;
        s.error = null;
        pending = 4;
        state.setValue(s);

        repository.reportHotBooks(s.tu, s.den, HOT_LIMIT, new Step<List<ReportDtos.HotBook>>(id) {
            @Override
            void apply(List<ReportDtos.HotBook> value) {
                s.hot = value == null ? new ArrayList<>() : value;
            }
        });
        repository.reportOverdue(s.tu, s.den, new Step<ReportDtos.Overdue>(id) {
            @Override
            void apply(ReportDtos.Overdue value) {
                s.overdue = value;
            }
        });
        repository.reportFines(s.tu, s.den, new Step<ReportDtos.Fines>(id) {
            @Override
            void apply(ReportDtos.Fines value) {
                s.fines = value;
            }
        });
        repository.reportUnborrowed(1, UNBORROWED_SHOWN, new Step<PageResponse<ReportDtos.Unborrowed>>(id) {
            @Override
            void apply(PageResponse<ReportDtos.Unborrowed> value) {
                s.unborrowed = value.data == null ? new ArrayList<>() : value.data;
                s.unborrowedTotal = value.meta == null ? s.unborrowed.size() : value.meta.total;
            }
        });
    }

    /** Một trong bốn lời gọi; xong cả bốn mới tắt trạng thái đang tải. Lỗi đầu tiên được giữ để hiện. */
    private abstract class Step<T> implements LibraryRepository.Callback<T> {
        private final int id;

        Step(int id) {
            this.id = id;
        }

        abstract void apply(T value);

        @Override
        public void onSuccess(T value) {
            if (id != requestId) return;
            apply(value);
            finish(null);
        }

        @Override
        public void onError(AppError error) {
            if (id != requestId) return;
            finish(error);
        }

        private void finish(AppError error) {
            State s = state.getValue();
            if (error != null && s.error == null) s.error = error;
            if (--pending == 0) {
                s.loading = false;
                s.loaded = true;
            }
            state.setValue(s);
        }
    }
}
