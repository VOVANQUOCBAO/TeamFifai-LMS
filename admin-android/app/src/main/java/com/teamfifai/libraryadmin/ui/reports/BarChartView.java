package com.teamfifai.libraryadmin.ui.reports;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.teamfifai.libraryadmin.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Biểu đồ cột ngang tự vẽ bằng Canvas (yêu cầu C.1 mục 7): không thêm thư viện, không cần JitPack.
 * Mỗi dòng: nhãn ở trên, cột tỷ lệ với giá trị lớn nhất, số ở cuối cột. Rỗng → "Chưa có dữ liệu".
 */
public class BarChartView extends View {
    public static class Bar {
        final String label;
        final long value;
        final String valueText;

        public Bar(String label, long value, String valueText) {
            this.label = label == null ? "" : label;
            this.value = Math.max(0, value);
            this.valueText = valueText;
        }
    }

    private final List<Bar> bars = new ArrayList<>();
    private final TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint valuePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint emptyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float dp;

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        float sp = getResources().getDisplayMetrics().scaledDensity;
        labelPaint.setTextSize(13 * sp);
        labelPaint.setColor(ContextCompat.getColor(context, android.R.color.black));
        valuePaint.setTextSize(12 * sp);
        valuePaint.setFakeBoldText(true);
        valuePaint.setColor(ContextCompat.getColor(context, R.color.navy));
        emptyPaint.setTextSize(14 * sp);
        emptyPaint.setColor(ContextCompat.getColor(context, R.color.muted));
        emptyPaint.setTextAlign(Paint.Align.CENTER);
        barPaint.setColor(ContextCompat.getColor(context, R.color.chart_bar));
        trackPaint.setColor(ContextCompat.getColor(context, R.color.chart_track));
    }

    public void setBars(List<Bar> data) {
        bars.clear();
        if (data != null) bars.addAll(data);
        StringBuilder description = new StringBuilder();
        for (Bar b : bars) description.append(b.label).append(": ").append(b.valueText).append(". ");
        setContentDescription(bars.isEmpty() ? "Chưa có dữ liệu" : description.toString());
        requestLayout();
        invalidate();
    }

    private float rowHeight() {
        return 46 * dp;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        float content = bars.isEmpty() ? 72 * dp : bars.size() * rowHeight();
        int height = (int) Math.ceil(content + getPaddingTop() + getPaddingBottom());
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float left = getPaddingLeft();
        float right = getWidth() - getPaddingRight();
        if (bars.isEmpty()) {
            canvas.drawText("Chưa có dữ liệu", (left + right) / 2f, getPaddingTop() + 40 * dp, emptyPaint);
            return;
        }
        long max = 1;
        float valueWidth = 0;
        for (Bar b : bars) {
            max = Math.max(max, b.value);
            valueWidth = Math.max(valueWidth, valuePaint.measureText(b.valueText));
        }
        float barRight = right - valueWidth - 8 * dp;
        float top = getPaddingTop();
        for (Bar b : bars) {
            CharSequence label = TextUtils.ellipsize(b.label, labelPaint, right - left, TextUtils.TruncateAt.END);
            canvas.drawText(label, 0, label.length(), left, top + 16 * dp, labelPaint);
            float barTop = top + 22 * dp;
            float barBottom = barTop + 14 * dp;
            rect.set(left, barTop, barRight, barBottom);
            canvas.drawRoundRect(rect, 4 * dp, 4 * dp, trackPaint);
            float end = left + (barRight - left) * b.value / max;
            if (b.value > 0) {
                rect.set(left, barTop, Math.max(end, left + 4 * dp), barBottom);
                canvas.drawRoundRect(rect, 4 * dp, 4 * dp, barPaint);
            }
            canvas.drawText(b.valueText, barRight + 8 * dp, barBottom - 2 * dp, valuePaint);
            top += rowHeight();
        }
    }
}
