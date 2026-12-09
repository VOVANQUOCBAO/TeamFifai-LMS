package com.teamfifai.libraryadmin.ui.loans;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.LoanDto;
import com.teamfifai.libraryadmin.ui.common.Ui;
import com.teamfifai.libraryadmin.util.FinePolicy;
import com.teamfifai.libraryadmin.util.Formatters;

import java.util.ArrayList;
import java.util.List;

/** RecyclerView thứ hai của app (yêu cầu C.1 mục 3): mỗi dòng là một phiếu mượn. */
public class LoanAdapter extends RecyclerView.Adapter<LoanAdapter.ViewHolder> {
    public interface OnLoanClick {
        void onClick(LoanDto loan);
    }

    private final List<LoanDto> items = new ArrayList<>();
    private final OnLoanClick listener;

    public LoanAdapter(OnLoanClick listener) {
        this.listener = listener;
    }

    public void submit(List<LoanDto> loans) {
        items.clear();
        items.addAll(loans);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_loan, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final TextView badge;
        private final TextView reader;
        private final TextView copy;
        private final TextView dates;
        private final TextView fine;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.txtTitle);
            badge = itemView.findViewById(R.id.txtBadge);
            reader = itemView.findViewById(R.id.txtReader);
            copy = itemView.findViewById(R.id.txtCopy);
            dates = itemView.findViewById(R.id.txtDates);
            fine = itemView.findViewById(R.id.txtFine);
        }

        void bind(LoanDto loan, OnLoanClick listener) {
            title.setText(loan.nhanDe);
            if (loan.isOverdue()) {
                Ui.badge(badge, "Quá hạn " + loan.soNgayQuaHan + " ngày", R.color.error_bg, R.color.error_text);
            } else if (loan.isOpen()) {
                Ui.badge(badge, "Đang mượn", R.color.info_bg, R.color.info_text);
            } else {
                Ui.badge(badge, "Đã trả", R.color.neutral_bg, R.color.muted);
            }
            reader.setText(loan.readerLabel());
            copy.setText("Bản " + loan.maCaBiet + (loan.viTriKe == null ? "" : " · kệ " + loan.viTriKe));
            if (loan.isOpen()) {
                dates.setText("Hạn trả " + Formatters.vnShort(loan.hanTra)
                    + " · gia hạn " + loan.soLanGiaHan + "/" + FinePolicy.MAX_RENEWALS);
            } else {
                dates.setText("Đã trả " + Formatters.vnShort(loan.traLuc)
                    + " · hạn " + Formatters.vnShort(loan.hanTra));
            }
            if (loan.tienPhat > 0) {
                fine.setVisibility(View.VISIBLE);
                fine.setText((loan.isOpen() ? "Phạt tạm tính tới hôm nay: " : "Phạt: ") + Formatters.vnd(loan.tienPhat));
            } else {
                fine.setVisibility(View.GONE);
            }
            itemView.setOnClickListener(v -> listener.onClick(loan));
        }
    }
}
