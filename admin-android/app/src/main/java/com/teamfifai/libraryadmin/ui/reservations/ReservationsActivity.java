package com.teamfifai.libraryadmin.ui.reservations;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.IssueResultDto;
import com.teamfifai.libraryadmin.data.dto.ReservationDto;
import com.teamfifai.libraryadmin.ui.common.ListScreen;
import com.teamfifai.libraryadmin.ui.common.Notice;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;
import com.teamfifai.libraryadmin.ui.common.RowAdapter;
import com.teamfifai.libraryadmin.ui.common.StaffActivity;
import com.teamfifai.libraryadmin.ui.common.Ui;
import com.teamfifai.libraryadmin.util.FinePolicy;
import com.teamfifai.libraryadmin.util.Formatters;

/**
 * Màn 6: hàng đợi đặt trước. Mở từ chi tiết sách/phiếu (một nhan đề) hoặc từ trang chủ (mọi nhan đề).
 * Lượt DANG_GIU đứng đầu; nút Phát sách tạo phiếu mượn; Hủy lượt khiến backend giữ bản cho người kế.
 */
public class ReservationsActivity extends StaffActivity {
    public static final String EXTRA_SACH_ID = "sachId";
    public static final String EXTRA_NHAN_DE = "nhanDe";

    private ReservationsViewModel viewModel;
    private ListScreen screen;
    private boolean busy;
    private final RowAdapter<ReservationDto> adapter = new RowAdapter<ReservationDto>() {
        @Override
        protected void bind(Row row, ReservationDto r) {
            row.title.setText((r.isHeld() ? "Đang giữ" : "#" + r.thuTu) + " · " + r.maThe + " · " + r.hoTen);
            if (r.isHeld()) {
                Ui.badge(row.badge, "ĐANG GIỮ", R.color.ok_bg, R.color.ok_text);
                row.meta.setText("Giữ bản " + r.maCaBiet + (r.viTriKe == null ? "" : " (kệ " + r.viTriKe + ")")
                    + " đến " + Formatters.vnShort(r.giuDenLuc));
            } else {
                Ui.badge(row.badge, "ĐANG CHỜ", R.color.info_bg, R.color.info_text);
                row.meta.setText("Đặt lúc " + Formatters.vnShort(r.datLuc));
            }
            row.subtitle.setText(r.nhanDe + (r.tacGia == null ? "" : " — " + r.tacGia));
            if (r.isHeld()) row.primary("Phát sách", !busy, v -> confirmIssue(r));
            if (r.coTheHuy) row.secondary("Hủy lượt", !busy, v -> confirmCancel(r));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        setContentView(R.layout.activity_list);
        bindDemoBanner();
        setTitle(R.string.reservations_title);
        String sachId = getIntent().getStringExtra(EXTRA_SACH_ID);
        String nhanDe = getIntent().getStringExtra(EXTRA_NHAN_DE);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setSubtitle(sachId != null && nhanDe != null ? nhanDe : "Mọi nhan đề");
        }

        viewModel = new ViewModelProvider(this).get(ReservationsViewModel.class);
        viewModel.start(null, sachId);
        PagedListViewModel.State<ReservationDto> s = viewModel.state().getValue();

        screen = new ListScreen(this);
        screen.setup(adapter, viewModel::loadMore, viewModel::refresh);
        if (sachId == null) screen.enableSearch("Nhan đề, mã thẻ, họ tên", s.keyword, viewModel::search);

        viewModel.state().observe(this, this::render);
        viewModel.busy().observe(this, b -> {
            busy = Boolean.TRUE.equals(b);
            adapter.notifyDataSetChanged();
        });
        viewModel.notices().observe(this, event -> {
            Notice n = event.take();
            if (n == null) return;
            if (n.error != null && handleAuthError(n.error)) return;
            if (n.payload instanceof IssueResultDto) {
                showIssued((IssueResultDto) n.payload);
            } else {
                Ui.snack(this, n.text);
            }
        });
    }

    private void render(PagedListViewModel.State<ReservationDto> s) {
        if (s.error != null && handleAuthError(s.error)) return;
        adapter.submit(s.items);
        screen.render(s, s.scope != null ? "Chưa ai đặt trước nhan đề này." : "Không có lượt đặt trước nào đang chờ.",
            s.total + " lượt còn hiệu lực · lượt đang giữ đứng đầu, giữ tối đa " + FinePolicy.HOLD_HOURS + " giờ");
    }

    private void confirmIssue(ReservationDto r) {
        Ui.confirm(this, "Phát sách",
            "Phát bản " + r.maCaBiet + " (“" + r.nhanDe + "”) cho " + r.maThe + " · " + r.hoTen
                + "?\nMột phiếu mượn mới sẽ được tạo; máy chủ kiểm tra lại thẻ, khóa và nợ phạt.",
            "Phát sách", () -> viewModel.issue(r));
    }

    private void confirmCancel(ReservationDto r) {
        Ui.confirm(this, "Hủy lượt đặt trước",
            "Hủy lượt của " + r.maThe + " · " + r.hoTen + " cho “" + r.nhanDe + "”?"
                + (r.isHeld() ? "\nBản đang giữ sẽ chuyển cho người kế tiếp trong hàng đợi." : ""),
            "Hủy lượt", () -> viewModel.cancel(r));
    }

    private void showIssued(IssueResultDto result) {
        String text = "Không đọc được phiếu mượn trả về.";
        if (result.phieuMuon != null) {
            text = result.phieuMuon.nhanDe + " · bản " + result.phieuMuon.maCaBiet
                + "\nMượn lúc: " + Formatters.vnDateTime(result.phieuMuon.muonLuc)
                + "\nHạn trả: " + Formatters.vnDateTime(result.phieuMuon.hanTra) + " (giờ Việt Nam)"
                + "\nMã phiếu: " + result.phieuMuon.id;
        }
        new MaterialAlertDialogBuilder(this)
            .setTitle("Đã tạo phiếu mượn")
            .setMessage(text)
            .setPositiveButton("Đóng", null)
            .show();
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
