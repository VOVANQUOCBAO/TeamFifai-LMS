package com.teamfifai.libraryadmin.util;

import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Backend gửi UTC ISO 8601; app hiển thị giờ Asia/Ho_Chi_Minh. */
public final class Formatters {
    public static final TimeZone VN = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
    private static final String[] UTC_PATTERNS = {
        "yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
    };

    private Formatters() {}

    public static Date parseUtc(String iso) {
        if (iso == null) return null;
        for (String pattern : UTC_PATTERNS) {
            SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.US);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            f.setLenient(false);
            try {
                return f.parse(iso);
            } catch (ParseException ignored) {
                // thử mẫu tiếp theo
            }
        }
        return null;
    }

    public static String vnDateTime(String iso) {
        Date date = parseUtc(iso);
        if (date == null) return iso == null ? "" : iso;
        SimpleDateFormat out = new SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.US);
        out.setTimeZone(VN);
        return out.format(date);
    }

    /** Ngày (yyyy-MM-dd) theo giờ Việt Nam, dùng so sánh hạn thẻ. */
    public static String dateVn(Date instant) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(VN);
        return f.format(instant);
    }

    public static String vnd(long amount) {
        return number(amount) + " đ";
    }

    /** 37000 → "37.000" (dấu chấm ngăn nghìn như cách viết tiền Việt Nam). */
    public static String number(long amount) {
        return NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(amount);
    }

    /** Giờ phút ngày tháng ngắn cho dòng trong danh sách: "14:00 03/12". */
    public static String vnShort(String iso) {
        Date date = parseUtc(iso);
        if (date == null) return iso == null ? "" : iso;
        SimpleDateFormat out = new SimpleDateFormat("HH:mm dd/MM", Locale.US);
        out.setTimeZone(VN);
        return out.format(date);
    }

    /** Chỉ ngày "dd/MM/yyyy" theo giờ Việt Nam. */
    public static String vnDate(String iso) {
        Date date = parseUtc(iso);
        if (date == null) return iso == null ? "" : iso;
        SimpleDateFormat out = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
        out.setTimeZone(VN);
        return out.format(date);
    }

    /** Hôm nay lùi `days` ngày, dạng yyyy-MM-dd theo giờ Việt Nam (tham số tu của báo cáo). */
    public static String daysAgoVn(Date now, int days) {
        return dateVn(new Date(now.getTime() - days * 86_400_000L));
    }

    /** Ngày lịch Việt Nam giữa hai thời điểm (b − a), dùng tính quá hạn ở chế độ DEMO. */
    public static int vnDayDiff(Date a, Date b) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            long da = f.parse(dateVn(a)).getTime();
            long db = f.parse(dateVn(b)).getTime();
            return (int) Math.round((db - da) / 86_400_000.0);
        } catch (ParseException e) {
            return 0;
        }
    }

    /** Date → UTC ISO 8601 không mili-giây, như backend gửi. */
    public static String isoUtc(Date instant) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(instant);
    }
}
