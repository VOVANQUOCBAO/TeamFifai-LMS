package com.teamfifai.libraryadmin.ui.common;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.data.repository.RepositoryProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * Danh sách có bộ lọc, từ khóa, phân trang cuộn và một thao tác đang chạy tại một thời điểm.
 * Bộ lọc/từ khóa nằm trong ViewModel nên xoay màn hình không mất (yêu cầu C.1).
 */
public abstract class PagedListViewModel<T> extends AndroidViewModel {
    public static final int PAGE_SIZE = 20;

    public static class State<T> {
        public final List<T> items = new ArrayList<>();
        /** Giá trị bộ lọc của màn (trạng thái phiếu, đã thu...), null = tất cả */
        public String filter;
        /** Phạm vi cố định khi mở màn, ví dụ sachId của hàng đợi */
        public String scope;
        public String keyword = "";
        public int total;
        public boolean loading;
        public boolean loaded;
        public AppError error;
    }

    protected interface Action<R> {
        void run(LibraryRepository.Callback<R> callback);
    }

    protected interface OnDone<R> {
        void accept(R value);
    }

    protected final LibraryRepository repository;
    private final MutableLiveData<State<T>> state = new MutableLiveData<>(new State<>());
    private final MutableLiveData<Event<Notice>> notices = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private boolean started;
    private int requestId;

    protected PagedListViewModel(@NonNull Application application) {
        super(application);
        repository = RepositoryProvider.get(application);
    }

    public LiveData<State<T>> state() {
        return state;
    }

    public LiveData<Event<Notice>> notices() {
        return notices;
    }

    public LiveData<Boolean> busy() {
        return busy;
    }

    /** Lần đầu mở màn: đặt bộ lọc ban đầu và phạm vi rồi tải; lần tạo lại sau khi xoay thì bỏ qua. */
    public void start(String filter, String scope) {
        if (started) return;
        started = true;
        State<T> s = state.getValue();
        s.filter = filter;
        s.scope = scope;
        reload();
    }

    public void refresh() {
        reload();
    }

    public void setFilter(String filter) {
        State<T> s = state.getValue();
        if (filter == null ? s.filter == null : filter.equals(s.filter)) return;
        s.filter = filter;
        reload();
    }

    public void search(String keyword) {
        state.getValue().keyword = keyword == null ? "" : keyword.trim();
        reload();
    }

    public void loadMore() {
        State<T> s = state.getValue();
        if (s.loading || s.error != null || s.items.size() >= s.total) return;
        fetch(s, s.items.size() / PAGE_SIZE + 1);
    }

    private void reload() {
        State<T> s = state.getValue();
        s.items.clear();
        s.total = 0;
        fetch(s, 1);
    }

    /** filter/keyword/scope lấy từ State; keyword rỗng → null để backend không lọc. */
    protected abstract void fetchPage(State<T> s, String keyword, int page, int pageSize,
                                      LibraryRepository.Callback<PageResponse<T>> callback);

    private void fetch(State<T> s, int page) {
        int id = ++requestId;
        s.loading = true;
        s.error = null;
        state.setValue(s);
        fetchPage(s, s.keyword.isEmpty() ? null : s.keyword, page, PAGE_SIZE,
            new LibraryRepository.Callback<PageResponse<T>>() {
                @Override
                public void onSuccess(PageResponse<T> value) {
                    if (id != requestId) return; // phản hồi của lượt lọc cũ
                    if (page == 1) s.items.clear();
                    if (value.data != null) s.items.addAll(value.data);
                    s.total = value.meta != null ? value.meta.total : s.items.size();
                    s.loading = false;
                    s.loaded = true;
                    state.setValue(s);
                }

                @Override
                public void onError(AppError error) {
                    if (id != requestId) return;
                    s.loading = false;
                    s.loaded = true;
                    s.error = error;
                    state.setValue(s);
                }
            });
    }

    /**
     * Chạy một thao tác ghi (trả, gia hạn, phát, hủy, thu). Khóa thao tác khác đến khi xong (chặn bấm lặp);
     * xong thì tải lại danh sách từ backend thay vì tự sửa số trên UI. Lỗi 409 cũng tải lại vì dữ liệu đã đổi.
     */
    protected <R> void perform(Action<R> action, OnDone<R> onDone) {
        if (Boolean.TRUE.equals(busy.getValue())) return;
        busy.setValue(true);
        action.run(new LibraryRepository.Callback<R>() {
            @Override
            public void onSuccess(R value) {
                busy.setValue(false);
                onDone.accept(value);
                reload();
            }

            @Override
            public void onError(AppError error) {
                busy.setValue(false);
                postNotice(Notice.error(error));
                if (error.httpStatus == 409 || error.httpStatus == 404) reload();
            }
        });
    }

    protected void postNotice(Notice notice) {
        notices.setValue(new Event<>(notice));
    }
}
