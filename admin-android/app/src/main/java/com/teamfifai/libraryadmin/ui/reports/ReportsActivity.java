package com.teamfifai.libraryadmin.ui.reports;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.ChipGroup;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.ReportDtos;
import com.teamfifai.libraryadmin.ui.common.StaffActivity;
import com.teamfifai.libraryadmin.util.Formatters;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Màn 8: báo cáo thật từ /bao-cao/*: ba chỉ số (tỷ lệ quá hạn, số phiếu quá hạn, phạt còn nợ), biểu đồ cột
 * sách mượn nhiều nhất và tiền phạt theo tháng, danh sách sách chưa ai mượn. Chọn 30/90 ngày.
 */
public class ReportsActivity extends StaffActivity {
    private ReportsViewModel viewModel;
    private SwipeRefreshLayout swipe;
    private View progress;
    private View errorBox;
    private TextView txtError;
    private View content;
    private TextView txtRange;
    private BarChartView chartHot;
    private BarChartView chartFines;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        setContentView(R.layout.activity_reports);
        bindDemoBanner();
        setTitle(R.string.reports_title);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        swipe = findViewById(R.id.swipe);
        progress = findViewById(R.id.progress);
        errorBox = findViewById(R.id.errorBox);
        txtError = findViewById(R.id.txtError);
        content = findViewById(R.id.content);
        txtRange = findViewById(R.id.txtRange);
        chartHot = findViewById(R.id.chartHot);
        chartFines = findViewById(R.id.chartFines);

        viewModel = new ViewModelProvider(this).get(ReportsViewModel.class);
        ChipGroup chips = findViewById(R.id.chips);
        chips.check(viewModel.state().getValue().days == 90 ? R.id.chip90 : R.id.chip30);
        chips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            viewModel.load(ids.get(0) == R.id.chip90 ? 90 : 30);
        });
        swipe.setOnRefreshListener(viewModel::refresh);
        findViewById(R.id.btnRetry).setOnClickListener(v -> viewModel.refresh());
        viewModel.state().observe(this, this::render);
        viewModel.loadIfNeeded();
    }

    private void render(ReportsViewModel.State s) {
        if (s.error != null && handleAuthError(s.error)) return;
        if (!s.loading) swipe.setRefreshing(false);
        progress.setVisibility(s.loading && !swipe.isRefreshing() ? View.VISIBLE : View.GONE);
        txtRange.setText(s.tu == null ? "" : "Từ " + s.tu + " đến " + s.den + " (giờ Việt Nam)");
        errorBox.setVisibility(s.error != null && !s.loading ? View.VISIBLE : View.GONE);
        if (s.error != null) txtError.setText("Không tải đủ báo cáo: " + s.error.userMessage());
        content.setVisibility(s.loaded && !s.loading && s.error == null ? View.VISIBLE : View.GONE);
        if (!s.loaded || s.loading || s.error != null) return;

        ReportDtos.Overdue o = s.overdue;
        ReportDtos.Fines f = s.fines;
        setText(R.id.txtKpiRate, o == null ? "—" : String.format(Locale.US, "%.1f%%", o.tyLeQuaHan * 100));
        setText(R.id.txtKpiOverdue, o == null ? "—" : String.valueOf(o.soQuaHan));
        setText(R.id.txtKpiFine, f == null ? "—" : Formatters.number(f.chuaThu) + " đ");
        setText(R.id.txtKpiNote, o == null ? "" : o.soDangMuon + " phiếu đang mượn · " + o.tongPhieu
            + " phiếu trong kỳ" + (f == null ? "" : " · phạt đã thu " + Formatters.vnd(f.daThu)));

        List<BarChartView.Bar> hot = new ArrayList<>();
        for (ReportDtos.HotBook b : s.hot) {
            hot.add(new BarChartView.Bar(b.nhanDe, b.soLuotMuon, b.soLuotMuon + " lượt"));
        }
        chartHot.setBars(hot);

        List<BarChartView.Bar> months = new ArrayList<>();
        if (f != null && f.theoThang != null) {
            for (ReportDtos.Month m : f.theoThang) {
                months.add(new BarChartView.Bar("Tháng " + monthLabel(m.thang), m.soTien, Formatters.vnd(m.soTien)));
            }
        }
        chartFines.setBars(months);

        StringBuilder unborrowed = new StringBuilder();
        for (ReportDtos.Unborrowed u : s.unborrowed) {
            if (unborrowed.length() > 0) unborrowed.append('\n');
            unborrowed.append("• ").append(u.nhanDe).append(" — ").append(u.tacGia)
                .append(" (").append(u.soBan).append(" bản)");
        }
        if (s.unborrowedTotal > s.unborrowed.size()) {
            unborrowed.append("\n… và ").append(s.unborrowedTotal - s.unborrowed.size()).append(" nhan đề khác");
        }
        setText(R.id.txtUnborrowed, unborrowed.length() == 0 ? "Nhan đề nào cũng đã có người mượn." : unborrowed.toString());
    }

    /** "2026-11" → "11/2026" */
    private static String monthLabel(String thang) {
        if (thang == null || thang.length() < 7) return String.valueOf(thang);
        return thang.substring(5, 7) + "/" + thang.substring(0, 4);
    }

    private void setText(int id, String text) {
        ((TextView) findViewById(id)).setText(text);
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
