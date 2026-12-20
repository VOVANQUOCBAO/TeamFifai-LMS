package com.teamfifai.libraryadmin.ui.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.config.AppConfig;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.data.dto.PageResponse;
import com.teamfifai.libraryadmin.data.dto.ReportDtos;
import com.teamfifai.libraryadmin.data.repository.AppError;
import com.teamfifai.libraryadmin.data.repository.LibraryRepository;
import com.teamfifai.libraryadmin.data.repository.RepositoryProvider;
import com.teamfifai.libraryadmin.ui.catalog.books.BooksActivity;
import com.teamfifai.libraryadmin.ui.catalog.categories.CategoriesActivity;
import com.teamfifai.libraryadmin.ui.catalog.manage.ManageBooksActivity;
import com.teamfifai.libraryadmin.ui.common.StaffActivity;
import com.teamfifai.libraryadmin.ui.fines.FinesActivity;
import com.teamfifai.libraryadmin.ui.loans.LoansActivity;
import com.teamfifai.libraryadmin.ui.readers.ReadersActivity;
import com.teamfifai.libraryadmin.ui.reports.ReportsActivity;
import com.teamfifai.libraryadmin.ui.reservations.ReservationsActivity;
import com.teamfifai.libraryadmin.util.Formatters;

/**
 * Trang chủ sau đăng nhập. Chức năng hiện theo vai trò (yêu cầu C.1 mục 2): THU_THU thấy luồng lưu thông và
 * báo cáo; ADMIN thấy thêm Thu phạt, Bạn đọc, Phân loại và nút xóa. Ẩn mục chỉ là trải nghiệm: backend mới chặn quyền.
 */
public class DashboardActivity extends StaffActivity {
    private static final int MENU_LOGOUT = 1;

    private LibraryRepository repository;
    private TextView txtKpiNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireStaffSession()) return;
        setContentView(R.layout.activity_dashboard);
        bindDemoBanner();
        setTitle(R.string.app_name);
        repository = RepositoryProvider.get(this);
        txtKpiNote = findViewById(R.id.txtKpiNote);

        ((TextView) findViewById(R.id.txtHello)).setText("Xin chào, " + session.getHoTen());
        ((TextView) findViewById(R.id.txtRole)).setText((session.isAdmin() ? "Quản trị viên (ADMIN)" : "Thủ thư (THU_THU)")
            + (AppConfig.isMock() ? " · chế độ DEMO" : " · " + AppConfig.apiBaseUrl()));

        findViewById(R.id.kpiLoans).setOnClickListener(v -> openLoans("DANG_MUON"));
        findViewById(R.id.kpiOverdue).setOnClickListener(v -> openLoans("QUA_HAN"));
        if (session.isAdmin()) {
            View fines = findViewById(R.id.kpiFines);
            fines.setClickable(true);
            fines.setOnClickListener(v -> startActivity(new Intent(this, FinesActivity.class)));
        }

        LinearLayout tiles = findViewById(R.id.tiles);
        addTile(tiles, "Sách · Cho mượn", "Tìm nhan đề, xem bản rảnh, lập phiếu mượn",
            () -> startActivity(new Intent(this, BooksActivity.class)));
        addTile(tiles, "Quản lý sách", "Thêm, sửa nhan đề và từng bản theo mã cá biệt, vị trí kệ",
            () -> startActivity(new Intent(this, ManageBooksActivity.class)));
        addTile(tiles, "Phiếu mượn · Nhận trả", "Lọc đang mượn / quá hạn / đã trả, nhận trả, gia hạn",
            () -> openLoans(null));
        addTile(tiles, "Hàng đợi đặt trước", "Phát sách cho lượt đang giữ, hủy lượt",
            () -> startActivity(new Intent(this, ReservationsActivity.class)));
        addTile(tiles, "Báo cáo", "Sách mượn nhiều, tỷ lệ quá hạn, tiền phạt theo tháng",
            () -> startActivity(new Intent(this, ReportsActivity.class)));
        if (session.isAdmin()) {
            addTile(tiles, "Thu phạt", "Khoản phạt chưa thu / đã thu, xác nhận đã thu",
                () -> startActivity(new Intent(this, FinesActivity.class)));
            addTile(tiles, "Bạn đọc", "Thêm thẻ và tài khoản, sửa hạn thẻ, khóa / mở khóa",
                () -> startActivity(new Intent(this, ReadersActivity.class)));
            addTile(tiles, "Phân loại sách", "Thêm, sửa, xóa phân loại",
                () -> startActivity(new Intent(this, CategoriesActivity.class)));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repository != null) loadKpis();
    }

    private void loadKpis() {
        txtKpiNote.setText("Đang tải số liệu…");
        repository.reportOverdue(null, null, new LibraryRepository.Callback<ReportDtos.Overdue>() {
            @Override
            public void onSuccess(ReportDtos.Overdue o) {
                setText(R.id.txtKpiLoans, String.valueOf(o.soDangMuon));
                txtKpiNote.setText("Chạm ô số liệu để mở danh sách tương ứng.");
            }

            @Override
            public void onError(AppError error) {
                if (handleAuthError(error)) return;
                txtKpiNote.setText("Chưa tải được số liệu: " + error.userMessage());
            }
        });
        // Báo cáo quá hạn đếm cả phiếu đã trả trễ; ô này chỉ đếm phiếu đang quá hạn, khớp danh sách mở ra khi chạm.
        repository.listLoans("QUA_HAN", null, 1, 1, new LibraryRepository.Callback<PageResponse<LoanDto>>() {
            @Override
            public void onSuccess(PageResponse<LoanDto> p) {
                setText(R.id.txtKpiOverdue, String.valueOf(p.meta.total));
            }

            @Override
            public void onError(AppError error) {
                handleAuthError(error);
            }
        });
        repository.reportFines(null, null, new LibraryRepository.Callback<ReportDtos.Fines>() {
            @Override
            public void onSuccess(ReportDtos.Fines f) {
                setText(R.id.txtKpiFines, Formatters.number(f.chuaThu) + " đ");
            }

            @Override
            public void onError(AppError error) {
                handleAuthError(error);
            }
        });
    }

    private void openLoans(String filter) {
        Intent intent = new Intent(this, LoansActivity.class);
        if (filter != null) intent.putExtra(LoansActivity.EXTRA_FILTER, filter);
        startActivity(intent);
    }

    private void addTile(LinearLayout parent, String title, String text, Runnable onClick) {
        View tile = LayoutInflater.from(this).inflate(R.layout.item_tile, parent, false);
        ((TextView) tile.findViewById(R.id.txtTileTitle)).setText(title);
        ((TextView) tile.findViewById(R.id.txtTileText)).setText(text);
        tile.setOnClickListener(v -> onClick.run());
        parent.addView(tile);
    }

    private void setText(int id, String text) {
        ((TextView) findViewById(id)).setText(text);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(Menu.NONE, MENU_LOGOUT, 0, R.string.logout);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == MENU_LOGOUT) {
            new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout)
                .setMessage("Đăng xuất khỏi " + getString(R.string.app_name) + "?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton(R.string.logout, (d, w) -> logout())
                .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
