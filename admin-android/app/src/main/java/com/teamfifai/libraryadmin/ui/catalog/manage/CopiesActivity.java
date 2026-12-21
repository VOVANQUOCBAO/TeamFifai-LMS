package com.teamfifai.libraryadmin.ui.catalog.manage;

import android.content.Intent;
import android.os.Bundle;

import androidx.lifecycle.ViewModelProvider;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.BookCopyDto;
import com.teamfifai.libraryadmin.ui.common.ManageListActivity;
import com.teamfifai.libraryadmin.ui.common.RowAdapter;
import com.teamfifai.libraryadmin.ui.common.Ui;

/** Màn 10: từng bản của một nhan đề theo mã cá biệt, vị trí kệ, tình trạng. */
public class CopiesActivity extends ManageListActivity<BookCopyDto> {
    static final String EXTRA_SACH_ID = "sachId";
    static final String EXTRA_NHAN_DE = "nhanDe";
    private String sachId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        sachId = getIntent().getStringExtra(EXTRA_SACH_ID);
        CopiesViewModel model = new ViewModelProvider(this).get(CopiesViewModel.class);
        openList(R.string.copies_title, model, new RowAdapter<BookCopyDto>() {
            @Override
            protected void bind(Row row, BookCopyDto c) {
                row.title.setText(c.maCaBiet);
                boolean ok = c.isAvailable();
                boolean bad = "HONG".equals(c.trangThai);
                Ui.badge(row.badge, stateText(c.trangThai), ok ? R.color.ok_bg : bad ? R.color.error_bg : R.color.info_bg,
                    ok ? R.color.ok_text : bad ? R.color.error_text : R.color.info_text);
                row.subtitle.setText("Kệ " + c.viTriKe);
                row.meta.setText("Tình trạng: " + CopyFormActivity.CONDITIONS.get(c.tinhTrang));
                row.primary("Sửa", true, v -> openForm(c));
            }
        }, sachId, "Nhan đề này chưa có bản nào. Bấm “Thêm bản”.", "bản");
        if (getSupportActionBar() != null) getSupportActionBar().setSubtitle(getIntent().getStringExtra(EXTRA_NHAN_DE));
        screen.enableAdd("Thêm bản", () -> openForm(null));
    }

    private static String stateText(String state) {
        switch (state) {
            case "RANH": return "Còn trên kệ";
            case "DANG_MUON": return "Đang mượn";
            case "GIU_CHO": return "Đang giữ chỗ";
            default: return "Không cho mượn";
        }
    }

    private void openForm(BookCopyDto copy) {
        Intent intent = new Intent(this, CopyFormActivity.class).putExtra(EXTRA_SACH_ID, sachId);
        if (copy != null) intent.putExtra(CopyFormActivity.EXTRA_COPY, new Gson().toJson(copy));
        startActivity(intent);
    }
}
