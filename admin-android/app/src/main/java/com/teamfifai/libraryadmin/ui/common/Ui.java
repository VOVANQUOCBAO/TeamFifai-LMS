package com.teamfifai.libraryadmin.ui.common;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/** Tiện ích giao diện nhỏ dùng chung: nhãn màu, hộp thoại xác nhận, Snackbar. */
public final class Ui {
    private Ui() {}

    public static void badge(TextView view, String text, @ColorRes int bg, @ColorRes int fg) {
        Context c = view.getContext();
        view.setText(text);
        view.setBackgroundColor(ContextCompat.getColor(c, bg));
        view.setTextColor(ContextCompat.getColor(c, fg));
        view.setVisibility(text == null ? View.GONE : View.VISIBLE);
    }

    /** Ô kết quả đọc lại được (không biến mất như Toast). */
    public static void result(TextView view, String text, boolean ok) {
        view.setVisibility(text == null ? View.GONE : View.VISIBLE);
        if (text == null) return;
        Context c = view.getContext();
        view.setText(text);
        view.setBackgroundColor(ContextCompat.getColor(c, ok ? com.teamfifai.libraryadmin.R.color.ok_bg
            : com.teamfifai.libraryadmin.R.color.error_bg));
        view.setTextColor(ContextCompat.getColor(c, ok ? com.teamfifai.libraryadmin.R.color.ok_text
            : com.teamfifai.libraryadmin.R.color.error_text));
    }

    /** Xác nhận trước thao tác không hoàn tác được (yêu cầu C.1 mục 6). */
    public static void confirm(Context context, String title, String message, String positive, Runnable onYes) {
        new MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("Hủy", null)
            .setPositiveButton(positive, (d, w) -> onYes.run())
            .show();
    }

    public static void snack(Activity activity, String text) {
        Snackbar.make(activity.findViewById(android.R.id.content), text, Snackbar.LENGTH_LONG).show();
    }
}
