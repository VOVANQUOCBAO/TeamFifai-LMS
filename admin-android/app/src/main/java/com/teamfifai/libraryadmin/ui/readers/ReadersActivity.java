
package com.teamfifai.libraryadmin.ui.readers;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.teamfifai.libraryadmin.R;
import com.teamfifai.libraryadmin.data.api.ApiClient;
import com.teamfifai.libraryadmin.data.dto.ApiResponse;
import com.teamfifai.libraryadmin.data.dto.ReaderDto;
import com.teamfifai.libraryadmin.session.SessionManager;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReadersActivity extends AppCompatActivity {

    private final List<ReaderDto> readers = new ArrayList<>();

    private ReaderAdapter adapter;
    private EditText edtSearch;
    private TextView tvReaderCount;
    private TextView tvReaderMessage;
    private ProgressBar progressBar;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    private Call<ApiResponse<List<ReaderDto>>> currentCall;

    private SessionManager sessionManager;
    private boolean activityDestroyed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_readers);

        sessionManager = new SessionManager(this);

        edtSearch = findViewById(R.id.edtSearchReader);
        tvReaderCount = findViewById(R.id.tvReaderCount);
        tvReaderMessage = findViewById(R.id.tvReaderMessage);
        progressBar = findViewById(R.id.progressReaders);

        RecyclerView rvReaders = findViewById(R.id.rvReaders);
        rvReaders.setLayoutManager(new LinearLayoutManager(this));

        adapter = new ReaderAdapter(readers);
        rvReaders.setAdapter(adapter);

        if (!sessionManager.canUseLibraryFunctions()) {
            showMessage("Bạn không có quyền xem danh sách bạn đọc.");
            return;
        }

        if (sessionManager.getToken() == null
                || sessionManager.getToken().trim().isEmpty()) {
            showMessage("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }

        loadReaders("");

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                String keyword = s.toString().trim();

                searchRunnable = () -> loadReaders(keyword);
                searchHandler.postDelayed(searchRunnable, 350);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void loadReaders(String keyword) {
        String token = sessionManager.getToken();

        if (token == null || token.trim().isEmpty()) {
            showMessage("Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }

        if (currentCall != null) {
            currentCall.cancel();
        }

        progressBar.setVisibility(View.VISIBLE);
        tvReaderMessage.setVisibility(View.GONE);
        tvReaderCount.setText("Đang tải danh sách bạn đọc...");

        Call<ApiResponse<List<ReaderDto>>> call =
                ApiClient.getReaderApi().getReaders(
                        "Bearer " + token,
                        keyword,
                        1,
                        50
                );

        currentCall = call;

        call.enqueue(new Callback<ApiResponse<List<ReaderDto>>>() {
            @Override
            public void onResponse(
                    Call<ApiResponse<List<ReaderDto>>> call,
                    Response<ApiResponse<List<ReaderDto>>> response) {

                if (activityDestroyed || currentCall != call) {
                    return;
                }

                progressBar.setVisibility(View.GONE);

                if (!response.isSuccessful()) {
                    String message = "Không thể tải danh sách bạn đọc. Mã lỗi: "
                            + response.code();

                    if (response.code() == 401) {
                        message = "Phiên đăng nhập đã hết hạn hoặc không hợp lệ.";
                    } else if (response.code() == 403) {
                        message = "Tài khoản không có quyền xem danh sách bạn đọc.";
                    }

                    showMessage(message);
                    return;
                }

                ApiResponse<List<ReaderDto>> result = response.body();

                if (result == null || result.data == null) {
                    showMessage("Dữ liệu trả về không hợp lệ.");
                    return;
                }

                readers.clear();
                readers.addAll(result.data);
                adapter.notifyDataSetChanged();

                int total = result.meta != null
                        ? result.meta.total
                        : readers.size();

                tvReaderCount.setText(
                        "Danh sách bạn đọc (" + total + ")"
                );

                if (readers.isEmpty()) {
                    showMessage(keyword.isEmpty()
                            ? "Chưa có bạn đọc nào."
                            : "Không tìm thấy bạn đọc phù hợp.");
                } else {
                    tvReaderMessage.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(
                    Call<ApiResponse<List<ReaderDto>>> call,
                    Throwable t) {

                if (activityDestroyed || currentCall != call
                        || call.isCanceled()) {
                    return;
                }

                progressBar.setVisibility(View.GONE);

                showMessage("Không kết nối được máy chủ. "
                        + "Kiểm tra mạng và địa chỉ API.");
            }
        });
    }

    private void showMessage(String message) {
        progressBar.setVisibility(View.GONE);
        readers.clear();

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        tvReaderCount.setText("Danh sách bạn đọc");
        tvReaderMessage.setText(message);
        tvReaderMessage.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        activityDestroyed = true;

        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }

        if (currentCall != null) {
            currentCall.cancel();
        }

        super.onDestroy();
    }
}
