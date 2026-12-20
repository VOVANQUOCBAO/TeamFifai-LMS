package com.teamfifai.libraryadmin.ui.common;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputLayout;
import com.teamfifai.libraryadmin.R;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Form thêm/sửa dùng chung cho sách, bản sách, bạn đọc, phân loại. Lớp con khai báo ô nhập và lệnh gửi;
 * lớp này lo kiểm tra hợp lệ, báo lỗi ngay tại ô, giữ dữ liệu đang nhập khi xoay màn hình, trạng thái đang lưu
 * và hộp thoại xác nhận trước khi xóa (yêu cầu C.1 mục 5, 6, 8, 9).
 */
public abstract class FormActivity extends StaffActivity {
    /** Trả null nếu hợp lệ, ngược lại là câu báo lỗi. */
    protected interface Check {
        String validate(String value);
    }

    private static final class Field {
        final TextInputLayout box;
        final EditText input;
        final Check check;
        /** Ô chọn: giá trị gửi lên máy chủ → nhãn; ô chữ: null. */
        Map<String, String> options;
        boolean isDate;
        String chosen = "";

        Field(TextInputLayout box, Check check) {
            this.box = box;
            this.input = box.getEditText();
            this.check = check;
        }
    }

    protected FormViewModel form;
    protected boolean editing;
    private final Map<String, Field> fields = new LinkedHashMap<>();
    private ViewGroup container;
    private Bundle restored;
    private TextView txtResult;

    /** Khai báo ô nhập bằng text(), choice(), date(). */
    protected abstract void buildFields();

    protected abstract void save();

    /** Câu hỏi trước khi xóa; null nếu form không có nút xóa. */
    protected String deleteQuestion() {
        return null;
    }

    protected void delete() {
    }

    protected boolean openForm(Bundle savedInstanceState, String title, boolean isEditing) {
        if (!requireStaffSession()) return false;
        setContentView(R.layout.activity_form);
        bindDemoBanner();
        setTitle(title);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        editing = isEditing;
        restored = savedInstanceState;
        form = new ViewModelProvider(this).get(FormViewModel.class);
        container = findViewById(R.id.fields);
        txtResult = findViewById(R.id.txtResult);
        buildFields();

        Button save = findViewById(R.id.btnSave);
        Button delete = findViewById(R.id.btnDelete);
        save.setOnClickListener(v -> {
            if (validate()) save();
        });
        String question = isEditing && session.isAdmin() ? deleteQuestion() : null;
        if (question != null) {
            delete.setVisibility(View.VISIBLE);
            delete.setOnClickListener(v -> Ui.confirm(this, "Xác nhận xóa", question, "Xóa", this::delete));
        }
        form.busy().observe(this, busy -> {
            findViewById(R.id.progress).setVisibility(busy ? View.VISIBLE : View.GONE);
            save.setEnabled(!busy);
            delete.setEnabled(!busy);
            if (busy) Ui.result(txtResult, null, true);
        });
        form.result().observe(this, event -> {
            Notice n = event.take();
            if (n == null) return;
            if (n.error != null && handleAuthError(n.error)) return;
            if (n.ok) {
                Toast.makeText(this, n.text, Toast.LENGTH_LONG).show();
                finish();
            } else {
                Ui.result(txtResult, n.text, false);
            }
        });
        return true;
    }

    protected void note(String text) {
        TextView note = findViewById(R.id.txtNote);
        note.setText(text);
        note.setVisibility(View.VISIBLE);
    }

    protected void text(String key, String label, String initial, int inputType, Check check) {
        Field f = add(key, label, R.layout.item_form_text, check);
        if ((inputType & InputType.TYPE_MASK_VARIATION) == InputType.TYPE_TEXT_VARIATION_PASSWORD) {
            f.box.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        }
        f.input.setInputType(inputType);
        f.input.setText(initial(key, initial));
        f.input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                f.box.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    protected void choice(String key, String label, String initial, Map<String, String> options, Check check) {
        Field f = add(key, label, R.layout.item_form_choice, check);
        f.chosen = initial(key, initial);
        setOptions(key, options);
    }

    /** options: giá trị → nhãn. Gọi lại khi danh sách tải xong từ máy chủ. */
    protected void setOptions(String key, Map<String, String> options) {
        Field f = fields.get(key);
        f.options = options;
        List<String> values = new ArrayList<>(options.keySet());
        AutoCompleteTextView view = (AutoCompleteTextView) f.input;
        view.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1,
            new ArrayList<>(options.values())));
        String label = options.get(f.chosen);
        view.setText(label == null ? "" : label, false);
        view.setOnItemClickListener((parent, v, position, id) -> {
            f.chosen = values.get(position);
            f.box.setError(null);
        });
    }

    /** Ngày lưu dạng yyyy-MM-dd, hiển thị dd/MM/yyyy, chọn bằng lịch. */
    protected void date(String key, String label, String initial, Check check) {
        Field f = add(key, label, R.layout.item_form_text, check);
        f.isDate = true;
        f.input.setInputType(InputType.TYPE_NULL);
        f.input.setFocusable(false);
        f.chosen = initial(key, initial);
        f.input.setText(displayDate(f.chosen));
        f.input.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            if (f.chosen.length() == 10) {
                c.set(Integer.parseInt(f.chosen.substring(0, 4)), Integer.parseInt(f.chosen.substring(5, 7)) - 1,
                    Integer.parseInt(f.chosen.substring(8)));
            }
            new DatePickerDialog(this, (picker, y, m, d) -> {
                f.chosen = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
                f.input.setText(displayDate(f.chosen));
                f.box.setError(null);
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });
    }

    public static String displayDate(String iso) {
        return iso == null || iso.length() != 10 ? ""
            : iso.substring(8) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
    }

    private Field add(String key, String label, int layout, Check check) {
        TextInputLayout box = (TextInputLayout) LayoutInflater.from(this).inflate(layout, container, false);
        box.setHint(label);
        container.addView(box);
        Field f = new Field(box, check);
        fields.put(key, f);
        return f;
    }

    private String initial(String key, String value) {
        String saved = restored == null ? null : restored.getString("field." + key);
        return saved != null ? saved : value == null ? "" : value;
    }

    protected String value(String key) {
        Field f = fields.get(key);
        return f.options != null || f.isDate ? f.chosen : f.input.getText().toString().trim();
    }

    /** Dữ liệu gửi đi: mọi ô theo đúng khóa JSON của máy chủ. */
    protected Map<String, Object> body() {
        Map<String, Object> body = new HashMap<>();
        for (String key : fields.keySet()) body.put(key, value(key));
        return body;
    }

    private boolean validate() {
        Field first = null;
        for (Map.Entry<String, Field> e : fields.entrySet()) {
            Field f = e.getValue();
            String error = f.check == null ? null : f.check.validate(value(e.getKey()));
            f.box.setError(error);
            if (error != null && first == null) first = f;
        }
        if (first != null) first.input.requestFocus();
        return first == null;
    }

    protected static Check required(String message) {
        return value -> value.isEmpty() ? message : null;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        for (String key : fields.keySet()) out.putString("field." + key, value(key));
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
