package com.teamfifai.libraryadmin.ui.common;

import com.teamfifai.libraryadmin.data.repository.AppError;

/** Phản hồi ngắn sau một thao tác: thành công (kèm dữ liệu) hoặc lỗi đã chuẩn hóa. */
public final class Notice {
    public final boolean ok;
    public final String text;
    public final AppError error;
    public final Object payload;

    private Notice(boolean ok, String text, AppError error, Object payload) {
        this.ok = ok;
        this.text = text;
        this.error = error;
        this.payload = payload;
    }

    public static Notice ok(String text) {
        return new Notice(true, text, null, null);
    }

    public static Notice ok(String text, Object payload) {
        return new Notice(true, text, null, payload);
    }

    public static Notice error(AppError error) {
        return new Notice(false, error.userMessage(), error, null);
    }
}
