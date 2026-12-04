
package com.teamfifai.libraryadmin.ui.loans;

import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.teamfifai.libraryadmin.data.api.ApiClient;
import com.teamfifai.libraryadmin.data.dto.ApiResponse;
import com.teamfifai.libraryadmin.data.dto.CreateLoanRequestDto;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;
import com.teamfifai.libraryadmin.session.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoansActivity extends AppCompatActivity {

    private RecyclerView rvLoans;
    private TextView tvStatus;
    private TextView tvEmpty;
    private Button btnAdd;

    private LoanAdapter adapter;
    private SessionManager session;

    private final List<LoanDto> createdLoans = new ArrayList<>();

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.rgb(35, 48, 75));
        t.setPadding(0, dp(6), 0, dp(6));
        return t;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(20));
        root.setBackgroundColor(Color.rgb(245, 246, 250));

        root.addView(text("QUẢN LÝ MƯỢN / TRẢ", 23));
        root.addView(text("Tạo phiếu mượn sách", 16));

        tvStatus = text(
                "Backend chưa cung cấp API lấy toàn bộ phiếu mượn cho nhân viên.",
                14
        );
        root.addView(tvStatus);

        btnAdd = new Button(this);
        btnAdd.setText("Tạo phiếu mượn");
        root.addView(btnAdd);

        btnAdd.setOnClickListener(v -> showAddDialog());

        root.addView(text("Phiếu vừa tạo trong phiên này", 18));

        tvEmpty = text(
                "Chưa có phiếu nào được tạo trong phiên này.",
                14
        );
        root.addView(tvEmpty);

        rvLoans = new RecyclerView(this);
        rvLoans.setLayoutManager(new LinearLayoutManager(this));

        adapter = new LoanAdapter();
        rvLoans.setAdapter(adapter);

        root.addView(
                rvLoans,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        setContentView(root);

        render();
    }

    private void showAddDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), 0, dp(20), 0);

        TextView selectedReader = new TextView(this);
        selectedReader.setText("Chưa chọn bạn đọc");
        selectedReader.setTextSize(15);
        selectedReader.setTextColor(Color.DKGRAY);
        selectedReader.setPadding(0, dp(12), 0, dp(12));
        form.addView(selectedReader);

        Button btnChooseReader = new Button(this);
        btnChooseReader.setText("Chọn bạn đọc");
        form.addView(btnChooseReader);

        EditText copyId = new EditText(this);
        copyId.setHint("ID bản sách (UUID)");
        copyId.setSingleLine(true);
        form.addView(copyId);

        String[] selectedReaderId = {null};

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Tạo phiếu mượn")
                .setView(form)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Tạo", null)
                .create();

        btnChooseReader.setOnClickListener(v ->
                loadReaders(selectedReader, selectedReaderId));

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> {

                            String banSachId =
                                    copyId.getText().toString().trim();

                            if (selectedReaderId[0] == null) {
                                Toast.makeText(this,
                                        "Vui lòng chọn bạn đọc",
                                        Toast.LENGTH_SHORT).show();
                                return;
                            }

                            if (banSachId.isEmpty()) {
                                copyId.setError(
                                        "Vui lòng nhập ID bản sách"
                                );
                                return;
                            }

                            createLoan(
                                    selectedReaderId[0],
                                    banSachId,
                                    dialog
                            );
                        })
        );

        dialog.show();
    }

    private void loadReaders(
            TextView selectedReader,
            String[] selectedReaderId) {

        String token = session.getToken();

        if (token == null || token.trim().isEmpty()) {
            Toast.makeText(this,
                    "Phiên đăng nhập đã hết hạn",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvStatus.setText("Đang tải danh sách bạn đọc...");

        ApiClient.getReaderApi().getReaders(
                "Bearer " + token,
                null,
                1,
                100
        ).enqueue(new Callback<ApiResponse<List<ReaderDto>>>() {

            @Override
            public void onResponse(
                    Call<ApiResponse<List<ReaderDto>>> call,
                    Response<ApiResponse<List<ReaderDto>>> response) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (!response.isSuccessful()
                        || response.body() == null
                        || response.body().data == null) {

                    tvStatus.setText(
                            "Không thể tải danh sách bạn đọc. Mã lỗi: "
                                    + response.code()
                    );

                    Toast.makeText(LoansActivity.this,
                            "Backend chưa trả về danh sách bạn đọc",
                            Toast.LENGTH_LONG).show();
                    return;
                }

                List<ReaderDto> readers = response.body().data;

                if (readers.isEmpty()) {
                    tvStatus.setText("Chưa có bạn đọc");

                    Toast.makeText(LoansActivity.this,
                            "Danh sách bạn đọc đang trống",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                List<ReaderDto> validReaders = new ArrayList<>();
                List<String> labels = new ArrayList<>();

                for (ReaderDto reader : readers) {
                    if (reader == null || reader.id == null
                            || reader.id.trim().isEmpty()) {
                        continue;
                    }

                    validReaders.add(reader);

                    String name = reader.hoTen == null
                            ? "Chưa có họ tên" : reader.hoTen;

                    String card = reader.maThe == null
                            ? "Chưa có mã thẻ" : reader.maThe;

                    labels.add(name + " - " + card);
                }

                if (validReaders.isEmpty()) {
                    tvStatus.setText(
                            "Không có dữ liệu bạn đọc hợp lệ"
                    );
                    return;
                }

                String[] items = labels.toArray(new String[0]);

                new AlertDialog.Builder(LoansActivity.this)
                        .setTitle("Chọn bạn đọc")
                        .setItems(items, (dialog, which) -> {
                            ReaderDto reader = validReaders.get(which);

                            selectedReaderId[0] = reader.id;

                            selectedReader.setText(
                                    "Bạn đọc: " + reader.hoTen
                                            + "\nMã thẻ: " + reader.maThe
                            );
                        })
                        .setNegativeButton("Đóng", null)
                        .show();

                tvStatus.setText(
                        "Đã tải " + validReaders.size() + " bạn đọc"
                );
            }

            @Override
            public void onFailure(
                    Call<ApiResponse<List<ReaderDto>>> call,
                    Throwable t) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                tvStatus.setText("Không thể kết nối Backend");

                Toast.makeText(LoansActivity.this,
                        "Lỗi kết nối: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void createLoan(
            String banDocId,
            String banSachId,
            AlertDialog dialog) {

        String token = session.getToken();

        if (token == null || token.trim().isEmpty()) {
            Toast.makeText(this,
                    "Phiên đăng nhập đã hết hạn",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnAdd.setEnabled(false);
        tvStatus.setText("Đang gửi yêu cầu tạo phiếu...");

        CreateLoanRequestDto request =
                new CreateLoanRequestDto(banDocId, banSachId);

        ApiClient.getLoanApi().createLoan(
                "Bearer " + token,
                request
        ).enqueue(new Callback<ApiResponse<LoanDto>>() {

            @Override
            public void onResponse(
                    Call<ApiResponse<LoanDto>> call,
                    Response<ApiResponse<LoanDto>> response) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                btnAdd.setEnabled(true);

                if (response.isSuccessful()
                        && response.body() != null
                        && response.body().data != null) {

                    LoanDto loan = response.body().data;
                    createdLoans.add(0, loan);

                    render();

                    tvStatus.setText(
                            "Tạo phiếu mượn thành công."
                    );

                    dialog.dismiss();

                    Toast.makeText(LoansActivity.this,
                            "Đã tạo phiếu mượn",
                            Toast.LENGTH_SHORT).show();

                } else {
                    String message = "Không thể tạo phiếu. Mã lỗi: "
                            + response.code();

                    if (response.body() != null
                            && response.body().error != null
                            && response.body().error.message != null) {
                        message = response.body().error.message;
                    }

                    tvStatus.setText(message);

                    Toast.makeText(LoansActivity.this,
                            message,
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(
                    Call<ApiResponse<LoanDto>> call,
                    Throwable t) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                btnAdd.setEnabled(true);
                tvStatus.setText("Không thể kết nối Backend.");

                Toast.makeText(LoansActivity.this,
                        "Lỗi kết nối: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void render() {
        adapter.setData(createdLoans);

        if (createdLoans.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvLoans.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvLoans.setVisibility(View.VISIBLE);
        }
    }
}
