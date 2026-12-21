package com.teamfifai.libraryadmin.ui.common;

import android.view.MenuItem;

import androidx.annotation.NonNull;

import com.teamfifai.libraryadmin.R;

/** Khung chung cho các màn danh sách quản lý: quay lại từ form thì tải lại từ máy chủ. */
public abstract class ManageListActivity<T> extends StaffActivity {
    protected ListScreen screen;
    protected boolean busy;
    private PagedListViewModel<T> viewModel;

    protected void openList(int title, PagedListViewModel<T> model, RowAdapter<T> rows, String scope,
                            String empty, String unit) {
        setContentView(R.layout.activity_list);
        bindDemoBanner();
        setTitle(title);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        viewModel = model;
        model.start(null, scope);
        screen = new ListScreen(this);
        screen.setup(rows, model::loadMore, model::refresh);
        model.state().observe(this, s -> {
            if (s.error != null && handleAuthError(s.error)) return;
            rows.submit(s.items);
            screen.render(s, empty, "Hiển thị " + s.items.size() + "/" + s.total + " " + unit);
        });
        model.busy().observe(this, b -> {
            busy = Boolean.TRUE.equals(b);
            rows.notifyDataSetChanged();
        });
        model.notices().observe(this, event -> {
            Notice n = event.take();
            if (n == null) return;
            if (n.error != null && handleAuthError(n.error)) return;
            Ui.snack(this, n.text);
        });
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (viewModel != null) viewModel.refresh();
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
