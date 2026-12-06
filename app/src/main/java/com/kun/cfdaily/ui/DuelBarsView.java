package com.kun.cfdaily.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.kun.cfdaily.R;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;

/** Seven days side by side: your bar and your friend's bar for each day, with the day's letter under. */
public class DuelBarsView extends View {

    private final Paint mine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint theirs = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint empty = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private int[] a = new int[7], b = new int[7];
    private float grow = 1;

    public DuelBarsView(Context c, AttributeSet attrs) {
        super(c, attrs);
        d = getResources().getDisplayMetrics().density;
        mine.setColor(c.getColor(R.color.mint));
        theirs.setColor(c.getColor(R.color.violet));
        empty.setColor(c.getColor(R.color.raised));
        label.setColor(c.getColor(R.color.faint));
        label.setTextSize(11 * d);
        label.setTextAlign(Paint.Align.CENTER);
        label.setTypeface(getResources().getFont(R.font.hg_semibold));
    }

    public void set(int[] me, int[] them) {
        a = me;
        b = them;
        android.animation.ValueAnimator g = android.animation.ValueAnimator.ofFloat(0, 1);
        g.setDuration(600);
        g.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
        g.addUpdateListener(x -> {
            grow = (float) x.getAnimatedValue();
            invalidate();
        });
        g.start();
    }

    @Override
    protected void onDraw(Canvas c) {
        int max = 1;
        for (int i = 0; i < 7; i++) max = Math.max(max, Math.max(a[i], b[i]));
        float w = getWidth(), h = getHeight();
        float labelH = 18 * d, chartH = h - labelH;
        float slot = w / 7f, bar = Math.min(12 * d, slot / 3.2f), gap = 3 * d, r = bar / 2;
        LocalDate today = LocalDate.now();
        for (int i = 0; i < 7; i++) {
            float cx = slot * i + slot / 2;
            drawBar(c, cx - gap / 2 - bar, bar, chartH, a[i] / (float) max, mine, r);
            drawBar(c, cx + gap / 2, bar, chartH, b[i] / (float) max, theirs, r);
            String day = today.minusDays(6 - i).getDayOfWeek().getDisplayName(TextStyle.NARROW, Locale.getDefault());
            label.setFakeBoldText(i == 6);
            c.drawText(i == 6 ? "Today" : day, cx, h - 4 * d, label);
        }
    }

    private void drawBar(Canvas c, float x, float bar, float chartH, float frac, Paint p, float r) {
        float top = chartH - Math.max(bar, frac * grow * (chartH - 4 * d));
        c.drawRoundRect(x, frac == 0 ? chartH - bar : top, x + bar, chartH, r, r, frac == 0 ? empty : p);
    }
}
