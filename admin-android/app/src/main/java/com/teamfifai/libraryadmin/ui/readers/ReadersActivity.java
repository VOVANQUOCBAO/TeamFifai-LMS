package com.teamfifai.libraryadmin.ui.readers;

import android.content.Intent;
import android.os.Bundle;

import androidx.lifecycle.ViewModelProvider;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;
import com.teamfifai.libraryadmin.ui.common.FormActivity;
import com.teamfifai.libraryadmin.ui.common.ManageListActivity;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;
import com.teamfifai.libraryadmin.ui.common.RowAdapter;
import com.teamfifai.libraryadmin.ui.common.Ui;
import com.teamfifai.libraryadmin.util.Formatters;

import java.util.Date;

/** Màn 11 (chỉ ADMIN): bạn đọc, hạn thẻ, giới hạn mượn, nợ phạt, khóa/mở khóa. */
public class ReadersActivity extends ManageListActivity<ReaderDto> {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        ReadersViewModel model = new ViewModelProvider(this).get(ReadersViewModel.class);
        String today = Formatters.dateVn(new Date());
        openList(R.string.readers_title, model, new RowAdapter<ReaderDto>() {
            @Override
            protected void bind(Row row, ReaderDto r) {
                boolean locked = "KHOA".equals(r.trangThai);
                boolean expired = r.hanThe.compareTo(today) < 0;
                row.title.setText(r.maThe + " · " + r.hoTen);
                Ui.badge(row.badge, locked ? "Bị khóa" : expired ? "Hết hạn" : "Bình thường",
                    locked || expired ? R.color.error_bg : R.color.ok_bg,
                    locked || expired ? R.color.error_text : R.color.ok_text);
                row.subtitle.setText(r.lopKhoa + " · hạn thẻ " + FormActivity.displayDate(r.hanThe));
                row.meta.setText("Đang mượn " + r.soDangMuon + "/" + r.gioiHanMuon + " · nợ phạt "
                    + Formatters.vnd(r.tienPhatConNo));
                row.secondary(locked ? "Mở khóa" : "Khóa thẻ", !busy, v -> Ui.confirm(ReadersActivity.this,
                    locked ? "Mở khóa thẻ" : "Khóa thẻ",
                    (locked ? "Cho phép " : "Không cho ") + r.hoTen + " (" + r.maThe + ") mượn và đặt trước sách?",
                    locked ? "Mở khóa" : "Khóa", () -> model.setLocked(r, !locked)));
                row.primary("Sửa", true, v -> openForm(r));
            }
        }, null, "Không có bạn đọc phù hợp.", "bạn đọc");
        PagedListViewModel.State<ReaderDto> s = model.state().getValue();
        screen.enableSearch("Mã thẻ, họ tên, lớp", s.keyword, model::search);
        screen.enableAdd("Thêm bạn đọc", () -> openForm(null));
    }

    private void openForm(ReaderDto r) {
        Intent intent = new Intent(this, ReaderFormActivity.class);
        if (r != null) intent.putExtra(ReaderFormActivity.EXTRA_READER, new Gson().toJson(r));
        startActivity(intent);
    }
}
