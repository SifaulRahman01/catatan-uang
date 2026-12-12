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

import java.util.ArrayList;
import java.util.List;

/** Diagram donat sederhana dengan teks di tengah. */
public class DonutChartView extends View {

    public static class Slice {
        public final long value;
        public final int color;

        public Slice(long value, int color) {
            this.value = value;
            this.color = color;
        }
    }

    private List<Slice> slices = new ArrayList<>();
    private String centerTop = "";
    private String centerBottom = "";

    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bottomPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public DonutChartView(Context context) {
        super(context);
        init();
    }

    public DonutChartView(Context context, @Nullable AttributeSet attrs) {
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
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);
        arcPaint.setStrokeWidth(dp(28));

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(dp(28));
        trackPaint.setColor(ContextCompat.getColor(getContext(), R.color.divider));

        topPaint.setTextAlign(Paint.Align.CENTER);
        topPaint.setTextSize(sp(18));
        topPaint.setFakeBoldText(true);
        topPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_primary));

        bottomPaint.setTextAlign(Paint.Align.CENTER);
        bottomPaint.setTextSize(sp(12));
        bottomPaint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
    }

    public void setData(List<Slice> newSlices, String top, String bottom) {
        this.slices = newSlices == null ? new ArrayList<>() : newSlices;
        this.centerTop = top == null ? "" : top;
        this.centerBottom = bottom == null ? "" : bottom;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(getWidth(), getHeight()) / 2f - dp(8) - arcPaint.getStrokeWidth() / 2f;
        if (radius <= 0) return;
        rect.set(cx - radius, cy - radius, cx + radius, cy + radius);

        long total = 0;
        for (Slice s : slices) total += s.value;

        if (total <= 0) {
            canvas.drawArc(rect, 0, 360, false, trackPaint);
        } else {
            float start = -90f;
            for (Slice s : slices) {
                float sweep = 360f * s.value / total;
                // Celah kecil antar irisan, hanya kalau irisannya cukup lebar
                float gap = (slices.size() > 1 && sweep > 4f) ? 1.5f : 0f;
                arcPaint.setColor(s.color);
                canvas.drawArc(rect, start + gap / 2f, Math.max(0.5f, sweep - gap), false, arcPaint);
                start += sweep;
            }
        }

        canvas.drawText(centerTop, cx, cy - dp(2), topPaint);
        canvas.drawText(centerBottom, cx, cy + dp(18), bottomPaint);
    }
}