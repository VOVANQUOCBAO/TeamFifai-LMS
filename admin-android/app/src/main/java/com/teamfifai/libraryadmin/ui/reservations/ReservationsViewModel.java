package com.teamfifai.libraryadmin.ui.reservations;

import android.app.Application;

import androidx.annotation.NonNull;

import com.teamfifai.libraryadmin.data.dto.IssueResultDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.dto.ReservationDto;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.ui.common.Notice;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;

/**
 * Màn 6: GET /dat-truoc (lượt còn hiệu lực; scope = sachId nếu mở từ một nhan đề), phát sách cho lượt
 * DANG_GIU (POST /dat-truoc/{id}/nhan) và hủy lượt (DELETE /dat-truoc/{id}). Backend tự nhường bản cho người kế.
 */
public class ReservationsViewModel extends PagedListViewModel<ReservationDto> {
    public ReservationsViewModel(@NonNull Application application) {
        super(application);
    }

    @Override
    protected void fetchPage(State<ReservationDto> s, String keyword, int page, int pageSize,
                             LibraryRepository.Callback<PageResponse<ReservationDto>> callback) {
        repository.listReservations(s.scope, keyword, page, pageSize, callback);
    }

    public void issue(ReservationDto r) {
        this.<IssueResultDto>perform(cb -> repository.issueReservation(r.id, cb),
            result -> postNotice(Notice.ok("Đã phát “" + r.nhanDe + "” cho " + r.maThe + ".", result)));
    }

    public void cancel(ReservationDto r) {
        this.<ReservationDto>perform(cb -> repository.cancelReservation(r.id, cb),
            result -> postNotice(Notice.ok("Đã hủy lượt đặt trước của " + r.maThe + "."
                + (r.isHeld() ? " Bản đang giữ được chuyển cho người kế tiếp (nếu có)." : ""))));
    }
}
