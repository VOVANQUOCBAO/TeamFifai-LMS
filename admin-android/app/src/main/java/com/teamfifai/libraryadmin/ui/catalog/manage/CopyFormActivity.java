package com.teamfifai.libraryadmin.ui.catalog.manage;

import android.os.Bundle;
import android.text.InputType;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.data.dto.BookCopyDto;
import com.teamfifai.libraryadmin.data.dto.DeletedDto;
import com.teamfifai.libraryadmin.ui.common.FormActivity;

import java.util.LinkedHashMap;
import java.util.Map;

/** Thêm/sửa một bản sách: mã cá biệt, vị trí kệ, tình trạng. */
public class CopyFormActivity extends FormActivity {
    static final String EXTRA_COPY = "copy";
    static final Map<String, String> CONDITIONS = new LinkedHashMap<>();

    static {
        CONDITIONS.put("TOT", "Tốt");
        CONDITIONS.put("HONG", "Hỏng");
        CONDITIONS.put("MAT", "Mất");
    }

    private BookCopyDto copy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String json = getIntent().getStringExtra(EXTRA_COPY);
        copy = json == null ? new BookCopyDto() : new Gson().fromJson(json, BookCopyDto.class);
        openForm(savedInstanceState, json == null ? "Thêm bản sách" : "Sửa bản sách", json != null);
    }

    @Override
    protected void buildFields() {
        int caps = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS;
        text("maCaBiet", "Mã cá biệt * (ví dụ BS0701)", copy.maCaBiet, caps, required("Nhập mã cá biệt."));
        text("viTriKe", "Vị trí kệ * (ví dụ A1-03)", copy.viTriKe, caps, required("Nhập vị trí kệ."));
        choice("tinhTrang", "Tình trạng *", copy.tinhTrang == null ? "TOT" : copy.tinhTrang, CONDITIONS,
            required("Chọn tình trạng."));
    }

    @Override
    protected void save() {
        String sachId = getIntent().getStringExtra(CopiesActivity.EXTRA_SACH_ID);
        form.<BookCopyDto>submit(cb -> form.repository.saveCopy(sachId, copy.id, body(), cb),
            editing ? "Đã cập nhật bản sách." : "Đã thêm bản sách.");
    }

    @Override
    protected String deleteQuestion() {
        return "Xóa bản " + copy.maCaBiet + "? Chỉ xóa được bản chưa từng cho mượn.";
    }

    @Override
    protected void delete() {
        form.<DeletedDto>submit(cb -> form.repository.deleteCopy(copy.id, cb), "Đã xóa bản sách.");
    }
}
