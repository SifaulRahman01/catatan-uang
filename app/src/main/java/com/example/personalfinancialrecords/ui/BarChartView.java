package com.example.personalfinancialrecords.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.util.Format;

/** Grafik batang sederhana: satu batang per hari, hari terbesar berwarna merah. */
public class BarChartView extends View {

    private long[] values = new long[0];
    private long average = 0;
    private int peakIndex = -1;

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint peakPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();

    public BarChartView(Context context) {
        super(context);
        init();
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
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
        barPaint.setStyle(Paint.Style.FILL);
        barPaint.setColor(ContextCompat.getColor(getContext(), R.color.primary));

        peakPaint.setStyle(Paint.Style.FILL);
        peakPaint.setColor(ContextCompat.getColor(getContext(), R.color.status_red));

        axisPaint.setStyle(Paint.Style.STROKE);
        axisPaint.setStrokeWidth(dp(1));
        axisPaint.setColor(ContextCompat.getColor(getContext(), R.color.divider));

        avgPaint.setStyle(Paint.Style.STROKE);
        avgPaint.setStrokeWidth(dp(1.5f));
        avgPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
        avgPaint.setPathEffect(new DashPathEffect(new float[]{dp(6), dp(4)}, 0));

        labelPaint.setTextSize(sp(11));
        labelPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
    }

    /** values[i] = pengeluaran pada tanggal i+1. average = rata-rata per hari. */
    public void setData(long[] newValues, long newAverage) {
        values = newValues == null ? new long[0] : newValues;
        average = newAverage;

        peakIndex = -1;
        long best = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > best) {
                best = values[i];
                peakIndex = i;
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int n = values.length;
        if (n == 0) return;

        float left = dp(8);
        float right = getWidth() - dp(8);
        float top = dp(22);
        float bottom = getHeight() - dp(24);
        float chartH = bottom - top;
        if (chartH <= 0 || right <= left) return;

        long max = 0;
        for (long v : values) max = Math.max(max, v);

        canvas.drawLine(left, bottom, right, bottom, axisPaint);

        float slot = (right - left) / n;
        float barW = Math.max(dp(2), slot * 0.65f);

        if (max > 0) {
            for (int i = 0; i < n; i++) {
                if (values[i] <= 0) continue;
                float h = Math.max(dp(2), chartH * values[i] / max);
                float cx = left + slot * i + slot / 2f;
                rect.set(cx - barW / 2f, bottom - h, cx + barW / 2f, bottom);
                canvas.drawRoundRect(rect, dp(2), dp(2), i == peakIndex ? peakPaint : barPaint);
            }

            // Garis rata-rata (putus-putus)
            if (average > 0 && average <= max) {
                float y = bottom - chartH * average / max;
                path.reset();
                path.moveTo(left, y);
                path.lineTo(right, y);
                canvas.drawPath(path, avgPaint);
            }

            // Nilai tertinggi di pojok kiri atas
            labelPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(Format.shortRupiah(max), left, dp(14), labelPaint);
        }

        // Nomor tanggal: 1, 5, 10, 15, 20, 25, 30
        labelPaint.setTextAlign(Paint.Align.CENTER);
        for (int d = 1; d <= n; d++) {
            if (d == 1 || d % 5 == 0) {
                float cx = left + slot * (d - 1) + slot / 2f;
                canvas.drawText(String.valueOf(d), cx, bottom + dp(16), labelPaint);
            }
        }
    }
}