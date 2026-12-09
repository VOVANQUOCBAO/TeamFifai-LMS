package com.teamfifai.libraryadmin.ui.loans;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.google.gson.Gson;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.ReturnResultDto;
import com.teamfifai.libraryadmin.ui.common.StaffActivity;
import com.teamfifai.libraryadmin.ui.common.Ui;
import com.teamfifai.libraryadmin.ui.reservations.ReservationsActivity;
import com.teamfifai.libraryadmin.util.FinePolicy;
import com.teamfifai.libraryadmin.util.Formatters;

/**
 * Màn 5: nhận trả. Xác nhận trước khi gửi (không hoàn tác được), khóa nút khi đang gửi, hiện kết quả đọc lại
 * được: số ngày quá hạn, tiền phạt kèm cách tính theo bậc (từ chiTiet backend trả), và lượt được giữ bản 48 giờ.
 */
public class ReturnActivity extends StaffActivity {
    public static final String EXTRA_LOAN_JSON = "loanJson";

    private ReturnViewModel viewModel;
    private LoanDto loan;
    private RadioGroup rgCondition;
    private Button btnReturn;
    private ProgressBar progress;
    private TextView txtResult;
    private View afterBox;
    private Button btnQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        loan = new Gson().fromJson(getIntent().getStringExtra(EXTRA_LOAN_JSON), LoanDto.class);
        if (loan == null || loan.id == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_return);
        bindDemoBanner();
        setTitle(R.string.return_title);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        rgCondition = findViewById(R.id.rgCondition);
        btnReturn = findViewById(R.id.btnReturn);
        progress = findViewById(R.id.progress);
        txtResult = findViewById(R.id.txtResult);
        afterBox = findViewById(R.id.afterBox);
        btnQueue = findViewById(R.id.btnQueue);

        ((TextView) findViewById(R.id.txtLoanTitle)).setText(loan.nhanDe);
        ((TextView) findViewById(R.id.txtLoanInfo)).setText(
            "Bạn đọc: " + loan.readerLabel()
                + "\nBản: " + loan.maCaBiet + (loan.viTriKe == null ? "" : " · kệ " + loan.viTriKe)
                + "\nMượn lúc: " + Formatters.vnDateTime(loan.muonLuc)
                + "\nHạn trả: " + Formatters.vnDateTime(loan.hanTra)
                + " · gia hạn " + loan.soLanGiaHan + "/" + FinePolicy.MAX_RENEWALS);
        TextView preview = findViewById(R.id.txtPreview);
        if (loan.isOverdue()) {
            preview.setVisibility(View.VISIBLE);
            preview.setText("Nếu nhận trả hôm nay, quá hạn "
                + FinePolicy.explain(loan.soNgayQuaHan, FinePolicy.breakdown(loan.soNgayQuaHan),
                FinePolicy.amount(loan.soNgayQuaHan))
                + "\nSố chính thức do máy chủ tính lúc nhận trả.");
        }

        viewModel = new ViewModelProvider(this).get(ReturnViewModel.class);
        rgCondition.check(idFor(viewModel.state().getValue().tinhTrang));
        rgCondition.setOnCheckedChangeListener((group, id) -> viewModel.selectCondition(conditionFor(id)));
        btnReturn.setOnClickListener(v -> confirm());
        findViewById(R.id.btnDone).setOnClickListener(v -> finish());
        btnQueue.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReservationsActivity.class);
            intent.putExtra(ReservationsActivity.EXTRA_SACH_ID, loan.sachId);
            intent.putExtra(ReservationsActivity.EXTRA_NHAN_DE, loan.nhanDe);
            startActivity(intent);
        });
        viewModel.state().observe(this, this::render);
    }

    private void confirm() {
        String tinhTrang = viewModel.state().getValue().tinhTrang;
        String condition = "TOT".equals(tinhTrang) ? "" : "\nTình trạng ghi nhận: " + labelFor(tinhTrang)
            + " (bản sẽ không cho mượn và không giữ cho người đặt trước).";
        Ui.confirm(this, "Xác nhận nhận trả",
            "Nhận trả bản " + loan.maCaBiet + " cho bạn đọc " + loan.readerLabel() + "?" + condition
                + "\nThao tác này không hoàn tác được.",
            "Nhận trả", () -> viewModel.submit(loan.id));
    }

    private void render(ReturnViewModel.State s) {
        if (s.error != null && handleAuthError(s.error)) return;
        boolean done = s.result != null;
        btnReturn.setEnabled(!s.submitting && !done && loan.isOpen());
        for (int i = 0; i < rgCondition.getChildCount(); i++) {
            rgCondition.getChildAt(i).setEnabled(!s.submitting && !done && loan.isOpen());
        }
        progress.setVisibility(s.submitting ? View.VISIBLE : View.GONE);
        afterBox.setVisibility(done ? View.VISIBLE : View.GONE);
        if (done) {
            Ui.result(txtResult, describe(s.result), true);
            btnQueue.setVisibility(s.result.giuCho != null ? View.VISIBLE : View.GONE);
            setResult(RESULT_OK);
        } else if (s.error != null) {
            Ui.result(txtResult, s.error.userMessage(), false);
        } else if (!loan.isOpen()) {
            Ui.result(txtResult, "Phiếu này đã được trả lúc " + Formatters.vnDateTime(loan.traLuc) + ".", false);
        } else {
            Ui.result(txtResult, null, true);
        }
    }

    private static String describe(ReturnResultDto r) {
        StringBuilder text = new StringBuilder("Đã nhận trả");
        if (r.phieu != null && r.phieu.traLuc != null) text.append(" lúc ").append(Formatters.vnDateTime(r.phieu.traLuc));
        text.append('.');
        if (r.phat != null) {
            text.append("\nQuá hạn ").append(r.phat.soNgayQuaHan).append(" ngày · phạt ")
                .append(Formatters.vnd(r.phat.soTien))
                .append("\n").append(FinePolicy.explain(r.phat.soNgayQuaHan, r.phat.chiTiet, r.phat.soTien))
                .append(r.phat.daThu ? "" : "\nKhoản phạt chưa thu: thu ở màn Thu phạt.");
        } else {
            text.append("\nTrả đúng hạn: không phát sinh phạt.");
        }
        if (r.giuCho != null) {
            text.append("\nĐã giữ bản cho bạn đọc ").append(r.giuCho.maThe).append(" · ").append(r.giuCho.hoTen)
                .append(" đến ").append(Formatters.vnDateTime(r.giuCho.giuDenLuc))
                .append(" (").append(FinePolicy.HOLD_HOURS).append(" giờ).");
        }
        return text.toString();
    }

    private static int idFor(String tinhTrang) {
        if ("HONG".equals(tinhTrang)) return R.id.rbHong;
        if ("MAT".equals(tinhTrang)) return R.id.rbMat;
        return R.id.rbTot;
    }

    private static String conditionFor(int id) {
        if (id == R.id.rbHong) return "HONG";
        if (id == R.id.rbMat) return "MAT";
        return "TOT";
    }

    private static String labelFor(String tinhTrang) {
        return "HONG".equals(tinhTrang) ? "Hỏng" : "MAT".equals(tinhTrang) ? "Mất" : "Tốt";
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
