package com.teamfifai.libraryadmin.ui.catalog.manage;

import android.content.Intent;
import android.os.Bundle;

import androidx.lifecycle.ViewModelProvider;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.BookDto;
import com.teamfifai.libraryadmin.ui.common.ManageListActivity;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;
import com.teamfifai.libraryadmin.ui.common.RowAdapter;
import com.teamfifai.libraryadmin.ui.common.Ui;

/** Màn 9: quản lý nhan đề. Thêm, sửa; mở danh sách bản theo mã cá biệt. */
public class ManageBooksActivity extends ManageListActivity<BookDto> {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        ManageBooksViewModel model = new ViewModelProvider(this).get(ManageBooksViewModel.class);
        openList(R.string.manage_books_title, model, new RowAdapter<BookDto>() {
            @Override
            protected void bind(Row row, BookDto b) {
                row.title.setText(b.nhanDe);
                boolean has = b.soBanRanh > 0;
                Ui.badge(row.badge, "Rảnh: " + b.soBanRanh, has ? R.color.ok_bg : R.color.neutral_bg,
                    has ? R.color.ok_text : R.color.muted);
                row.subtitle.setText(b.tacGia);
                row.meta.setText("NXB: " + (b.nxb == null ? "chưa có" : b.nxb) + " · Năm: "
                    + (b.namXb == null ? "chưa có" : b.namXb) + "\nISBN: " + (b.isbn == null ? "chưa có" : b.isbn));
                row.secondary("Sửa", true, v -> openForm(b));
                row.primary("Bản sách", true, v -> startActivity(
                    new Intent(ManageBooksActivity.this, CopiesActivity.class)
                        .putExtra(CopiesActivity.EXTRA_SACH_ID, b.id)
                        .putExtra(CopiesActivity.EXTRA_NHAN_DE, b.nhanDe)));
            }
        }, null, "Không có sách phù hợp.", "nhan đề");
        PagedListViewModel.State<BookDto> s = model.state().getValue();
        screen.enableSearch("Nhan đề hoặc tác giả", s.keyword, model::search);
        screen.enableAdd("Thêm sách", () -> openForm(null));
    }

    private void openForm(BookDto book) {
        Intent intent = new Intent(this, BookFormActivity.class);
        if (book != null) intent.putExtra(BookFormActivity.EXTRA_BOOK, new Gson().toJson(book));
        startActivity(intent);
    }
}
