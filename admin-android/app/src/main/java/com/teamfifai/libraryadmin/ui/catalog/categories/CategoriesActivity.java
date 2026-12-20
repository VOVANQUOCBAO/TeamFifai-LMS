package com.teamfifai.libraryadmin.ui.catalog.categories;

import android.content.Intent;
import android.os.Bundle;

import androidx.lifecycle.ViewModelProvider;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.CategoryDto;
import com.teamfifai.libraryadmin.ui.common.ManageListActivity;
import com.teamfifai.libraryadmin.ui.common.RowAdapter;
import com.teamfifai.libraryadmin.ui.common.Ui;

/** Phân loại sách (chỉ ADMIN): xem số nhan đề, thêm, sửa, xóa phân loại trống. */
public class CategoriesActivity extends ManageListActivity<CategoryDto> {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        CategoriesViewModel model = new ViewModelProvider(this).get(CategoriesViewModel.class);
        openList(R.string.categories_title, model, new RowAdapter<CategoryDto>() {
            @Override
            protected void bind(Row row, CategoryDto c) {
                row.title.setText(c.ten);
                Ui.badge(row.badge, c.ma, R.color.info_bg, R.color.info_text);
                row.subtitle.setText(c.soNhanDe + " nhan đề");
                row.meta.setText(c.soNhanDe > 0 ? "Đang có sách nên không xóa được" : "Chưa có sách");
                row.secondary("Xóa", !busy && c.soNhanDe == 0, v -> Ui.confirm(CategoriesActivity.this, "Xác nhận xóa",
                    "Xóa phân loại “" + c.ten + "”?", "Xóa", () -> model.delete(c)));
                row.primary("Sửa", true, v -> openForm(c));
            }
        }, null, "Chưa có phân loại.", "phân loại");
        screen.enableAdd("Thêm phân loại", () -> openForm(null));
    }

    private void openForm(CategoryDto c) {
        Intent intent = new Intent(this, CategoryFormActivity.class);
        if (c != null) intent.putExtra(CategoryFormActivity.EXTRA_CATEGORY, new Gson().toJson(c));
        startActivity(intent);
    }
}
