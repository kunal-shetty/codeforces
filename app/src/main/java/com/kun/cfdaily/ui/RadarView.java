package com.kun.cfdaily.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import com.kun.cfdaily.R;

import java.util.ArrayList;
import java.util.List;

/** Spider chart: one spoke per tag, the filled shape shows how strong you are on each. Tap a spoke to pick it. */
public class RadarView extends View {

    public interface OnPick {
        void onPick(int index);
    }

    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final float d;
    private final int strongColor, weakColor, textColor, faintColor;
    private List<String> names = new ArrayList<>();
    private float[] values = new float[0];
    private boolean[] weak = new boolean[0];
    private int picked = -1;
    private float grow = 1;
    private OnPick onPick;

    public RadarView(Context c, AttributeSet attrs) {
        super(c, attrs);
        d = getResources().getDisplayMetrics().density;
        strongColor = c.getColor(R.color.violet);
        weakColor = c.getColor(R.color.coral);
        textColor = c.getColor(R.color.text);
        faintColor = c.getColor(R.color.faint);
        grid.setStyle(Paint.Style.STROKE);
        grid.setStrokeWidth(1 * d);
        grid.setColor(c.getColor(R.color.hairline));
        fill.setColor((strongColor & 0x00FFFFFF) | 0x38000000);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(2.5f * d);
        edge.setStrokeJoin(Paint.Join.ROUND);
        edge.setColor(strongColor);
        label.setTextSize(11.5f * d);
        label.setTypeface(getResources().getFont(R.font.hg_semibold));
    }

    public void setOnPick(OnPick p) {
        onPick = p;
    }

    /** values in 0..1; weak spokes get a coral dot. */
    public void setData(List<String> names, float[] values, boolean[] weak, boolean animate) {
        this.names = names;
        this.values = values;
        this.weak = weak;
        if (picked >= names.size()) picked = -1;
        if (animate) {
            ValueAnimator a = ValueAnimator.ofFloat(0, 1);
            a.setDuration(700);
            a.setInterpolator(new DecelerateInterpolator(1.8f));
            a.addUpdateListener(x -> {
                grow = (float) x.getAnimatedValue();
                invalidate();
            });
            a.start();
        } else {
            grow = 1;
            invalidate();
        }
    }

    public void pick(int i) {
        picked = i;
        invalidate();
    }

    private float radius() {
        return Math.min(getWidth() / 2f - 78 * d, getHeight() / 2f - 26 * d);
    }

    private double angle(int i) {
        return -Math.PI / 2 + 2 * Math.PI * i / Math.max(1, names.size());
    }

    @Override
    protected void onDraw(Canvas c) {
        int n = names.size();
        if (n < 3) return;
        float cx = getWidth() / 2f, cy = getHeight() / 2f, r = radius();
        for (int ring = 1; ring <= 4; ring++) {
            Path p = new Path();
            float rr = r * ring / 4f;
            for (int i = 0; i < n; i++) {
                float x = cx + (float) Math.cos(angle(i)) * rr, y = cy + (float) Math.sin(angle(i)) * rr;
                if (i == 0) p.moveTo(x, y);
                else p.lineTo(x, y);
            }
            p.close();
            c.drawPath(p, grid);
        }
        for (int i = 0; i < n; i++) {
            c.drawLine(cx, cy, cx + (float) Math.cos(angle(i)) * r, cy + (float) Math.sin(angle(i)) * r, grid);
        }
        shape.reset();
        for (int i = 0; i < n; i++) {
            float v = Math.max(0.06f, values[i]) * grow * r;
            float x = cx + (float) Math.cos(angle(i)) * v, y = cy + (float) Math.sin(angle(i)) * v;
            if (i == 0) shape.moveTo(x, y);
            else shape.lineTo(x, y);
        }
        shape.close();
        c.drawPath(shape, fill);
        c.drawPath(shape, edge);
        for (int i = 0; i < n; i++) {
            float v = Math.max(0.06f, values[i]) * grow * r;
            float x = cx + (float) Math.cos(angle(i)) * v, y = cy + (float) Math.sin(angle(i)) * v;
            dot.setColor(weak[i] ? weakColor : strongColor);
            c.drawCircle(x, y, (i == picked ? 7 : 4.5f) * d, dot);

            double a = angle(i);
            float lx = cx + (float) Math.cos(a) * (r + 10 * d), ly = cy + (float) Math.sin(a) * (r + 10 * d);
            float cos = (float) Math.cos(a);
            label.setTextAlign(Math.abs(cos) < 0.2f ? Paint.Align.CENTER : cos > 0 ? Paint.Align.LEFT : Paint.Align.RIGHT);
            label.setColor(i == picked ? (weak[i] ? weakColor : strongColor) : weak[i] ? textColor : faintColor);
            label.setFakeBoldText(i == picked);
            float sin = (float) Math.sin(a);
            float baseline = ly - (label.descent() + label.ascent()) / 2 + sin * 6 * d;
            String text = shorten(names.get(i));
            float tw = label.measureText(text);
            // Keep every label inside the view.
            if (label.getTextAlign() == Paint.Align.LEFT) lx = Math.min(lx, getWidth() - tw - 2 * d);
            else if (label.getTextAlign() == Paint.Align.RIGHT) lx = Math.max(lx, tw + 2 * d);
            c.drawText(text, lx, baseline, label);
        }
    }

    private static String shorten(String s) {
        if (s.startsWith("Constructive")) return "Constructive";
        if (s.startsWith("Data Structures")) return "Data Struct.";
        if (s.startsWith("Implementation")) return "Implement.";
        return s.length() <= 13 ? s : s.substring(0, 12) + "…";
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (names.size() < 3) return false;
        if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (e.getAction() != MotionEvent.ACTION_UP) return super.onTouchEvent(e);
        double a = Math.atan2(e.getY() - getHeight() / 2f, e.getX() - getWidth() / 2f);
        int best = 0;
        double bestDiff = 9;
        for (int i = 0; i < names.size(); i++) {
            double diff = Math.abs(Math.atan2(Math.sin(a - angle(i)), Math.cos(a - angle(i))));
            if (diff < bestDiff) {
                bestDiff = diff;
                best = i;
            }
        }
        picked = best;
        invalidate();
        performClick();
        if (onPick != null) onPick.onPick(best);
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
