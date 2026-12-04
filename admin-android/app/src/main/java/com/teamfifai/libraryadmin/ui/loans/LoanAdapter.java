
package com.teamfifai.libraryadmin.ui.loans;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.teamfifai.libraryadmin.data.dto.LoanDto;

import java.util.ArrayList;
import java.util.List;

public class LoanAdapter extends RecyclerView.Adapter<LoanAdapter.LoanViewHolder> {

    private final List<LoanDto> loans = new ArrayList<>();

    public void setData(List<LoanDto> data) {
        loans.clear();
        if (data != null) {
            loans.addAll(data);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LoanViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        LinearLayout card = new LinearLayout(parent.getContext());
        card.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(parent, 16);
        card.setPadding(padding, padding, padding, padding);
        card.setBackgroundColor(Color.WHITE);

        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(parent, 12);
        card.setLayoutParams(params);

        return new LoanViewHolder(card);
    }

    @Override
    public void onBindViewHolder(
            @NonNull LoanViewHolder holder, int position) {

        LoanDto loan = loans.get(position);

        holder.bind("Mã phiếu: " + safe(loan.id), true);
        holder.bind("Tên sách: " + safe(loan.nhanDe), false);
        holder.bind("Mã bản sách: " + safe(loan.maCaBiet), false);
        holder.bind("Ngày mượn: " + safe(loan.muonLuc), false);
        holder.bind("Hạn trả: " + safe(loan.hanTra), false);
        holder.bind("Trạng thái: " + safe(loan.trangThai), false);
    }

    @Override
    public int getItemCount() {
        return loans.size();
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty()
                ? "Chưa có thông tin" : value;
    }

    private int dp(ViewGroup parent, int value) {
        return (int) (value * parent.getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    static class LoanViewHolder extends RecyclerView.ViewHolder {

        private final LinearLayout container;

        LoanViewHolder(@NonNull LinearLayout itemView) {
            super(itemView);
            container = itemView;
        }

        void bind(String value, boolean heading) {
            TextView text = new TextView(container.getContext());
            text.setText(value);
            text.setTextSize(heading ? 16 : 14);
            text.setTextColor(Color.rgb(35, 48, 75));
            text.setPadding(0, dp(4), 0, dp(4));

            if (heading) {
                text.setTypeface(null, Typeface.BOLD);
            }

            container.addView(text);
        }

        private int dp(int value) {
            return (int) (value * container.getResources()
                    .getDisplayMetrics().density + 0.5f);
        }
    }
}
