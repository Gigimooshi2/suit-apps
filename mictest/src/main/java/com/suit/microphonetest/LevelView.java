package com.suit.microphonetest;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** The last few seconds of sound as bars, the newest on the right. */
public final class LevelView extends View {

    private final float[] bars = new float[50];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public LevelView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setColor(context.getColor(R.color.colorPrimary));
    }

    void clear() {
        java.util.Arrays.fill(bars, 0);
        invalidate();
    }

    void add(float share) {
        System.arraycopy(bars, 1, bars, 0, bars.length - 1);
        bars[bars.length - 1] = share;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float step = getWidth() / (float) bars.length, half = step * 0.32f, middle = getHeight() / 2f;
        for (int i = 0; i < bars.length; i++) {
            float x = step * (i + 0.5f), h = Math.max(half, bars[i] * middle);
            canvas.drawRoundRect(x - half, middle - h, x + half, middle + h, half, half, paint);
        }
    }
}
