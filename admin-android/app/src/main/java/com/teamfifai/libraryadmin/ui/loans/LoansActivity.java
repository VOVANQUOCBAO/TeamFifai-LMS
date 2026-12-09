package com.teamfifai.libraryadmin.ui.loans;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.ui.common.ListScreen;
import com.teamfifai.libraryadmin.ui.common.Notice;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;
import com.teamfifai.libraryadmin.ui.common.StaffActivity;
import com.teamfifai.libraryadmin.ui.common.Ui;
import com.teamfifai.libraryadmin.ui.reservations.ReservationsActivity;
import com.teamfifai.libraryadmin.util.FinePolicy;
import com.teamfifai.libraryadmin.util.Formatters;

/**
 * Màn 4: danh sách phiếu mượn (RecyclerView + LoanAdapter), lọc Tất cả / Đang mượn / Quá hạn / Đã trả,
 * tìm theo mã thẻ, họ tên, mã cá biệt, nhan đề. Chạm một phiếu → chi tiết với Nhận trả, Gia hạn, Hàng đợi.
 */
public class LoansActivity extends StaffActivity {
    /** Bộ lọc mở sẵn, ví dụ QUA_HAN khi bấm ô "Quá hạn" ở trang chủ. */
    public static final String EXTRA_FILTER = "filter";

    private LoansViewModel viewModel;
    private LoanAdapter adapter;
    private ListScreen screen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        setContentView(R.layout.activity_list);
        bindDemoBanner();
        setTitle(R.string.loans_title);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        viewModel = new ViewModelProvider(this).get(LoansViewModel.class);
        viewModel.start(getIntent().getStringExtra(EXTRA_FILTER), null);
        PagedListViewModel.State<LoanDto> s = viewModel.state().getValue();

        screen = new ListScreen(this);
        adapter = new LoanAdapter(this::showDetail);
        screen.setup(adapter, viewModel::loadMore, viewModel::refresh);
        screen.addChip("Tất cả", null, s.filter, viewModel::setFilter);
        screen.addChip("Đang mượn", "DANG_MUON", s.filter, viewModel::setFilter);
        screen.addChip("Quá hạn", "QUA_HAN", s.filter, viewModel::setFilter);
        screen.addChip("Đã trả", "DA_TRA", s.filter, viewModel::setFilter);
        screen.enableSearch("Mã thẻ, họ tên, mã cá biệt, nhan đề", s.keyword, viewModel::search);

        viewModel.state().observe(this, this::render);
        viewModel.notices().observe(this, event -> {
            Notice n = event.take();
            if (n == null) return;
            if (n.error != null && handleAuthError(n.error)) return;
            Ui.snack(this, n.text);
        });
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        // Quay lại từ màn Nhận trả / Hàng đợi: lấy lại từ backend, không tự sửa trên UI.
        viewModel.refresh();
    }

    private void render(PagedListViewModel.State<LoanDto> s) {
        if (s.error != null && handleAuthError(s.error)) return;
        adapter.submit(s.items);
        boolean filtered = s.filter != null || !s.keyword.isEmpty();
        screen.render(s, filtered ? "Không có phiếu phù hợp bộ lọc." : "Chưa có phiếu nào.",
            "Hiển thị " + s.items.size() + "/" + s.total + " phiếu · chạm để xem chi tiết");
    }

    private void showDetail(LoanDto loan) {
        StringBuilder text = new StringBuilder()
            .append("Bạn đọc: ").append(loan.readerLabel())
            .append("\nBản: ").append(loan.maCaBiet).append(loan.viTriKe == null ? "" : " · kệ " + loan.viTriKe)
            .append("\nMượn lúc: ").append(Formatters.vnDateTime(loan.muonLuc))
            .append("\nHạn trả: ").append(Formatters.vnDateTime(loan.hanTra))
            .append("\nSố lần gia hạn: ").append(loan.soLanGiaHan).append("/").append(FinePolicy.MAX_RENEWALS);
        if (loan.isOpen()) {
            text.append("\nTrạng thái: ").append(loan.isOverdue() ? "Quá hạn " + loan.soNgayQuaHan + " ngày" : "Đang mượn");
            if (loan.tienPhat > 0) {
                text.append("\nPhạt tạm tính tới hôm nay: ").append(FinePolicy.explain(loan.soNgayQuaHan,
                    FinePolicy.breakdown(loan.soNgayQuaHan), loan.tienPhat));
            }
        } else {
            text.append("\nĐã trả lúc: ").append(Formatters.vnDateTime(loan.traLuc));
            if (loan.tienPhat > 0) {
                text.append("\nPhạt: ").append(Formatters.vnd(loan.tienPhat))
                    .append(" (quá hạn ").append(loan.soNgayQuaHan).append(" ngày)");
            }
        }
        if (loan.isOpen() && !loan.mayRenew(FinePolicy.MAX_RENEWALS)) {
            text.append("\n\nKhông gia hạn được: ").append(loan.isOverdue()
                ? "phiếu đã quá hạn." : "đã gia hạn tối đa " + FinePolicy.MAX_RENEWALS + " lần.");
        }

        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
            .setTitle(loan.nhanDe)
            .setMessage(text)
            .setNegativeButton("Hàng đợi", (d, w) -> openQueue(loan));
        if (loan.isOpen()) {
            dialog.setPositiveButton("Nhận trả", (d, w) -> openReturn(loan));
            if (loan.mayRenew(FinePolicy.MAX_RENEWALS)) {
                dialog.setNeutralButton("Gia hạn", (d, w) -> confirmRenew(loan));
            }
        } else {
            dialog.setPositiveButton("Đóng", null);
        }
        dialog.show();
    }

    private void confirmRenew(LoanDto loan) {
        Ui.confirm(this, "Gia hạn phiếu",
            "Gia hạn “" + loan.nhanDe + "” (bản " + loan.maCaBiet + ") cho " + loan.readerLabel()
                + " thêm " + FinePolicy.RENEW_EXTRA_DAYS + " ngày?\nMáy chủ sẽ từ chối nếu có người đang đặt trước nhan đề này.",
            "Gia hạn", () -> viewModel.renew(loan));
    }

    private void openReturn(LoanDto loan) {
        Intent intent = new Intent(this, ReturnActivity.class);
        intent.putExtra(ReturnActivity.EXTRA_LOAN_JSON, new Gson().toJson(loan));
        startActivity(intent);
    }

    private void openQueue(LoanDto loan) {
        Intent intent = new Intent(this, ReservationsActivity.class);
        intent.putExtra(ReservationsActivity.EXTRA_SACH_ID, loan.sachId);
        intent.putExtra(ReservationsActivity.EXTRA_NHAN_DE, loan.nhanDe);
        startActivity(intent);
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
