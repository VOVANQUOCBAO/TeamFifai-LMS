package com.teamfifai.libraryadmin.ui.catalog.categories;

import android.os.Bundle;
import android.text.InputType;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.data.dto.CategoryDto;
import com.teamfifai.libraryadmin.ui.common.FormActivity;

/** Thêm/sửa phân loại. */
public class CategoryFormActivity extends FormActivity {
    static final String EXTRA_CATEGORY = "category";
    private CategoryDto category;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String json = getIntent().getStringExtra(EXTRA_CATEGORY);
        category = json == null ? new CategoryDto() : new Gson().fromJson(json, CategoryDto.class);
        openForm(savedInstanceState, json == null ? "Thêm phân loại" : "Sửa phân loại", json != null);
    }

    @Override
    protected void buildFields() {
        text("ma", "Mã phân loại * (ví dụ CNTT)", category.ma,
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS,
            v -> v.isEmpty() ? "Nhập mã phân loại." : v.length() > 20 ? "Mã tối đa 20 ký tự." : null);
        text("ten", "Tên phân loại *", category.ten, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
            required("Nhập tên phân loại."));
    }

    @Override
    protected void save() {
        form.<CategoryDto>submit(cb -> form.repository.saveCategory(category.id, body(), cb),
            editing ? "Đã cập nhật phân loại." : "Đã thêm phân loại.");
    }
}
