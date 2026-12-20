package com.teamfifai.libraryadmin.ui.common;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.teamfifai.libraryadmin.R;

/**
 * Phần giao diện chung của các màn danh sách (layout activity_list): bộ lọc chip, ô tìm, kéo để tải lại,
 * cuộn để tải trang sau, và ba trạng thái đang tải / rỗng / lỗi kèm nút Thử lại.
 */
public final class ListScreen {
    public interface OnText {
        void accept(String text);
    }

    public final LinearLayout header;
    public final RecyclerView recycler;
    private final Activity activity;
    private final ChipGroup chips;
    private final View searchRow;
    private final TextInputLayout tilSearch;
    private final TextInputEditText edtSearch;
    private final SwipeRefreshLayout swipe;
    private final ProgressBar progress;
    private final View stateBox;
    private final TextView txtState;
    private final TextView txtSummary;
    private final Button btnRetry;

    public ListScreen(Activity activity) {
        this.activity = activity;
        header = activity.findViewById(R.id.header);
        recycler = activity.findViewById(R.id.recycler);
        chips = activity.findViewById(R.id.chips);
        searchRow = activity.findViewById(R.id.searchRow);
        tilSearch = activity.findViewById(R.id.tilSearch);
        edtSearch = activity.findViewById(R.id.edtSearch);
        swipe = activity.findViewById(R.id.swipe);
        progress = activity.findViewById(R.id.progress);
        stateBox = activity.findViewById(R.id.stateBox);
        txtState = activity.findViewById(R.id.txtState);
        txtSummary = activity.findViewById(R.id.txtSummary);
        btnRetry = activity.findViewById(R.id.btnRetry);
    }

    /** Gắn adapter, tải trang sau khi cuộn gần cuối, kéo để tải lại, nút Thử lại. */
    public void setup(RecyclerView.Adapter<?> adapter, Runnable loadMore, Runnable refresh) {
        LinearLayoutManager layout = new LinearLayoutManager(activity);
        recycler.setLayoutManager(layout);
        recycler.setAdapter(adapter);
        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 0 && layout.findLastVisibleItemPosition() >= adapter.getItemCount() - 3) loadMore.run();
            }
        });
        swipe.setOnRefreshListener(refresh::run);
        btnRetry.setOnClickListener(v -> refresh.run());
    }

    /** Ô tìm kiếm; current là từ khóa đang lọc (giữ khi xoay). */
    public void enableSearch(String hint, String current, OnText onSearch) {
        searchRow.setVisibility(View.VISIBLE);
        tilSearch.setHint(hint);
        if (current != null && !current.isEmpty()) edtSearch.setText(current);
        Runnable run = () -> onSearch.accept(edtSearch.getText() == null ? "" : edtSearch.getText().toString());
        activity.findViewById(R.id.btnSearch).setOnClickListener(v -> run.run());
        edtSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                run.run();
                return true;
            }
            return false;
        });
    }

    /** Thêm một chip lọc; value null = tất cả. Chip đang chọn khớp bộ lọc hiện tại của ViewModel. */
    public void addChip(String label, String value, String current, OnText onSelect) {
        chips.setVisibility(View.VISIBLE);
        Chip chip = (Chip) LayoutInflater.from(activity).inflate(R.layout.item_chip, chips, false);
        chip.setText(label);
        chip.setId(View.generateViewId());
        chips.addView(chip);
        chip.setChecked(value == null ? current == null : value.equals(current));
        chip.setOnCheckedChangeListener((button, checked) -> {
            if (checked) onSelect.accept(value);
        });
    }

    /** Nút thêm mới ở góc dưới; chừa khoảng trống cuối danh sách để không che nút của dòng cuối. */
    public void enableAdd(String label, Runnable onAdd) {
        ExtendedFloatingActionButton add = activity.findViewById(R.id.btnAdd);
        add.setText(label);
        add.setVisibility(View.VISIBLE);
        add.setOnClickListener(v -> onAdd.run());
        int side = recycler.getPaddingLeft();
        recycler.setPadding(side, side, side, Math.round(88 * activity.getResources().getDisplayMetrics().density));
    }

    public void render(PagedListViewModel.State<?> s, String emptyText, String summary) {
        boolean firstLoad = s.loading && s.items.isEmpty();
        progress.setVisibility(firstLoad && !swipe.isRefreshing() ? View.VISIBLE : View.GONE);
        if (!s.loading) swipe.setRefreshing(false);
        if (s.error != null) {
            stateBox.setVisibility(View.VISIBLE);
            txtState.setText(s.error.userMessage());
            btnRetry.setVisibility(View.VISIBLE);
        } else if (s.loaded && !s.loading && s.items.isEmpty()) {
            stateBox.setVisibility(View.VISIBLE);
            txtState.setText(emptyText);
            btnRetry.setVisibility(View.GONE);
        } else {
            stateBox.setVisibility(View.GONE);
        }
        txtSummary.setText(s.loaded && s.error == null ? summary : "");
    }
}
