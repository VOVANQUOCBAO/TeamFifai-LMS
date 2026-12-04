
package com.teamfifai.libraryadmin.ui.catalog.books;

import android.app.AlertDialog;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.dto.BookDto;

import java.util.List;

public class BookAdapter extends RecyclerView.Adapter<BookAdapter.BookViewHolder> {

    public interface BookActionListener {
        void onEdit(BookDto book);
        void onDelete(BookDto book);
    }

    private final List<BookDto> books;
    private final BookActionListener listener;

    public BookAdapter(List<BookDto> books, BookActionListener listener) {
        this.books = books;
        this.listener = listener;
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_book, parent, false);

        return new BookViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull BookViewHolder holder, int position) {

        BookDto book = books.get(position);

        holder.tvTitle.setText(safe(book.nhanDe));
        holder.tvAuthor.setText("Tác giả: " + safe(book.tacGia));

        holder.tvInfo.setText(
                "ISBN: " + safe(book.isbn)
                        + " | Bản còn rảnh: "
                        + (book.soBanRanh == null ? 0 : book.soBanRanh)
        );

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(
                    v.getContext(),
                    BookDetailActivity.class
            );

            intent.putExtra("book_id", book.id);
            intent.putExtra("book_title", book.nhanDe);
            intent.putExtra("book_author", book.tacGia);
            intent.putExtra("book_isbn", book.isbn);
            intent.putExtra("book_publisher", book.nxb);
            intent.putExtra(
                    "book_year",
                    book.namXb == null ? "" : String.valueOf(book.namXb)
            );
            intent.putExtra(
                    "book_available",
                    book.soBanRanh == null ? 0 : book.soBanRanh
            );

            v.getContext().startActivity(intent);
        });

        holder.btnEdit.setOnClickListener(v ->
                listener.onEdit(book));

        holder.btnDelete.setOnClickListener(v ->
                new AlertDialog.Builder(v.getContext())
                        .setTitle("Xác nhận xóa")
                        .setMessage("Bạn có chắc muốn xóa sách này?")
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Xóa", (dialog, which) ->
                                listener.onDelete(book))
                        .show()
        );
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty()
                ? "Chưa cập nhật" : value;
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    static class BookViewHolder extends RecyclerView.ViewHolder {

        TextView tvTitle, tvAuthor, tvInfo;
        Button btnEdit, btnDelete;

        BookViewHolder(@NonNull View itemView) {
            super(itemView);

            tvTitle = itemView.findViewById(R.id.tvBookTitle);
            tvAuthor = itemView.findViewById(R.id.tvBookAuthor);
            tvInfo = itemView.findViewById(R.id.tvBookInfo);
            btnEdit = itemView.findViewById(R.id.btnEditBook);
            btnDelete = itemView.findViewById(R.id.btnDeleteBook);
        }
    }
}
