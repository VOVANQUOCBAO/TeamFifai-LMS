
package com.teamfifai.libraryadmin.ui.dashboard;

import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class ReservationsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 32, 24, 24);
        layout.setBackgroundColor(Color.rgb(245, 246, 250));

        TextView title = new TextView(this);
        title.setText("HÀNG ĐỢI / ĐẶT TRƯỚC");
        title.setTextSize(24);
        title.setTextColor(Color.rgb(38, 59, 128));
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 20, 0, 24);
        layout.addView(title);

        TextView message = new TextView(this);
        message.setText(
            "Chức năng hàng đợi chưa thể hoạt động.\n\n" +
            "Backend hiện chưa cung cấp API đặt trước, " +
            "lấy danh sách hàng đợi và phát sách.\n\n" +
            "Cần API từ nhóm Backend để hiển thị dữ liệu thật."
        );
        message.setTextSize(16);
        message.setTextColor(Color.DKGRAY);
        message.setPadding(16, 24, 16, 24);
        layout.addView(message);

        setContentView(layout);
    }
}
