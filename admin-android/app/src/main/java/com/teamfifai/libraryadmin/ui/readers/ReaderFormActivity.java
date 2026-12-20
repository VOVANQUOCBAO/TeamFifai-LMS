package com.teamfifai.libraryadmin.ui.readers;

import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.data.dto.DeletedDto;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;
import com.teamfifai.libraryadmin.ui.common.FormActivity;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Thêm/sửa bạn đọc; thêm mới thì tạo luôn tài khoản để đăng nhập app Flutter. */
public class ReaderFormActivity extends FormActivity {
    static final String EXTRA_READER = "reader";
    private ReaderDto reader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String json = getIntent().getStringExtra(EXTRA_READER);
        reader = json == null ? new ReaderDto() : new Gson().fromJson(json, ReaderDto.class);
        openForm(savedInstanceState, json == null ? "Thêm bạn đọc" : "Sửa bạn đọc", json != null);
    }

    @Override
    protected void buildFields() {
        text("maThe", "Mã thẻ * (ví dụ BD0201)", reader.maThe,
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS, required("Nhập mã thẻ."));
        text("hoTen", "Họ tên *", reader.hoTen, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
            required("Nhập họ tên."));
        text("lopKhoa", "Lớp / khoa *", reader.lopKhoa, InputType.TYPE_CLASS_TEXT, required("Nhập lớp hoặc khoa."));
        date("hanThe", "Hạn thẻ * (chạm để chọn)", reader.hanThe, required("Chọn hạn thẻ."));
        text("gioiHanMuon", "Số cuốn được mượn cùng lúc *",
            String.valueOf(reader.gioiHanMuon == null ? 3 : reader.gioiHanMuon), InputType.TYPE_CLASS_NUMBER,
            v -> v.matches("\\d{1,2}") && Integer.parseInt(v) >= 1 && Integer.parseInt(v) <= 20
                ? null : "Nhập số từ 1 đến 20.");
        if (editing) return;
        note("Email và mật khẩu dùng để bạn đọc đăng nhập app Flutter.");
        text("email", "Email đăng nhập *", "",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            v -> Patterns.EMAIL_ADDRESS.matcher(v).matches() ? null : "Email chưa đúng định dạng.");
        text("matKhau", "Mật khẩu ban đầu *", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
            v -> v.length() < 8 ? "Mật khẩu cần ít nhất 8 ký tự."
                : v.getBytes(StandardCharsets.UTF_8).length > 72 ? "Mật khẩu quá dài." : null);
    }

    @Override
    protected void save() {
        Map<String, Object> body = body();
        body.put("gioiHanMuon", Integer.parseInt(value("gioiHanMuon")));
        form.<ReaderDto>submit(cb -> form.repository.saveReader(reader.id, body, cb),
            editing ? "Đã cập nhật bạn đọc." : "Đã thêm bạn đọc và tài khoản đăng nhập.");
    }

    @Override
    protected String deleteQuestion() {
        return "Xóa " + reader.hoTen + " (" + reader.maThe + ") và tài khoản đăng nhập? "
            + "Bạn đọc đã có lịch sử mượn thì chỉ khóa thẻ được.";
    }

    @Override
    protected void delete() {
        form.<DeletedDto>submit(cb -> form.repository.deleteReader(reader.id, cb), "Đã xóa bạn đọc.");
    }
}
