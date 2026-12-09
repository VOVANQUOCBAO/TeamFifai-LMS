package com.teamfifai.libraryadmin.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.teamfifai.libraryadmin.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter cho layout item_row (tiêu đề, nhãn, hai dòng phụ, tối đa hai nút). Lớp con chỉ viết bind();
 * Hàng đợi và Thu phạt dùng chung để không lặp ViewHolder.
 */
public abstract class RowAdapter<T> extends RecyclerView.Adapter<RowAdapter.Row> {
    private final List<T> items = new ArrayList<>();

    public void submit(List<T> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    protected abstract void bind(Row row, T item);

    @NonNull
    @Override
    public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Row(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_row, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Row holder, int position) {
        holder.primary.setVisibility(View.GONE);
        holder.secondary.setVisibility(View.GONE);
        bind(holder, items.get(position));
        boolean anyAction = holder.primary.getVisibility() == View.VISIBLE
            || holder.secondary.getVisibility() == View.VISIBLE;
        holder.actions.setVisibility(anyAction ? View.VISIBLE : View.GONE);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class Row extends RecyclerView.ViewHolder {
        public final TextView title;
        public final TextView badge;
        public final TextView subtitle;
        public final TextView meta;
        public final View actions;
        public final Button primary;
        public final Button secondary;

        Row(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.txtTitle);
            badge = itemView.findViewById(R.id.txtBadge);
            subtitle = itemView.findViewById(R.id.txtSubtitle);
            meta = itemView.findViewById(R.id.txtMeta);
            actions = itemView.findViewById(R.id.actions);
            primary = itemView.findViewById(R.id.btnPrimary);
            secondary = itemView.findViewById(R.id.btnSecondary);
        }

        public void primary(String label, boolean enabled, View.OnClickListener onClick) {
            primary.setVisibility(View.VISIBLE);
            primary.setText(label);
            primary.setEnabled(enabled);
            primary.setOnClickListener(onClick);
        }

        public void secondary(String label, boolean enabled, View.OnClickListener onClick) {
            secondary.setVisibility(View.VISIBLE);
            secondary.setText(label);
            secondary.setEnabled(enabled);
            secondary.setOnClickListener(onClick);
        }
    }
}
