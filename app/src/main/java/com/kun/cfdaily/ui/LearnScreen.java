package com.kun.cfdaily.ui;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.kun.cfdaily.R;
import com.kun.cfdaily.data.LearnDb;
import com.kun.cfdaily.data.Lessons;
import com.kun.cfdaily.data.Lessons.Lesson;
import com.kun.cfdaily.data.Lessons.Track;
import com.kun.cfdaily.data.Lessons.Unit;
import com.kun.cfdaily.data.Mode;
import com.kun.cfdaily.data.Models.Problem;

import java.util.List;

/** Learn tab: bite-size lessons per topic, then real problems on the same topic. */
public class LearnScreen extends Screen {

    private final LinearLayout units;

    public LearnScreen(MainActivity a) {
        super(a, R.layout.screen_learn);
        units = root.findViewById(R.id.ln_units);
    }

    @Override
    public String title() {
        return "Learn";
    }

    @Override
    public void refresh() {
        LearnDb ldb = LearnDb.get(a);
        int today = ldb.todayXp();
        ((TextView) root.findViewById(R.id.ln_goal_label)).setText(today >= LearnDb.DAILY_GOAL ? "Daily goal done" : "Daily goal " + LearnDb.DAILY_GOAL + " XP");
        ((TextView) root.findViewById(R.id.ln_goal_label)).setTextColor(today >= LearnDb.DAILY_GOAL ? 0xFF7EE2B4 : a.getColor(R.color.hero_sub));
        ((TextView) root.findViewById(R.id.ln_xp)).setText(ldb.totalXp() + " XP");
        // MainActivity.select fades a page in from alpha 0 and then refreshes it: that's our cue to animate.
        boolean entering = root.getAlpha() < 0.05f;
        RingView ring = root.findViewById(R.id.ln_ring);
        if (entering) {
            ring.set(0);
            ring.animateTo(today / (float) LearnDb.DAILY_GOAL);
        } else {
            ring.set(today / (float) LearnDb.DAILY_GOAL);
        }
        ((TextView) root.findViewById(R.id.ln_today)).setText(Math.min(today, 999) + "/" + LearnDb.DAILY_GOAL);
        ((TextView) root.findViewById(R.id.ln_streak)).setText(String.valueOf(ldb.streak()));
        ((TextView) root.findViewById(R.id.ln_lessons)).setText(String.valueOf(ldb.lessonsDone()));
        ((TextView) root.findViewById(R.id.ln_stars)).setText(String.valueOf(ldb.starsTotal()));

        units.removeAllViews();
        for (Track t : Lessons.tracks(a)) {
            int cleared = 0;
            for (Unit u : t.units) if (unitDone(u, ldb)) cleared++;
            LinearLayout head = new LinearLayout(a);
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = new TextView(a, null, 0, R.style.Heading);
            name.setText(t.title);
            head.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView count = new TextView(a, null, 0, R.style.Badge);
            Ui.badge(count, (cleared == t.units.size() ? "✓ " : "") + cleared + "/" + t.units.size(), a.getColor(cleared == t.units.size() ? R.color.mint : R.color.subtext));
            head.addView(count);
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hp.topMargin = Ui.dp(a, 10);
            hp.leftMargin = Ui.dp(a, 4);
            hp.rightMargin = Ui.dp(a, 4);
            units.addView(head, hp);
            PathMap map = path(t, ldb);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mp.bottomMargin = Ui.dp(a, 8);
            units.addView(map, mp);
            if (entering) {
                for (int i = 0; i < map.count(); i++) {
                    View b = map.bubbleAt(i);
                    b.setScaleX(0);
                    b.setScaleY(0);
                    b.animate().scaleX(1).scaleY(1).setStartDelay(150 + 90L * i).setDuration(380)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(2f));
                }
            }
        }
        if (entering) {
            for (int i = 0; i < units.getChildCount(); i++) {
                View v = units.getChildAt(i);
                v.setAlpha(0);
                v.animate().alpha(1).setStartDelay(80 + 60L * i).setDuration(300);
            }
        }
    }

    private static boolean unitDone(Unit u, LearnDb ldb) {
        if (u.lessons.isEmpty()) return false;
        for (Lesson l : u.lessons) if (ldb.stars(l.id) == 0) return false;
        return true;
    }

    /**
     * The track as a winding road. A unit opens once the one before it is finished;
     * a unit you've already started stays open whatever happens before it.
     */
    private PathMap path(Track t, LearnDb ldb) {
        PathMap map = new PathMap(a);
        boolean prevDone = true, currentShown = false;
        Unit prev = null;
        for (final Unit u : t.units) {
            int ink = Ui.unitInk(a, u.color);
            int done = 0, stars = 0;
            for (Lesson l : u.lessons) {
                int st = ldb.stars(l.id);
                if (st > 0) done++;
                stars += st;
            }
            boolean finished = done == u.lessons.size() && done > 0;
            boolean open = prevDone || done > 0;
            boolean current = open && !finished && !currentShown;
            if (current) currentShown = true;

            FrameLayout bubble = new FrameLayout(a);
            bubble.setClipChildren(false);
            RingView ring = new RingView(a, null);
            ring.style(a.getColor(R.color.hairline), ink, 6);
            ring.set(u.lessons.isEmpty() ? 0 : done / (float) u.lessons.size());
            bubble.addView(ring, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            TextView face = new TextView(a);
            face.setGravity(Gravity.CENTER);
            face.setText(open ? u.icon : "");
            face.setTextSize(open ? 26 : 20);
            face.setTypeface(a.getResources().getFont(R.font.hg_extrabold));
            face.setTextColor(open ? 0xFFFFFFFF : a.getColor(R.color.faint));
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(open ? ink : a.getColor(R.color.raised));
            face.setBackground(open ? dot : locked(dot, 22));
            face.setElevation(open ? Ui.dp(a, 3) : 0);
            FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            fp.setMargins(Ui.dp(a, 11), Ui.dp(a, 11), Ui.dp(a, 11), Ui.dp(a, 11));
            bubble.addView(face, fp);
            if (finished) {
                TextView check = new TextView(a);
                check.setText("");
                check.setGravity(Gravity.CENTER);
                check.setTextSize(13);
                check.setTypeface(a.getResources().getFont(R.font.hg_extrabold));
                check.setTextColor(0xFF15141A);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(0xFFFFC24D);
                check.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{g, Ui.icon(a, R.drawable.ic_check, 0xFF15141A, 14)}));
                ((android.graphics.drawable.LayerDrawable) check.getBackground()).setLayerGravity(1, Gravity.CENTER);
                ((android.graphics.drawable.LayerDrawable) check.getBackground()).setLayerSize(1, Ui.dp(a, 14), Ui.dp(a, 14));
                check.setBackground(g);
                check.setElevation(Ui.dp(a, 4));
                FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26), Gravity.TOP | Gravity.END);
                bubble.addView(check, kp);
            }

            LinearLayout label = new LinearLayout(a);
            label.setOrientation(LinearLayout.VERTICAL);
            label.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView title = new TextView(a);
            title.setText(u.title);
            title.setGravity(Gravity.CENTER);
            title.setMaxLines(2);
            title.setTextSize(14);
            title.setTypeface(a.getResources().getFont(R.font.hg_semibold));
            title.setTextColor(a.getColor(open ? R.color.text : R.color.faint));
            title.setPadding(Ui.dp(a, 10), Ui.dp(a, 3), Ui.dp(a, 10), Ui.dp(a, 3));
            Ui.tint(title, a.getColor(R.color.bg), 100, 0xFF);
            label.addView(title);
            TextView sub = new TextView(a);
            sub.setGravity(Gravity.CENTER);
            sub.setTextSize(12);
            sub.setTypeface(a.getResources().getFont(R.font.hg_semibold));
            if (current) {
                sub.setText(done == 0 ? "START" : "CONTINUE");
                sub.setTextColor(0xFFFFFFFF);
                sub.setLetterSpacing(0.08f);
                sub.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
                sub.setBackground(pill(ink));
                breathe(face);
            } else {
                sub.setText(finished ? stars(Math.round(stars / (float) u.lessons.size())) : open ? done + "/" + u.lessons.size() : "Locked");
                Ui.glyphs(sub);
                sub.setTextColor(finished ? a.getColor(R.color.amber) : a.getColor(open ? R.color.subtext : R.color.faint));
            }
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sp.topMargin = Ui.dp(a, 4);
            label.addView(sub, sp);

            final Unit before = prev;
            if (open) {
                if (!current) bubble.setStateListAnimator(android.animation.AnimatorInflater.loadStateListAnimator(a, R.animator.press));
                bubble.setOnClickListener(v -> openUnit(u));
            } else {
                bubble.setOnClickListener(v -> {
                    v.animate().cancel();
                    android.animation.ObjectAnimator.ofFloat(v, "translationX", 0, -14, 14, -9, 9, -4, 0).setDuration(380).start();
                    a.snack("Finish " + (before == null ? "the unit before" : before.title) + " to unlock");
                });
            }
            map.add(bubble, label, ink, finished);
            prevDone = finished;
            prev = u;
        }
        return map;
    }

    /** First lesson of the unit not done yet, or -1 when all are done. */
    private static int nextLesson(Unit u, LearnDb ldb) {
        for (Lesson l : u.lessons) if (ldb.stars(l.id) == 0) return l.index;
        return -1;
    }

    /** Sheet with the unit's lessons (each unlocks the next) and real problems on the topic. */
    private void openUnit(final Unit u) {
        LearnDb ldb = LearnDb.get(a);
        int ink = Ui.unitInk(a, u.color), fill = Ui.unitFill(a, u.color);
        int next = nextLesson(u, ldb);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        if (u.summary.length() > 0) {
            TextView about = new TextView(a, null, 0, R.style.Body);
            about.setText(u.summary);
            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ap.bottomMargin = Ui.dp(a, 12);
            list.addView(about, ap);
        }

        for (final Lesson l : u.lessons) {
            int stars = ldb.stars(l.id);
            boolean open = stars > 0 || l.index == next;
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int pad = Ui.dp(a, 12);
            row.setPadding(pad, pad, Ui.dp(a, 16), pad);
            Ui.tint(row, l.index == next ? fill : a.getColor(R.color.raised), 18, 0xFF);

            TextView num = new TextView(a);
            num.setText(stars > 0 ? "✓" : open ? String.valueOf(l.index + 1) : "");
            num.setGravity(Gravity.CENTER);
            num.setTextSize(stars > 0 || open ? 16 : 14);
            num.setTypeface(a.getResources().getFont(R.font.hg_extrabold));
            num.setTextColor(open ? 0xFFFFFFFF : a.getColor(R.color.faint));
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(open ? ink : a.getColor(R.color.hairline));
            num.setBackground(open ? dot : locked(dot, 18));
            Ui.glyphs(num);
            row.addView(num, new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));

            LinearLayout texts = new LinearLayout(a);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(a);
            name.setText(l.title);
            name.setTextSize(16);
            name.setTypeface(a.getResources().getFont(R.font.hg_semibold));
            name.setTextColor(a.getColor(open ? R.color.text : R.color.faint));
            texts.addView(name);
            TextView meta = new TextView(a);
            meta.setText(stars > 0 ? stars(stars) : l.steps.length() + " steps");
            Ui.glyphs(meta);
            meta.setTextSize(13);
            meta.setTextColor(stars > 0 ? a.getColor(R.color.amber) : a.getColor(R.color.faint));
            texts.addView(meta);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            tp.leftMargin = Ui.dp(a, 14);
            row.addView(texts, tp);

            if (l.index == next) {
                TextView go = new TextView(a, null, 0, R.style.Chip);
                go.setText("Start");
                go.setBackground(pill(ink));
                go.setTextColor(0xFFFFFFFF);
                row.addView(go);
                breathe(go);
            }
            if (open) {
                row.setStateListAnimator(android.animation.AnimatorInflater.loadStateListAnimator(a, R.animator.press));
                row.setOnClickListener(v -> {
                    a.hideSheet();
                    Intent i = new Intent(a, LessonActivity.class).putExtra(LessonActivity.EXTRA_LESSON, l.id);
                    v.postDelayed(() -> a.startActivity(i), 180);
                });
            }
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.bottomMargin = Ui.dp(a, 8);
            list.addView(row, rp);
        }

        addPractice(list, u);
        a.showSheet(u.icon + "  " + u.title, list, null, null);
    }

    /** Real unsolved problems with the unit's tag on the current site, easiest first. */
    private void addPractice(LinearLayout list, Unit u) {
        String tag = Mode.lc() ? u.lcTag : u.cfTag;
        if (tag == null || tag.length() == 0) return;
        TextView head = new TextView(a, null, 0, R.style.Heading);
        head.setText("Practice on " + Mode.site());
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(a, 14);
        hp.bottomMargin = Ui.dp(a, 8);
        list.addView(head, hp);
        List<Problem> problems = db.trackProblems(tag, 3);
        if (problems.isEmpty()) {
            TextView t = new TextView(a, null, 0, R.style.Body);
            t.setText(db.problemCount() == 0 ? "Sync to get problems here." : "Nothing unsolved with this tag.");
            list.addView(t);
            return;
        }
        for (final Problem p : problems) {
            View v = a.getLayoutInflater().inflate(R.layout.item_step, list, false);
            Ui.badge(v.findViewById(R.id.tv_rating), Ui.levelText(p.rating), Ui.levelColor(p.rating));
            ((TextView) v.findViewById(R.id.tv_left)).setText(p.name);
            v.setOnClickListener(x -> Ui.open(a, p.url()));
            v.setOnLongClickListener(x -> {
                a.hideSheet();
                v.postDelayed(() -> ProblemSheet.show(a, p, ProblemSheet.HINTS_TAB), 220);
                return true;
            });
            list.addView(v);
        }
    }

    /** Slow pulse that says "tap me"; stops when the sheet closes. */
    private static void breathe(final View v) {
        final android.animation.ObjectAnimator pulse = android.animation.ObjectAnimator.ofPropertyValuesHolder(v,
                android.animation.PropertyValuesHolder.ofFloat("scaleX", 1f, 1.08f),
                android.animation.PropertyValuesHolder.ofFloat("scaleY", 1f, 1.08f));
        pulse.setDuration(700);
        pulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        pulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        pulse.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
                pulse.start();
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                pulse.cancel();
            }
        });
    }

    private static String stars(int n) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 3; i++) s.append(i < n ? '★' : '☆');
        return s.toString();
    }

    /** A round plate with a padlock in the middle. */
    private android.graphics.drawable.Drawable locked(GradientDrawable plate, int iconDp) {
        android.graphics.drawable.LayerDrawable d = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{
                plate, Ui.icon(a, R.drawable.ic_lock, a.getColor(R.color.faint), iconDp)});
        d.setLayerGravity(1, Gravity.CENTER);
        d.setLayerSize(1, Ui.dp(a, iconDp), Ui.dp(a, iconDp));
        return d;
    }

    private GradientDrawable pill(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(Ui.dp(a, 100));
        return g;
    }

}
