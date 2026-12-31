package com.suit.vibrationtest;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

/** A phone that shakes while the real one should be vibrating, so you know when to pay attention. */
public class PhoneView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private Pattern pattern;
    private long started;
    private boolean still;

    public PhoneView(Context context, AttributeSet attrs) {
        super(context, attrs);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    void start(Pattern p) {
        pattern = p;
        started = SystemClock.uptimeMillis();
        still = false;
        invalidate();
    }

    void stop() { pattern = null; invalidate(); }

    /** For the store pictures: shaking, but always drawn the same. */
    void freeze() { pattern = Pattern.of(Pattern.NONSTOP); still = true; invalidate(); }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long ms = SystemClock.uptimeMillis() - started;
        boolean on = pattern != null && (still || pattern.isOn(ms));
        float h = getHeight(), u = h / 100, x = getWidth() / 2f, y = h / 2;
        canvas.save();
        if (on) canvas.rotate(still ? 5 : (float) (5 * Math.sin(ms / 14.0)), x, y);
        fill.setColor(ContextCompat.getColor(getContext(), R.color.phone));
        r.set(x - 24 * u, y - 44 * u, x + 24 * u, y + 44 * u);
        canvas.drawRoundRect(r, 7 * u, 7 * u, fill);
        fill.setColor(ContextCompat.getColor(getContext(), on ? R.color.colorAccent : R.color.screen));
        r.set(x - 20 * u, y - 37 * u, x + 20 * u, y + 37 * u);
        canvas.drawRoundRect(r, 3 * u, 3 * u, fill);
        canvas.restore();
        if (on) {
            line.setColor(ContextCompat.getColor(getContext(), R.color.colorPrimary));
            line.setStrokeWidth(4 * u);
            for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 3; i++) {
                float far = (38 + 11 * i) * u, high = (16 + 9 * i) * u;
                r.set(x + side * far - 14 * u, y - high, x + side * far + 14 * u, y + high);
                canvas.drawArc(r, side < 0 ? 130 : -50, 100, false, line);
            }
        }
        if (pattern != null && !still) postInvalidateOnAnimation();
    }
}
