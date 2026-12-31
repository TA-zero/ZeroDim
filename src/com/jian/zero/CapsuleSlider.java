package com.jian.zero;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class CapsuleSlider extends View {

    public interface OnChange {
        void onChanged(int value);
    }

    private int value = 0;
    private OnChange listener;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sunPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sunLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;

    public CapsuleSlider(Context c, AttributeSet a) {
        super(c, a);
        density = c.getResources().getDisplayMetrics().density;

        trackPaint.setColor(0xFFE8E6F0);
        fillPaint.setColor(0xFF6750A4);
        thumbPaint.setColor(0xFFFFFFFF);
        sunPaint.setColor(0xFFFFB800);

        sunLinePaint.setColor(0xFFFFB800);
        sunLinePaint.setStyle(Paint.Style.STROKE);
        sunLinePaint.setStrokeWidth(1.5f * density);
    }

    public void setValue(int v) {
        if (v < 0) v = 0;
        if (v > 100) v = 100;
        if (value != v) {
            value = v;
            invalidate();
        }
    }

    public int getValue() {
        return value;
    }

    public void setOnChange(OnChange l) {
        listener = l;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float r = h / 2f;

        canvas.drawRoundRect(0, 0, w, h, r, r, trackPaint);

        float fw = w * value / 100f;
        if (fw < h) fw = h;
        canvas.drawRoundRect(0, 0, fw, h, r, r, fillPaint);

        float thumbR = h * 0.389f;
        float cx = fw - thumbR - 4 * density;
        if (cx < thumbR) cx = thumbR;
        float cy = h / 2f;

        canvas.drawCircle(cx, cy, thumbR, thumbPaint);

        canvas.drawCircle(cx, cy, thumbR * 0.30f, sunPaint);
        float r1 = thumbR * 0.55f;
        float r2 = thumbR * 0.78f;
        for (int i = 0; i < 8; i++) {
            double ang = Math.PI * 2 * i / 8;
            float x1 = cx + (float) Math.cos(ang) * r1;
            float y1 = cy + (float) Math.sin(ang) * r1;
            float x2 = cx + (float) Math.cos(ang) * r2;
            float y2 = cy + (float) Math.sin(ang) * r2;
            canvas.drawLine(x1, y1, x2, y2, sunLinePaint);
        }
    }

    private void updateFromX(float x) {
        float w = getWidth();
        float p = w > 0 ? x / w : 0f;
        int v = (int) (p * 100f + 0.5f);
        if (v < 0) v = 0;
        if (v > 100) v = 100;
        if (v != value) {
            value = v;
            invalidate();
            if (listener != null) listener.onChanged(value);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return false;

        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            updateFromX(e.getX());
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            updateFromX(e.getX());
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            return true;
        }
        return true;
    }
}