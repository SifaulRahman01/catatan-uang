package com.example.personalfinancialrecords.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.personalfinancialrecords.R;

import java.util.Locale;

/** Grafik batang per bulan, dengan nominal di atas batang dan nama bulan di bawahnya. */
public class TrendChartView extends View {

    private long[] values = new long[0];
    private String[] labels = new String[0];
    private int highlight = -1;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public TrendChartView(Context context) {
        super(context);
        init();
    }

    public TrendChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                getResources().getDisplayMetrics());
    }

    private void init() {
        int primary = ContextCompat.getColor(getContext(), R.color.primary);

        barPaint.setStyle(Paint.Style.FILL);
        barPaint.setColor(primary);

        dimPaint.setStyle(Paint.Style.FILL);
        dimPaint.setColor(primary);
        dimPaint.setAlpha(110);

        axisPaint.setStyle(Paint.Style.STROKE);
        axisPaint.setStrokeWidth(dp(1));
        axisPaint.setColor(ContextCompat.getColor(getContext(), R.color.divider));

        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTextSize(sp(11));
        valuePaint.setFakeBoldText(true);
        valuePaint.setColor(ContextCompat.getColor(getContext(), R.color.text_primary));

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(sp(12));
        labelPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
    }

    /** values[i] = total pengeluaran bulan ke-i, labels[i] = nama bulannya. */
    public void setData(long[] newValues, String[] newLabels, int highlightIndex) {
        values = newValues == null ? new long[0] : newValues;
        labels = newLabels == null ? new String[0] : newLabels;
        highlight = highlightIndex;
        invalidate();
    }

    /** 1250000 jadi "1,3jt", 850000 jadi "850rb". */
    private static String compact(long v) {
        if (v >= 1_000_000) {
            String s = String.format(new Locale("id", "ID"), "%.1f", v / 1_000_000.0);
            if (s.endsWith(",0")) s = s.substring(0, s.length() - 2);
            return s + "jt";
        }
        if (v >= 1000) return (v / 1000) + "rb";
        return String.valueOf(v);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int n = values.length;
        if (n == 0) return;

        float left = dp(8);
        float right = getWidth() - dp(8);
        float top = dp(22);                 // ruang untuk nominal di atas batang tertinggi
        float bottom = getHeight() - dp(26); // ruang untuk nama bulan
        float chartH = bottom - top;
        if (chartH <= 0 || right <= left) return;

        long max = 0;
        for (long v : values) max = Math.max(max, v);

        canvas.drawLine(left, bottom, right, bottom, axisPaint);

        float slot = (right - left) / n;
        float barW = Math.min(dp(40), slot * 0.6f);

        for (int i = 0; i < n; i++) {
            float cx = left + slot * i + slot / 2f;

            if (max > 0 && values[i] > 0) {
                float h = Math.max(dp(3), chartH * values[i] / max);
                rect.set(cx - barW / 2f, bottom - h, cx + barW / 2f, bottom);
                canvas.drawRoundRect(rect, dp(4), dp(4), i == highlight ? barPaint : dimPaint);
                canvas.drawText(compact(values[i]), cx, bottom - h - dp(5), valuePaint);
            }

            if (i < labels.length) {
                canvas.drawText(labels[i], cx, bottom + dp(18), labelPaint);
            }
        }
    }
}