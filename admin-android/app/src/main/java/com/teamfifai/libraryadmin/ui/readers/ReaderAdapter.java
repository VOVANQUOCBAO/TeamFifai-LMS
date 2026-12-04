
package com.teamfifai.libraryadmin.ui.readers;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;

import java.util.List;
import java.util.Locale;

public class ReaderAdapter
        extends RecyclerView.Adapter<ReaderAdapter.ReaderViewHolder> {

    private final List<ReaderDto> readers;

    public ReaderAdapter(List<ReaderDto> readers) {
        this.readers = readers;
    }

    @NonNull
    @Override
    public ReaderViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reader, parent, false);

        return new ReaderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ReaderViewHolder holder, int position) {

        ReaderDto reader = readers.get(position);

        holder.tvName.setText(valueOrDefault(reader.hoTen, "Chưa có họ tên"));
        holder.tvCode.setText("Mã thẻ: "
                + valueOrDefault(reader.maThe, "Chưa có"));

        holder.tvInfo.setText(
                "Lớp/Khoa: " + valueOrDefault(reader.lopKhoa, "Chưa cập nhật")
                        + "\nTrạng thái: "
                        + valueOrDefault(reader.trangThai, "Chưa xác định")
                        + "\nHạn thẻ: "
                        + valueOrDefault(reader.hanThe, "Chưa cập nhật")
        );

        String loanInfo = "Đang mượn: "
                + numberOrZero(reader.soDangMuon)
                + " / "
                + numberOrZero(reader.gioiHanMuon);

        holder.tvLoanInfo.setText(loanInfo);

        holder.tvFine.setText(
                "Tiền phạt còn nợ: "
                        + formatMoney(reader.tienPhatConNo)
        );
    }

    @Override
    public int getItemCount() {
        return readers.size();
    }

    private String valueOrDefault(String value, String fallback) {
        return value == null || value.trim().isEmpty()
                ? fallback : value;
    }

    private int numberOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String formatMoney(Integer value) {
        int amount = numberOrZero(value);
        return String.format(Locale.getDefault(), "%,d đ", amount);
    }

    static class ReaderViewHolder extends RecyclerView.ViewHolder {

        TextView tvName;
        TextView tvCode;
        TextView tvInfo;
        TextView tvLoanInfo;
        TextView tvFine;

        ReaderViewHolder(@NonNull View itemView) {
            super(itemView);

            tvName = itemView.findViewById(R.id.tvReaderName);
            tvCode = itemView.findViewById(R.id.tvReaderCode);
            tvInfo = itemView.findViewById(R.id.tvReaderInfo);
            tvLoanInfo = itemView.findViewById(R.id.tvReaderLoanInfo);
            tvFine = itemView.findViewById(R.id.tvReaderFine);
        }
    }
}
