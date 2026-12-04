
package com.teamfifai.libraryadmin.ui.catalog.books;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.api.ApiClient;
import com.teamfifai.libraryadmin.data.dto.ApiResponse;
import com.teamfifai.libraryadmin.data.dto.BookCopyDto;
import com.teamfifai.libraryadmin.data.dto.BookDetailDto;
import com.teamfifai.libraryadmin.session.SessionManager;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookDetailActivity extends AppCompatActivity {

    private TextView tvTitle;
    private TextView tvAuthor;
    private TextView tvIsbn;
    private TextView tvPublisher;
    private TextView tvYear;
    private TextView tvAvailable;
    private LinearLayout layoutCopies;

    private String bookId;
    private String token;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_detail);

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvAuthor = findViewById(R.id.tvDetailAuthor);
        tvIsbn = findViewById(R.id.tvDetailIsbn);
        tvPublisher = findViewById(R.id.tvDetailPublisher);
        tvYear = findViewById(R.id.tvDetailYear);
        tvAvailable = findViewById(R.id.tvDetailAvailable);
        layoutCopies = findViewById(R.id.layoutBookCopies);

        bookId = getIntent().getStringExtra("book_id");

        loadBookInformation();

        SessionManager sessionManager = new SessionManager(this);
        token = sessionManager.getToken();

        if (bookId == null || bookId.trim().isEmpty()) {
            showMessage("Không tìm thấy mã sách.");
            return;
        }

        if (token == null || token.trim().isEmpty()) {
            showMessage("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
            return;
        }

        loadBookDetail();
    }

    private void loadBookInformation() {
        String title = getIntent().getStringExtra("book_title");
        String author = getIntent().getStringExtra("book_author");
        String isbn = getIntent().getStringExtra("book_isbn");
        String publisher = getIntent().getStringExtra("book_publisher");
        String year = getIntent().getStringExtra("book_year");
        int available = getIntent().getIntExtra("book_available", 0);

        tvTitle.setText(safe(title, "Chưa có tên sách"));
        tvAuthor.setText("Tác giả: " + safe(author));
        tvIsbn.setText("ISBN: " + safe(isbn));
        tvPublisher.setText("Nhà xuất bản: " + safe(publisher));
        tvYear.setText("Năm xuất bản: " + safe(year));
        tvAvailable.setText("Số bản còn rảnh: " + available);
    }

    private void loadBookDetail() {
        showMessage("Đang tải danh sách bản sách...");

        ApiClient.getBookApi()
                .getBookDetail("Bearer " + token, bookId)
                .enqueue(new Callback<ApiResponse<BookDetailDto>>() {
                    @Override
                    public void onResponse(
                            Call<ApiResponse<BookDetailDto>> call,
                            Response<ApiResponse<BookDetailDto>> response) {

                        if (!response.isSuccessful()
                                || response.body() == null
                                || response.body().data == null) {
                            showMessage(
                                    "Không tải được chi tiết sách. "
                                    + "Mã phản hồi: " + response.code()
                            );
                            return;
                        }

                        BookDetailDto book = response.body().data;
                        displayBookDetail(book);
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse<BookDetailDto>> call,
                            Throwable throwable) {

                        showMessage(
                                "Không thể kết nối máy chủ: "
                                + safe(throwable.getMessage())
                        );
                    }
                });
    }

    private void displayBookDetail(BookDetailDto book) {
        if (book.nhanDe != null) {
            tvTitle.setText(book.nhanDe);
        }

        tvAuthor.setText("Tác giả: " + safe(book.tacGia));
        tvIsbn.setText("ISBN: " + safe(book.isbn));
        tvPublisher.setText("Nhà xuất bản: " + safe(book.nxb));
        tvYear.setText(
                "Năm xuất bản: "
                        + (book.namXb == null
                        ? "Chưa cập nhật"
                        : book.namXb)
        );

        tvAvailable.setText(
                "Số bản còn rảnh: "
                        + (book.soBanRanh == null ? 0 : book.soBanRanh)
        );

        displayCopies(book.banSach);
    }

    private void displayCopies(List<BookCopyDto> copies) {
        layoutCopies.removeAllViews();

        if (copies == null || copies.isEmpty()) {
            showMessage("Sách chưa có dữ liệu bản sách.");
            return;
        }

        for (BookCopyDto copy : copies) {
            TextView item = new TextView(this);

            item.setText(
                    "Mã cá biệt: " + safe(copy.maCaBiet)
                            + "\nVị trí kệ: " + safe(copy.viTriKe)
                            + "\nTình trạng: " + safe(copy.tinhTrang)
                            + "\nTrạng thái: " + safe(copy.trangThai)
            );

            item.setTextSize(15);
            item.setPadding(16, 16, 16, 16);

            layoutCopies.addView(item);

            View divider = new View(this);
            divider.setBackgroundColor(0xFFDDDDDD);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1
                    );

            layoutCopies.addView(divider, params);
        }
    }

    private void showMessage(String message) {
        layoutCopies.removeAllViews();

        TextView textView = new TextView(this);
        textView.setText(message);
        textView.setTextSize(15);
        textView.setTextColor(0xFF666666);
        textView.setPadding(16, 16, 16, 16);

        layoutCopies.addView(textView);
    }

    private String safe(String value) {
        return safe(value, "Chưa cập nhật");
    }

    private String safe(String value, String fallback) {
        return value == null || value.trim().isEmpty()
                ? fallback : value;
    }
}
