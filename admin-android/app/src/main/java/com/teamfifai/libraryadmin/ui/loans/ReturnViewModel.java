package com.teamfifai.libraryadmin.ui.loans;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.teamfifai.libraryadmin.data.dto.ReturnResultDto;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.data.repository.RepositoryProvider;

/** Màn 5: PATCH /phieu-muon/{id}/tra. Giữ tình trạng đã chọn và kết quả qua xoay màn hình. */
public class ReturnViewModel extends AndroidViewModel {
    public static class State {
        public String tinhTrang = "TOT";
        public boolean submitting;
        public ReturnResultDto result;
        public AppError error;
    }

    private final LibraryRepository repository;
    private final MutableLiveData<State> state = new MutableLiveData<>(new State());

    public ReturnViewModel(@NonNull Application application) {
        super(application);
        repository = RepositoryProvider.get(application);
    }

    public LiveData<State> state() {
        return state;
    }

    public void selectCondition(String tinhTrang) {
        state.getValue().tinhTrang = tinhTrang;
    }

    public void submit(String phieuMuonId) {
        State s = state.getValue();
        if (s.submitting || s.result != null) return; // chặn bấm lặp và trả hai lần
        s.submitting = true;
        s.error = null;
        state.setValue(s);
        repository.returnLoan(phieuMuonId, s.tinhTrang, new LibraryRepository.Callback<ReturnResultDto>() {
            @Override
            public void onSuccess(ReturnResultDto value) {
                s.submitting = false;
                s.result = value;
                state.setValue(s);
            }

            @Override
            public void onError(AppError error) {
                s.submitting = false;
                s.error = error;
                state.setValue(s);
            }
        });
    }
}
