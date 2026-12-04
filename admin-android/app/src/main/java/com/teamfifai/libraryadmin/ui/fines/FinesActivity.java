
package com.teamfifai.libraryadmin.ui.fines;

import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class FinesActivity extends AppCompatActivity {

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private TextView createText(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0, dp(6), 0, dp(6));

        if (bold) {
            text.setTypeface(null, Typeface.BOLD);
        }

        return text;
    }

    private GradientDrawable cardBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.WHITE);
        drawable.setCornerRadius(dp(14));
        return drawable;
    }

    private void addSpace(LinearLayout parent, int height) {
        parent.addView(new View(this),
                new LinearLayout.LayoutParams(1, dp(height)));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(245, 246, 250));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(24));
        scroll.addView(root);

        root.addView(createText(
                "QUẢN LÝ TIỀN PHẠT",
                23, Color.rgb(38, 59, 128), true
        ));

        root.addView(createText(
                "Theo dõi khoản phạt và thanh toán",
                14, Color.GRAY, false
        ));

        addSpace(root, 20);

        LinearLayout summary = new LinearLayout(this);
        summary.setOrientation(LinearLayout.VERTICAL);
        summary.setPadding(dp(16), dp(16), dp(16), dp(16));
        summary.setBackground(cardBackground());
        root.addView(summary);

        summary.addView(createText(
                "TỔNG QUAN TIỀN PHẠT",
                16, Color.rgb(38, 59, 128), true
        ));

        addSpace(summary, 8);

        summary.addView(createText(
                "Số khoản chưa thanh toán: Chưa có dữ liệu",
                15, Color.DKGRAY, false
        ));

        summary.addView(createText(
                "Tổng tiền còn nợ: Chưa có dữ liệu",
                15, Color.DKGRAY, false
        ));

        addSpace(root, 20);

        root.addView(createText(
                "DANH SÁCH KHOẢN PHẠT",
                17, Color.rgb(38, 59, 128), true
        ));

        addSpace(root, 10);

        LinearLayout emptyCard = new LinearLayout(this);
        emptyCard.setOrientation(LinearLayout.VERTICAL);
        emptyCard.setGravity(Gravity.CENTER);
        emptyCard.setPadding(dp(18), dp(28), dp(18), dp(28));
        emptyCard.setBackground(cardBackground());
        root.addView(emptyCard);

        emptyCard.addView(createText(
                "Chưa có dữ liệu khoản phạt",
                16, Color.DKGRAY, true
        ));

        emptyCard.addView(createText(
                "Danh sách sẽ hiển thị khi Backend cung cấp API.",
                14, Color.GRAY, false
        ));

        addSpace(root, 18);

        LinearLayout notice = new LinearLayout(this);
        notice.setOrientation(LinearLayout.VERTICAL);
        notice.setPadding(dp(16), dp(16), dp(16), dp(16));
        notice.setBackground(cardBackground());
        root.addView(notice);

        notice.addView(createText(
                "API BACKEND CÒN THIẾU",
                15, Color.rgb(38, 59, 128), true
        ));

        notice.addView(createText(
                "• API lấy danh sách khoản phạt.\n" +
                "• API xác nhận thanh toán.\n" +
                "• API tổng hợp tiền phạt còn nợ.",
                14, Color.DKGRAY, false
        ));

        notice.addView(createText(
                "Ứng dụng chưa cập nhật hoặc hiển thị số liệu giả.",
                14, Color.GRAY, false
        ));

        setContentView(scroll);
    }
}
