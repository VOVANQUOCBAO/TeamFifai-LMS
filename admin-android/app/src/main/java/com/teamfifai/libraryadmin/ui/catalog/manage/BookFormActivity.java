package com.teamfifai.libraryadmin.ui.catalog.manage;

import android.os.Bundle;
import android.text.InputType;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.data.dto.BookDetailDto;
import com.teamfifai.libraryadmin.data.dto.BookDto;
import com.teamfifai.libraryadmin.data.dto.CategoryDto;
import com.teamfifai.libraryadmin.data.dto.DeletedDto;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.ui.common.FormActivity;
import com.teamfifai.libraryadmin.ui.common.Ui;

import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Thêm/sửa nhan đề: nhan đề, tác giả, phân loại, nhà xuất bản, năm, ISBN. */
public class BookFormActivity extends FormActivity {
    static final String EXTRA_BOOK = "book";
    private static final int WORDS = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
    private BookDto book;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String json = getIntent().getStringExtra(EXTRA_BOOK);
        book = json == null ? new BookDto() : new Gson().fromJson(json, BookDto.class);
        if (openForm(savedInstanceState, json == null ? "Thêm sách" : "Sửa sách", json != null)) loadCategories();
    }

    @Override
    protected void buildFields() {
        text("nhanDe", "Nhan đề *", book.nhanDe, WORDS, required("Nhập nhan đề."));
        text("tacGia", "Tác giả *", book.tacGia, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
            required("Nhập tác giả."));
        choice("phanLoaiId", "Phân loại *", book.phanLoaiId, new LinkedHashMap<>(), required("Chọn phân loại."));
        text("nxb", "Nhà xuất bản", book.nxb, WORDS, null);
        int max = Calendar.getInstance().get(Calendar.YEAR) + 1;
        text("namXb", "Năm xuất bản", book.namXb == null ? "" : String.valueOf(book.namXb), InputType.TYPE_CLASS_NUMBER,
            v -> v.isEmpty() || (v.matches("\\d{4}") && Integer.parseInt(v) >= 1000 && Integer.parseInt(v) <= max)
                ? null : "Năm phải từ 1000 đến " + max + ".");
        text("isbn", "ISBN", book.isbn, InputType.TYPE_CLASS_TEXT,
            v -> v.isEmpty() || v.matches("[0-9Xx-]{10,20}") ? null : "ISBN gồm 10–20 chữ số hoặc dấu gạch ngang.");
    }

    private void loadCategories() {
        form.repository.listCategories(new LibraryRepository.Callback<List<CategoryDto>>() {
            @Override
            public void onSuccess(List<CategoryDto> value) {
                if (isDestroyed()) return;
                Map<String, String> options = new LinkedHashMap<>();
                for (CategoryDto c : value) options.put(c.id, c.ten);
                setOptions("phanLoaiId", options);
            }

            @Override
            public void onError(AppError error) {
                if (isDestroyed() || handleAuthError(error)) return;
                Ui.snack(BookFormActivity.this, "Chưa tải được phân loại: " + error.userMessage());
            }
        });
    }

    @Override
    protected void save() {
        Map<String, Object> body = body();
        String year = value("namXb");
        if (!year.isEmpty()) body.put("namXb", Integer.parseInt(year));
        form.<BookDetailDto>submit(cb -> form.repository.saveBook(book.id, body, cb),
            editing ? "Đã cập nhật sách." : "Đã thêm sách. Hãy thêm bản sách để cho mượn.");
    }

    @Override
    protected String deleteQuestion() {
        return "Xóa “" + book.nhanDe + "” cùng các bản chưa từng cho mượn? Thao tác này không hoàn tác được.";
    }

    @Override
    protected void delete() {
        form.<DeletedDto>submit(cb -> form.repository.deleteBook(book.id, cb), "Đã xóa sách.");
    }
}
