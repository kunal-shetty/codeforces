package com.kun.cfdaily.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;

import com.kun.cfdaily.R;

import java.util.ArrayList;
import java.util.List;

/**
 * A winding road of stops: each stop is a round bubble with a label under it, zig-zagging across the width.
 * The road to the next stop is solid in the stop's colour once it is cleared, dashed while still ahead.
 */
public class PathMap extends ViewGroup {

    /** Where each stop sits across the width, repeating. */
    private static final float[] X = {0.5f, 0.78f, 0.5f, 0.22f};

    private final List<View> bubbles = new ArrayList<>();
    private final List<View> labels = new ArrayList<>();
    private final List<Integer> colors = new ArrayList<>();
    private final List<Boolean> cleared = new ArrayList<>();
    private final Paint solid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dashed = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int bubble, row, top;

    public PathMap(Context c) {
        super(c);
        setWillNotDraw(false);
        setClipChildren(false);
        bubble = Ui.dp(c, 84);
        row = Ui.dp(c, 150);
        top = Ui.dp(c, 12);
        float d = getResources().getDisplayMetrics().density;
        solid.setStyle(Paint.Style.STROKE);
        solid.setStrokeWidth(8 * d);
        solid.setStrokeCap(Paint.Cap.ROUND);
        dashed.setStyle(Paint.Style.STROKE);
        dashed.setStrokeWidth(6 * d);
        dashed.setStrokeCap(Paint.Cap.ROUND);
        dashed.setColor(c.getColor(R.color.hairline));
        dashed.setPathEffect(new DashPathEffect(new float[]{2 * d, 14 * d}, 0));
    }

    /** Adds a stop. cleared: the road from this stop to the next is open. */
    public void add(View bubbleView, View label, int color, boolean clearedAfter) {
        bubbles.add(bubbleView);
        labels.add(label);
        colors.add(color);
        cleared.add(clearedAfter);
        addView(bubbleView);
        addView(label);
    }

    public View bubbleAt(int i) {
        return bubbles.get(i);
    }

    public int count() {
        return bubbles.size();
    }

    private float cx(int i, int width) {
        int pad = bubble / 2 + Ui.dp(getContext(), 8);
        return pad + X[i % X.length] * (width - 2 * pad);
    }

    private float cy(int i) {
        return top + bubble / 2f + i * row;
    }

    private int labelWidth(int w) {
        return Math.min(Math.round(w * 0.5f), Ui.dp(getContext(), 180));
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int exact = MeasureSpec.makeMeasureSpec(bubble, MeasureSpec.EXACTLY);
        int labelSpec = MeasureSpec.makeMeasureSpec(labelWidth(w), MeasureSpec.EXACTLY);
        int h = 0;
        for (int i = 0; i < bubbles.size(); i++) {
            bubbles.get(i).measure(exact, exact);
            labels.get(i).measure(labelSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            h = Math.max(h, Math.round(cy(i)) + bubble / 2 + Ui.dp(getContext(), 8) + labels.get(i).getMeasuredHeight());
        }
        setMeasuredDimension(w, h + Ui.dp(getContext(), 8));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l;
        for (int i = 0; i < bubbles.size(); i++) {
            int x = Math.round(cx(i, w)), y = Math.round(cy(i));
            View bv = bubbles.get(i);
            bv.layout(x - bubble / 2, y - bubble / 2, x + bubble / 2, y + bubble / 2);
            View lv = labels.get(i);
            int lw = lv.getMeasuredWidth(), lh = lv.getMeasuredHeight();
            int lx = Math.max(0, Math.min(w - lw, x - lw / 2));
            int ly = y + bubble / 2 + Ui.dp(getContext(), 8);
            lv.layout(lx, ly, lx + lw, ly + lh);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        for (int i = 0; i + 1 < bubbles.size(); i++) {
            float x0 = cx(i, w), y0 = cy(i), x1 = cx(i + 1, w), y1 = cy(i + 1);
            path.reset();
            path.moveTo(x0, y0);
            float mid = (y0 + y1) / 2;
            path.cubicTo(x0, mid, x1, mid, x1, y1);
            if (cleared.get(i)) {
                solid.setColor((colors.get(i) & 0x00FFFFFF) | 0x99000000);
                canvas.drawPath(path, solid);
            } else {
                canvas.drawPath(path, dashed);
            }
        }
    }
}
