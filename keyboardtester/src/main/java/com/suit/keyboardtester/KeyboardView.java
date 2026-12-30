package com.suit.keyboardtester;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.View;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

import androidx.core.content.ContextCompat;

/** Draws the keyboard. Wide screens show it as it stands on a desk, upright phones put the right-hand keys below. */
public class KeyboardView extends View {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float dp = getResources().getDisplayMetrics().density;
    private final DashPathEffect dashes = new DashPathEffect(new float[]{3 * dp, 3 * dp}, 0);
    private Board board = new Board();
    private boolean mainOnly, typing;

    public KeyboardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        setFocusable(true);
        setFocusableInTouchMode(true);
        if (android.os.Build.VERSION.SDK_INT >= 26) setDefaultFocusHighlightEnabled(false);
    }

    void setBoard(Board board) { this.board = board; invalidate(); }

    /** A phone's own keyboard has none of the right-hand keys, and it takes half of the screen. */
    void setMainOnly(boolean on) {
        if (mainOnly == on) return;
        mainOnly = on;
        invalidate();
    }

    /** While this is on, the phone's keyboard may type into this view, and its keys arrive as key events. */
    void setTyping(boolean on) { typing = on; }

    @Override public boolean onCheckIsTextEditor() { return typing; }

    @Override public InputConnection onCreateInputConnection(EditorInfo info) {
        if (!typing) return null;
        info.inputType = InputType.TYPE_NULL;
        info.imeOptions = EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_EXTRACT_UI;
        return new BaseInputConnection(this, false);
    }

    private int color(int id) { return ContextCompat.getColor(getContext(), id); }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        boolean wide = !mainOnly && w > 1.5f * h;
        float unit = w / (wide ? 22.5f : Board.MAIN_WIDTH);
        float rows = mainOnly || wide ? Board.ROWS : 2 * Board.ROWS + .4f;
        float row = Math.min(h / rows, unit * (wide ? 1.3f : 1.6f));
        float top = (h - rows * row) / 2;
        for (int i = 0; i < board.keys.size(); i++) {
            Board.Key k = board.keys.get(i);
            if (!board.isShown(i) || mainOnly && k.block != Board.MAIN) continue;
            float left = 0, up = top, size = unit;
            if (k.block != Board.MAIN && wide) left = (k.block == Board.NAV ? 15.25f : 18.5f) * unit;
            else if (k.block != Board.MAIN) {  // below the main keys, half as wide again
                left = (k.block == Board.NAV ? 1.875f : 7.125f) * unit;
                up = top + (Board.ROWS + .4f) * row;
                size = 1.5f * unit;
            }
            float gap = Math.min(size, row) * .05f;
            r.set(left + k.x * size + gap, up + k.y * row + gap, left + (k.x + k.w) * size - gap, up + (k.y + k.h) * row - gap);
            draw(canvas, k, board.isHeld(i), board.tested.contains(i), Math.min(size, row));
        }
    }

    private void draw(Canvas canvas, Board.Key k, boolean held, boolean tested, float cell) {
        float round = cell * .16f;
        boolean dashed = k.kept() && !tested;
        fill.setColor(color(held ? R.color.held : tested ? R.color.tested : R.color.key));
        line.setColor(color(held ? R.color.held : tested ? R.color.tested : R.color.key_line));
        line.setPathEffect(dashed ? dashes : null);
        if (!dashed) canvas.drawRoundRect(r, round, round, fill);
        canvas.drawRoundRect(r, round, round, line);
        text.setColor(color(held ? R.color.held_text : tested ? R.color.tested_text : R.color.key_text));
        text.setAlpha(dashed ? 150 : 255);
        text.setTextSize(Math.min(cell * .5f, 20 * dp));
        float wide = text.measureText(k.label), room = r.width() - cell * .12f;
        if (wide > room) text.setTextSize(text.getTextSize() * room / wide);
        canvas.drawText(k.label, r.centerX(), r.centerY() - (text.ascent() + text.descent()) / 2, text);
    }
}
