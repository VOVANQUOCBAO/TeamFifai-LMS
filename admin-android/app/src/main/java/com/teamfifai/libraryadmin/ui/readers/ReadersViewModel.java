package com.teamfifai.libraryadmin.ui.readers;

import android.app.Application;

import androidx.annotation.NonNull;

import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.ui.common.Notice;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;

import java.util.Collections;

/** GET /ban-doc và khóa/mở khóa thẻ. */
public class ReadersViewModel extends PagedListViewModel<ReaderDto> {
    public ReadersViewModel(@NonNull Application application) {
        super(application);
    }

    @Override
    protected void fetchPage(State<ReaderDto> s, String keyword, int page, int pageSize,
                             LibraryRepository.Callback<PageResponse<ReaderDto>> callback) {
        repository.listReaders(keyword, page, pageSize, callback);
    }

    public void setLocked(ReaderDto r, boolean locked) {
        this.<ReaderDto>perform(
            cb -> repository.saveReader(r.id, Collections.singletonMap("trangThai", locked ? "KHOA" : "BINH_THUONG"), cb),
            done -> postNotice(Notice.ok((locked ? "Đã khóa thẻ " : "Đã mở khóa thẻ ") + done.maThe + ".")));
    }
}
