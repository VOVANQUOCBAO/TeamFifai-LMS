package com.teamfifai.libraryadmin.ui.common;

/** Giá trị dùng một lần qua LiveData (thông báo, kết quả thao tác): xoay màn hình không hiện lại. */
public final class Event<T> {
    private final T content;
    private boolean handled;

    public Event(T content) {
        this.content = content;
    }

    /** Trả nội dung lần đầu, các lần sau trả null. */
    public T take() {
        if (handled) return null;
        handled = true;
        return content;
    }
}
