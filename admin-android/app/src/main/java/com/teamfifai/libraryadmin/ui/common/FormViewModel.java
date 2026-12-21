package com.teamfifai.libraryadmin.ui.common;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.data.repository.RepositoryProvider;

/** Giữ lệnh lưu/xóa đang chạy của form qua xoay màn hình và chặn bấm lặp. */
public class FormViewModel extends AndroidViewModel {
    public interface Action<R> {
        void run(LibraryRepository.Callback<R> callback);
    }

    public final LibraryRepository repository;
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Notice>> result = new MutableLiveData<>();

    public FormViewModel(@NonNull Application application) {
        super(application);
        repository = RepositoryProvider.get(application);
    }

    public LiveData<Boolean> busy() {
        return busy;
    }

    public LiveData<Event<Notice>> result() {
        return result;
    }

    public <R> void submit(Action<R> action, String success) {
        if (Boolean.TRUE.equals(busy.getValue())) return;
        busy.setValue(true);
        action.run(new LibraryRepository.Callback<R>() {
            @Override
            public void onSuccess(R value) {
                busy.setValue(false);
                result.setValue(new Event<>(Notice.ok(success)));
            }

            @Override
            public void onError(AppError error) {
                busy.setValue(false);
                result.setValue(new Event<>(Notice.error(error)));
            }
        });
    }
}
