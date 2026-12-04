
package com.teamfifai.libraryadmin.ui.reports;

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

public class ReportsActivity extends AppCompatActivity {

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable cardBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.WHITE);
        drawable.setCornerRadius(dp(14));
        return drawable;
    }

    private TextView createText(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0, dp(5), 0, dp(5));

        if (bold) {
            text.setTypeface(null, Typeface.BOLD);
        }

        return text;
    }

    private void addSpace(LinearLayout parent, int height) {
        View space = new View(this);
        parent.addView(space, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private void addReportCard(
            LinearLayout root, String title, String description) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(cardBackground());

        root.addView(card, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        card.addView(createText(title, 16, Color.rgb(38, 59, 128), true));

        addSpace(card, 6);

        card.addView(createText(
                description, 14, Color.rgb(105, 105, 105), false
        ));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int navy = Color.rgb(38, 59, 128);
        int gray = Color.rgb(105, 105, 105);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(245, 246, 250));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(24));

        scroll.addView(root);

        root.addView(createText(
                "BÁO CÁO THỐNG KÊ", 24, navy, true
        ));

        root.addView(createText(
                "Tổng hợp hoạt động quản lý thư viện",
                14, gray, false
        ));

        addSpace(root, 24);

        LinearLayout summary = new LinearLayout(this);
        summary.setOrientation(LinearLayout.VERTICAL);
        summary.setPadding(dp(16), dp(16), dp(16), dp(16));
        summary.setBackground(cardBackground());

        root.addView(summary);

        summary.addView(createText(
                "TỔNG QUAN", 16, navy, true
        ));

        addSpace(summary, 12);

        summary.addView(createText(
                "Tổng số phiếu mượn: Chưa có dữ liệu",
                15, gray, false
        ));

        summary.addView(createText(
                "Phiếu đang mượn: Chưa có dữ liệu",
                15, gray, false
        ));

        summary.addView(createText(
                "Phiếu đã trả: Chưa có dữ liệu",
                15, gray, false
        ));

        summary.addView(createText(
                "Khoản phạt chưa thanh toán: Chưa có dữ liệu",
                15, gray, false
        ));

        addSpace(root, 22);

        root.addView(createText(
                "CÁC NHÓM BÁO CÁO", 16, navy, true
        ));

        addSpace(root, 12);

        addReportCard(
                root,
                "1. Báo cáo mượn và trả sách",
                "Thống kê số phiếu mượn, phiếu đang mượn, " +
                "phiếu đã trả và tình trạng quá hạn."
        );

        addSpace(root, 12);

        addReportCard(
                root,
                "2. Báo cáo hoạt động bạn đọc",
                "Thống kê số lượng bạn đọc, tình trạng thẻ " +
                "và hoạt động mượn sách."
        );

        addSpace(root, 12);

        addReportCard(
                root,
                "3. Báo cáo tiền phạt",
                "Tổng hợp khoản phạt, tiền còn nợ và " +
                "tình trạng thanh toán."
        );

        addSpace(root, 12);

        addReportCard(
                root,
                "4. Báo cáo sách",
                "Thống kê số lượng đầu sách, bản sách " +
                "và tình trạng lưu thông."
        );

        addSpace(root, 20);

        TextView notice = createText(
                "CHƯA CÓ DỮ LIỆU THỐNG KÊ THỰC TẾ\n\n" +
                "Backend chưa cung cấp API báo cáo thống kê. " +
                "Các số liệu sẽ được tải từ Backend khi API chính thức được triển khai.\n\n" +
                "Ứng dụng không sử dụng số liệu DEMO để thay thế dữ liệu thật.",
                14, gray, false
        );

        notice.setGravity(Gravity.CENTER);
        notice.setPadding(dp(16), dp(18), dp(16), dp(18));
        notice.setBackground(cardBackground());

        root.addView(notice);

        setContentView(scroll);
    }
}
