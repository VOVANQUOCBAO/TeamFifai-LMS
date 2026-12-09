package com.teamfifai.libraryadmin.ui.loans;

import android.app.Application;

import androidx.annotation.NonNull;

import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.ui.common.Notice;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;
import com.teamfifai.libraryadmin.util.Formatters;

/** Màn 4: GET /phieu-muon với bộ lọc trangThai (null | DANG_MUON | QUA_HAN | DA_TRA) và tuKhoa; gia hạn tại chỗ. */
public class LoansViewModel extends PagedListViewModel<LoanDto> {
    public LoansViewModel(@NonNull Application application) {
        super(application);
    }

    @Override
    protected void fetchPage(State<LoanDto> s, String keyword, int page, int pageSize,
                             LibraryRepository.Callback<PageResponse<LoanDto>> callback) {
        repository.listLoans(s.filter, keyword, page, pageSize, callback);
    }

    public void renew(LoanDto loan) {
        this.<LoanDto>perform(cb -> repository.renewLoan(loan.id, cb),
            renewed -> postNotice(Notice.ok("Đã gia hạn “" + loan.nhanDe + "”. Hạn trả mới: "
                + Formatters.vnDateTime(renewed.hanTra) + ".")));
    }
}
