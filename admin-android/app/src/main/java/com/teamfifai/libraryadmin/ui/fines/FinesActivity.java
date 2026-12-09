package com.teamfifai.libraryadmin.ui.fines;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;

import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.FineDto;
import com.teamfifai.libraryadmin.data.dto.ReportDtos;
import com.teamfifai.libraryadmin.ui.common.ListScreen;
import com.teamfifai.libraryadmin.ui.common.Notice;
import com.teamfifai.libraryadmin.ui.common.PagedListViewModel;
import com.teamfifai.libraryadmin.ui.common.RowAdapter;
import com.teamfifai.libraryadmin.ui.common.StaffActivity;
import com.teamfifai.libraryadmin.ui.common.Ui;
import com.teamfifai.libraryadmin.util.FinePolicy;
import com.teamfifai.libraryadmin.util.Formatters;

/** Màn 7: thu phạt. Lọc Chưa thu / Đã thu / Tất cả, tổng tiền ở đầu màn, biểu phạt ba bậc, xác nhận trước khi thu. */
public class FinesActivity extends StaffActivity {
    private FinesViewModel viewModel;
    private ListScreen screen;
    private TextView txtTotals;
    private boolean busy;
    private final RowAdapter<FineDto> adapter = new RowAdapter<FineDto>() {
        @Override
        protected void bind(Row row, FineDto f) {
            row.title.setText(f.maThe + " · " + f.hoTen);
            Ui.badge(row.badge, Formatters.vnd(f.soTien),
                f.daThu ? R.color.ok_bg : R.color.error_bg, f.daThu ? R.color.ok_text : R.color.error_text);
            row.subtitle.setText(f.nhanDe + " · bản " + f.maCaBiet);
            row.meta.setText("Quá hạn " + f.soNgayQuaHan + " ngày · trả " + Formatters.vnShort(f.traLuc)
                + (f.daThu ? " · đã thu " + Formatters.vnShort(f.thuLuc) : " · chưa thu"));
            if (!f.daThu) row.primary("Xác nhận đã thu", !busy, v -> confirmCollect(f));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        setContentView(R.layout.activity_list);
        bindDemoBanner();
        setTitle(R.string.fines_title);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        viewModel = new ViewModelProvider(this).get(FinesViewModel.class);
        viewModel.start("false", null);
        PagedListViewModel.State<FineDto> s = viewModel.state().getValue();

        screen = new ListScreen(this);
        LayoutInflater inflater = LayoutInflater.from(this);
        inflater.inflate(R.layout.view_fines_header, screen.header, true);
        txtTotals = screen.header.findViewById(R.id.txtTotals);
        ((TextView) screen.header.findViewById(R.id.txtTiers)).setText(FinePolicy.tableText()
            + "\nVí dụ: " + FinePolicy.explain(12, FinePolicy.breakdown(12), FinePolicy.amount(12)));

        screen.setup(adapter, viewModel::loadMore, viewModel::refresh);
        screen.addChip("Chưa thu", "false", s.filter, viewModel::setFilter);
        screen.addChip("Đã thu", "true", s.filter, viewModel::setFilter);
        screen.addChip("Tất cả", null, s.filter, viewModel::setFilter);
        screen.enableSearch("Mã thẻ, họ tên, nhan đề", s.keyword, viewModel::search);

        viewModel.state().observe(this, this::render);
        viewModel.totals().observe(this, this::renderTotals);
        viewModel.busy().observe(this, b -> {
            busy = Boolean.TRUE.equals(b);
            adapter.notifyDataSetChanged();
        });
        viewModel.notices().observe(this, event -> {
            Notice n = event.take();
            if (n == null) return;
            if (n.error != null && handleAuthError(n.error)) return;
            Ui.snack(this, n.text);
        });
    }

    private void renderTotals(ReportDtos.Fines t) {
        txtTotals.setText(t == null ? "Chưa tải được tổng tiền phạt."
            : "Còn nợ: " + Formatters.vnd(t.chuaThu) + " · đã thu: " + Formatters.vnd(t.daThu)
                + " · " + t.soPhat + " khoản");
    }

    private void render(PagedListViewModel.State<FineDto> s) {
        if (s.error != null && handleAuthError(s.error)) return;
        adapter.submit(s.items);
        String empty = "false".equals(s.filter) ? "Không còn khoản phạt nào chưa thu."
            : "true".equals(s.filter) ? "Chưa thu khoản phạt nào." : "Chưa có khoản phạt nào.";
        screen.render(s, empty, "Hiển thị " + s.items.size() + "/" + s.total + " khoản");
    }

    private void confirmCollect(FineDto f) {
        Ui.confirm(this, "Xác nhận đã thu",
            "Ghi nhận đã thu " + Formatters.vnd(f.soTien) + " của " + f.maThe + " · " + f.hoTen
                + " (quá hạn " + f.soNgayQuaHan + " ngày, “" + f.nhanDe + "”)?\nThao tác này không hoàn tác được.",
            "Đã thu", () -> viewModel.collect(f));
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
