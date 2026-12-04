
package com.teamfifai.libraryadmin.ui.catalog.books;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.api.ApiClient;
import com.teamfifai.libraryadmin.data.dto.ApiResponse;
import com.teamfifai.libraryadmin.data.dto.BookDto;
import com.teamfifai.libraryadmin.session.SessionManager;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BooksActivity extends AppCompatActivity {

    private final List<BookDto> allBooks = new ArrayList<>();
    private final List<BookDto> displayedBooks = new ArrayList<>();

    private BookAdapter adapter;
    private EditText edtSearch;
    private TextView tvBookCount;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_books);

        session = new SessionManager(this);

        edtSearch = findViewById(R.id.edtSearchBook);
        tvBookCount = findViewById(R.id.tvBookCount);

        RecyclerView rvBooks = findViewById(R.id.rvBooks);
        rvBooks.setLayoutManager(new LinearLayoutManager(this));

        adapter = new BookAdapter(displayedBooks,
                new BookAdapter.BookActionListener() {
                    @Override
                    public void onEdit(BookDto book) {
                        showUnsupportedMessage();
                    }

                    @Override
                    public void onDelete(BookDto book) {
                        showUnsupportedMessage();
                    }
                });

        rvBooks.setAdapter(adapter);

        findViewById(R.id.btnAddBook).setOnClickListener(v ->
                showUnsupportedMessage());

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                filterBooks(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        loadBooks();
    }

    private void loadBooks() {
        String token = session.getToken();

        if (token == null || token.trim().isEmpty()) {
            tvBookCount.setText("Phiên đăng nhập đã hết hạn");
            Toast.makeText(this,
                    "Vui lòng đăng nhập lại",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvBookCount.setText("Đang tải danh sách sách...");
        allBooks.clear();
        displayedBooks.clear();
        adapter.notifyDataSetChanged();

        ApiClient.getBookApi().getBooks(
                "Bearer " + token,
                null,
                null,
                1,
                100
        ).enqueue(new Callback<ApiResponse<List<BookDto>>>() {

            @Override
            public void onResponse(
                    Call<ApiResponse<List<BookDto>>> call,
                    Response<ApiResponse<List<BookDto>>> response) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<List<BookDto>> result = response.body();

                    if (result.data != null) {
                        allBooks.clear();
                        allBooks.addAll(result.data);

                        filterBooks(edtSearch.getText().toString());

                        if (result.meta != null) {
                            tvBookCount.setText(
                                    "Danh sách sách (" + result.meta.total + ")");
                        }
                    } else {
                        String message = result.error != null
                                ? result.error.message
                                : "Backend không trả về dữ liệu sách";

                        tvBookCount.setText(message);
                    }
                } else {
                    if (response.code() == 401 || response.code() == 403) {
                        tvBookCount.setText("Không có quyền truy cập");
                        Toast.makeText(BooksActivity.this,
                                "Phiên đăng nhập không hợp lệ",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        tvBookCount.setText(
                                "Không thể tải sách. Mã lỗi: " + response.code());
                    }
                }
            }

            @Override
            public void onFailure(
                    Call<ApiResponse<List<BookDto>>> call,
                    Throwable t) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                tvBookCount.setText("Không thể kết nối Backend");

                Toast.makeText(BooksActivity.this,
                        "Lỗi kết nối: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void filterBooks(String keyword) {
        displayedBooks.clear();

        String search = keyword == null
                ? ""
                : keyword.trim().toLowerCase();

        for (BookDto book : allBooks) {
            if (book == null) {
                continue;
            }

            String title = book.nhanDe == null
                    ? ""
                    : book.nhanDe.toLowerCase();

            String author = book.tacGia == null
                    ? ""
                    : book.tacGia.toLowerCase();

            if (title.contains(search) || author.contains(search)) {
                displayedBooks.add(book);
            }
        }

        adapter.notifyDataSetChanged();

        if (allBooks.isEmpty()) {
            tvBookCount.setText("Chưa có sách trong hệ thống");
        } else if (displayedBooks.isEmpty()) {
            tvBookCount.setText("Không tìm thấy sách phù hợp");
        } else {
            tvBookCount.setText(
                    "Danh sách sách (" + displayedBooks.size() + ")");
        }
    }

    private void showUnsupportedMessage() {
        Toast.makeText(this,
                "Backend chưa cung cấp API thêm, sửa hoặc xóa sách",
                Toast.LENGTH_LONG).show();
    }
}
