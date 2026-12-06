package com.kun.cfdaily.ui;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.kun.cfdaily.R;
import com.kun.cfdaily.data.Badges;
import com.kun.cfdaily.data.Badges.Badge;
import com.kun.cfdaily.data.Mode;
import com.kun.cfdaily.data.Models.Friend;
import com.kun.cfdaily.data.Models.Problem;
import com.kun.cfdaily.data.Models.DailyItem;
import com.kun.cfdaily.data.Models.RatingPoint;
import com.kun.cfdaily.data.Models.TagStat;
import com.kun.cfdaily.data.Recommender;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatsScreen extends Screen {

    private final TextView tvGraph;
    private final RatingGraphView graph;
    private final RadarView radar;
    private final TextView tvRadar;
    private final FlowLayout radarDrill;
    private List<TagStat> radarStats = new ArrayList<TagStat>();
    private boolean entering;
    private final LinearLayout tagList;
    private final LinearLayout historyList;
    private final HeatmapView heatmap;
    private final RatingBarsView bars;
    private final TextView tvHeatmap;
    private final TextView tvBars;
    private Map<String, Integer> solveDays;
    private final Coach coach;
    private static final int[] TAG_COLORS = {R.color.blue, R.color.violet, R.color.pink, R.color.mint, R.color.amber, R.color.coral};

    public StatsScreen(MainActivity a) {
        super(a, R.layout.screen_stats);
        tvGraph = root.findViewById(R.id.tv_graph);
        graph = root.findViewById(R.id.graph);
        radar = root.findViewById(R.id.radar);
        tvRadar = root.findViewById(R.id.tv_radar);
        radarDrill = root.findViewById(R.id.radar_drill);
        radar.setOnPick(this::describeTag);
        root.findViewById(R.id.btn_badges).setOnClickListener(v -> allBadges());
        root.findViewById(R.id.btn_acs).setOnClickListener(v -> allAcs());
        tagList = root.findViewById(R.id.tag_list);
        historyList = root.findViewById(R.id.history_list);
        heatmap = root.findViewById(R.id.heatmap);
        bars = root.findViewById(R.id.bars);
        tvHeatmap = root.findViewById(R.id.tv_heatmap);
        tvBars = root.findViewById(R.id.tv_bars);
        coach = new Coach(a, root);
        heatmap.setOnDayTap((day, count) -> tvHeatmap.setText(day.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())) + "  •  " + count + (Mode.lc() ? " submissions" : " solved")));
        bars.setOnBarTap((rating, count) -> tvBars.setText(rating + "  •  " + count + " solved"));
        // Posted: changing text in the middle of a layout pass would not re-measure the caption.
        heatmap.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol) heatmap.post(this::heatmapSummary);
        });
    }

    @Override
    public String title() {
        return "Stats";
    }

    private void tile(int tileId, int valueId, String value, int color) {
        Ui.tint(root.findViewById(tileId), color, 20, 0xFF);
        ((TextView) root.findViewById(valueId)).setText(value);
    }

    private void heatmapSummary() {
        if (solveDays == null || heatmap.getWidth() == 0) return;
        LocalDate d = heatmap.firstDay();
        LocalDate today = LocalDate.now();
        int total = 0;
        int active = 0;
        while (!d.isAfter(today)) {
            Integer n = solveDays.get(d.toString());
            if (n != null) {
                total += n;
                active++;
            }
            d = d.plusDays(1);
        }
        tvHeatmap.setText(total + (Mode.lc() ? " submissions  •  " : " solved  •  ") + active + " active days  •  " + heatmap.weeks() + " weeks");
    }

    @Override
    public void refresh() {
        // MainActivity.select fades a page in from alpha 0 and then refreshes it: that's our cue to animate.
        entering = root.getAlpha() < 0.05f;
        coach.render();
        badges();
        recentAcs();
        headToHead();
        tagRadar();
        int[] s = db.streaks();
        int[] t = db.dailyTotals();
        tile(R.id.tile_streak, R.id.st_streak, String.valueOf(s[0]), a.getColor(R.color.p_butter));
        tile(R.id.tile_best, R.id.st_best, String.valueOf(s[1]), a.getColor(R.color.p_rose));
        tile(R.id.tile_solved, R.id.st_solved, Ui.compact(db.solvedCount()), a.getColor(R.color.p_mint));
        tile(R.id.tile_daily, R.id.st_daily, t[1] + "/" + t[0], a.getColor(R.color.p_sky));

        solveDays = db.solveDays();
        heatmap.setData(solveDays);
        heatmapSummary();

        List<int[]> byRating = Mode.lc() ? new ArrayList<int[]>() : db.solvedByRating();
        bars.setData(byRating);
        bars.setVisibility(byRating.isEmpty() ? View.GONE : View.VISIBLE);
        if (Mode.lc()) {
            ((TextView) root.findViewById(R.id.tv_bars_title)).setText("Solved by difficulty");
            LinearLayout diffList = root.findViewById(R.id.diff_list);
            diffList.setVisibility(View.VISIBLE);
            diffList.removeAllViews();
            String[] names = {"Easy", "Medium", "Hard"};
            for (int d = 1; d <= 3; d++) {
                int solved = db.kvInt("solved_" + d, 0);
                int all = Math.max(1, db.kvInt("all_" + d, 0));
                View v = a.getLayoutInflater().inflate(R.layout.item_meter, diffList, false);
                ((TextView) v.findViewById(R.id.tv_left)).setText(names[d - 1]);
                ((MeterView) v.findViewById(R.id.meter)).set(solved / (float) all, Ui.levelColor(d));
                ((TextView) v.findViewById(R.id.tv_right)).setText(solved + "/" + all);
                diffList.addView(v);
            }
            tvBars.setText(db.solvedCount() + " solved in total");
        } else if (byRating.isEmpty()) {
            tvBars.setText("Nothing rated solved yet");
        } else {
            int n = 0;
            long sum = 0;
            for (int i = 0; i < byRating.size(); i++) {
                n += byRating.get(i)[1];
                sum += (long) byRating.get(i)[0] * byRating.get(i)[1];
            }
            tvBars.setText(n + " rated  •  avg " + (sum / n) + "  •  max " + byRating.get(byRating.size() - 1)[0]);
        }

        List<RatingPoint> pts = db.ratingHistory();
        graph.setData(pts);
        graph.setVisibility(pts.isEmpty() ? View.GONE : View.VISIBLE);
        if (pts.isEmpty()) {
            tvGraph.setText("No rated contests yet");
        } else {
            int max = 0;
            for (int i = 0; i < pts.size(); i++) max = Math.max(max, pts.get(i).newRating);
            RatingPoint last = pts.get(pts.size() - 1);
            int delta = last.newRating - last.oldRating;
            tvGraph.setText(pts.size() + " contests  •  peak " + max + "  •  last " + (delta >= 0 ? "+" : "") + delta);
        }

        // Tags: the most practised as bars. The weak ones live on the radar above.
        List<TagStat> stats = new ArrayList<TagStat>(db.tagStats().values());
        tagList.removeAllViews();
        Collections.sort(stats, (x, y) -> y.solved - x.solved);
        int top = stats.isEmpty() ? 1 : Math.max(1, stats.get(0).solved);
        for (int i = 0; i < Math.min(10, stats.size()); i++) {
            TagStat ts = stats.get(i);
            View v = a.getLayoutInflater().inflate(R.layout.item_meter, tagList, false);
            ((TextView) v.findViewById(R.id.tv_left)).setText(Ui.tag(ts.tag));
            ((MeterView) v.findViewById(R.id.meter)).set(ts.solved / (float) top, a.getColor(TAG_COLORS[i % TAG_COLORS.length]));
            ((TextView) v.findViewById(R.id.tv_right)).setText(String.valueOf(ts.solved));
            tagList.addView(v);
        }
        if (stats.isEmpty()) row(tagList, "Sync with a handle to see tags", "", 0);

        historyList.removeAllViews();
        List<DailyItem> hist = db.history(Recommender.today(), 30);
        if (hist.isEmpty()) row(historyList, "Past picks show up here", "", 0);
        for (int i = 0; i < hist.size(); i++) {
            final DailyItem it = hist.get(i);
            boolean solved = it.solved || it.problem.solved;
            View v = row(historyList, it.day.substring(5) + "   " + it.problem.name, solved ? "✓" : Ui.levelText(it.problem.rating),
                    solved ? a.getColor(R.color.good) : Ui.levelColor(it.problem.rating));
            v.setOnClickListener(x -> Ui.open(a, it.problem.url()));
        }
    }

    // ---------------------------------------------------------------- badges

    private void badges() {
        List<Badge> all = Badges.all(a);
        List<Badge> shown = new ArrayList<Badge>(all);
        int earned = 0;
        for (Badge b : all) if (b.earned()) earned++;
        // Earned first, then the ones you're closest to.
        Collections.sort(shown, (x, y) -> {
            if (x.earned() != y.earned()) return x.earned() ? -1 : 1;
            return Float.compare(y.have / (float) y.need, x.have / (float) x.need);
        });
        Ui.badge(root.findViewById(R.id.badge_count), earned + " / " + all.size(), a.getColor(R.color.amber));
        LinearLayout grid = root.findViewById(R.id.badge_grid);
        badgeGrid(grid, shown.subList(0, Math.min(6, shown.size())));
    }

    private void badgeGrid(LinearLayout grid, List<Badge> list) {
        grid.removeAllViews();
        LinearLayout row = null;
        for (int i = 0; i < list.size(); i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(a);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) rp.topMargin = Ui.dp(a, 8);
                grid.addView(row, rp);
            }
            View tile = badgeTile(list.get(i));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i % 3 != 2) tp.rightMargin = Ui.dp(a, 8);
            row.addView(tile, tp);
            if (entering) {
                tile.setScaleX(0.6f);
                tile.setScaleY(0.6f);
                tile.setAlpha(0);
                tile.animate().scaleX(1).scaleY(1).alpha(1).setStartDelay(100 + 50L * i).setDuration(300)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(2f));
            }
        }
        // Keep the last row's tiles the same width as the rows above.
        if (row != null) {
            for (int k = list.size() % 3; k != 0 && k < 3; k++) {
                View pad = new View(a);
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, 1, 1);
                if (k != 2) tp.rightMargin = Ui.dp(a, 8);
                row.addView(pad, tp);
            }
        }
    }

    private View badgeTile(final Badge b) {
        boolean got = b.earned();
        int ink = a.getColor(Badges.INKS[b.color]);
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 10));
        Ui.tint(t, got ? a.getColor(Badges.FILLS[b.color]) : a.getColor(R.color.raised), 18, 0xFF);
        t.setStateListAnimator(android.animation.AnimatorInflater.loadStateListAnimator(a, R.animator.press));
        t.addView(badgeIcon(b, 46), new LinearLayout.LayoutParams(Ui.dp(a, 46), Ui.dp(a, 46)));
        TextView name = new TextView(a);
        name.setText(b.name);
        name.setTextSize(12);
        name.setGravity(Gravity.CENTER);
        name.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setTypeface(a.getResources().getFont(R.font.hg_semibold));
        name.setTextColor(got ? ink : a.getColor(R.color.faint));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.topMargin = Ui.dp(a, 4);
        t.addView(name, np);
        if (!got && b.need > 1) {
            MeterView m = new MeterView(a, null);
            m.set(b.have / (float) b.need, ink);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 5));
            mp.topMargin = Ui.dp(a, 6);
            mp.leftMargin = mp.rightMargin = Ui.dp(a, 10);
            t.addView(m, mp);
        }
        t.setOnClickListener(v -> showBadge(b));
        return t;
    }

    /** The badge's icon on a round plate: white on its colour once earned, faint on grey before. */
    private View badgeIcon(Badge b, int sizeDp) {
        boolean got = b.earned();
        android.widget.ImageView v = new android.widget.ImageView(a);
        v.setImageResource(b.icon);
        v.setImageTintList(android.content.res.ColorStateList.valueOf(got ? 0xFFFFFFFF : a.getColor(R.color.faint)));
        int pad = Ui.dp(a, sizeDp * 0.24f);
        v.setPadding(pad, pad, pad, pad);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(got ? a.getColor(Badges.INKS[b.color]) : a.getColor(R.color.hairline));
        v.setBackground(g);
        if (got) v.setElevation(Ui.dp(a, 2));
        return v;
    }

    private void showBadge(Badge b) {
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        int size = Ui.dp(a, 104);
        body.addView(badgeIcon(b, 104), new LinearLayout.LayoutParams(size, size));
        TextView how = new TextView(a, null, 0, R.style.Body);
        how.setGravity(Gravity.CENTER);
        how.setText(b.how);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = Ui.dp(a, 14);
        body.addView(how, hp);
        TextView state = new TextView(a, null, 0, R.style.Badge);
        int ink = a.getColor(b.earned() ? Badges.INKS[b.color] : R.color.subtext);
        Ui.badge(state, b.earned() ? "✓ Earned" : Math.min(b.have, b.need) + " / " + b.need, ink);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = Ui.dp(a, 12);
        body.addView(state, sp);
        a.showSheet(b.name, body, null, null);
    }

    private void allBadges() {
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        List<Badge> practice = new ArrayList<Badge>(), learn = new ArrayList<Badge>();
        for (Badge b : Badges.all(a)) (b.learn ? learn : practice).add(b);
        boolean was = entering;
        entering = false;
        String[] heads = {"Practice on " + Mode.site(), "Learn"};
        List<List<Badge>> groups = new ArrayList<List<Badge>>();
        groups.add(practice);
        groups.add(learn);
        for (int i = 0; i < 2; i++) {
            TextView h = new TextView(a, null, 0, R.style.Heading);
            h.setText(heads[i]);
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) hp.topMargin = Ui.dp(a, 18);
            body.addView(h, hp);
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            badgeGrid(grid, groups.get(i));
            body.addView(grid);
        }
        entering = was;
        a.showSheet("Badges", body, null, null);
    }

    // ---------------------------------------------------------------- recent accepted

    private void recentAcs() {
        LinearLayout list = root.findViewById(R.id.ac_list);
        list.removeAllViews();
        List<Object[]> acs = db.recentAcs(6);
        Ui.badge(root.findViewById(R.id.ac_week), db.weekSolved() + " this week", a.getColor(R.color.mint));
        if (acs.isEmpty()) {
            TextView t = new TextView(a, null, 0, R.style.Body);
            t.setText(db.kv("handle", "").length() == 0 ? "Add your handle in Profile." : "Nothing accepted yet. Go get one!");
            list.addView(t);
        }
        for (Object[] row : acs) acRow(list, (Problem) row[0], (Long) row[1], false);
        root.findViewById(R.id.btn_acs).setVisibility(acs.size() < 6 ? View.GONE : View.VISIBLE);
    }

    private void acRow(LinearLayout list, final Problem p, long seconds, boolean clock) {
        LinearLayout v = (LinearLayout) a.getLayoutInflater().inflate(R.layout.item_step, list, false);
        Ui.badge(v.findViewById(R.id.tv_rating), Ui.levelText(p.rating), Ui.levelColor(p.rating));
        ((TextView) v.findViewById(R.id.tv_left)).setText(p.name);
        TextView when = new TextView(a, null, 0, R.style.Label);
        when.setText(clock ? new java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(new java.util.Date(seconds * 1000L))
                : Ui.span(System.currentTimeMillis() - seconds * 1000L).replaceAll(" \\d+[hm]$", "") + " ago");
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wp.leftMargin = Ui.dp(a, 10);
        v.addView(when, wp);
        v.setOnClickListener(x -> Ui.open(a, p.url()));
        v.setOnLongClickListener(x -> {
            a.hideSheet();
            v.postDelayed(() -> ProblemSheet.show(a, p, ProblemSheet.HINTS_TAB), 220);
            return true;
        });
        list.addView(v);
    }

    /** Every accepted problem, newest first, under a header for each day. */
    private void allAcs() {
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        List<Object[]> acs = db.recentAcs(300);
        java.time.ZoneId zone = java.time.ZoneId.systemDefault();
        LocalDate today = LocalDate.now();
        String lastDay = "";
        for (Object[] row : acs) {
            LocalDate day = java.time.Instant.ofEpochSecond((Long) row[1]).atZone(zone).toLocalDate();
            String label = day.equals(today) ? "Today" : day.equals(today.minusDays(1)) ? "Yesterday"
                    : day.format(DateTimeFormatter.ofPattern(day.getYear() == today.getYear() ? "EEE d MMM" : "d MMM yyyy", Locale.getDefault()));
            if (!label.equals(lastDay)) {
                TextView h = new TextView(a, null, 0, R.style.Label);
                h.setText(label);
                h.setTypeface(a.getResources().getFont(R.font.hg_semibold));
                LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                hp.topMargin = Ui.dp(a, lastDay.length() == 0 ? 0 : 16);
                body.addView(h, hp);
                lastDay = label;
            }
            acRow(body, (Problem) row[0], (Long) row[1], true);
        }
        a.showSheet("Recent ACs", body, null, null);
    }

    // ---------------------------------------------------------------- head to head

    private void headToHead() {
        View card = root.findViewById(R.id.h2h_card);
        List<Friend> friends = db.friends();
        String handle = db.kv("handle", "");
        if (friends.isEmpty() || handle.length() == 0) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        String pick = db.kv("h2h", "");
        Friend them = friends.get(0);
        for (Friend f : friends) if (f.handle.equalsIgnoreCase(pick)) them = f;

        FlowLayout chips = root.findViewById(R.id.h2h_pick);
        chips.removeAllViews();
        for (final Friend f : friends) {
            TextView chip = (TextView) a.getLayoutInflater().inflate(R.layout.chip, chips, false);
            chip.setText(f.handle);
            if (f == them) {
                chip.setBackgroundResource(R.drawable.bg_chip_on);
                chip.setTextColor(a.getColor(R.color.on_primary));
            }
            chip.setOnClickListener(v -> {
                db.setKv("h2h", f.handle);
                entering = true;
                headToHead();
                entering = false;
            });
            chips.addView(chip);
        }
        chips.setVisibility(friends.size() > 1 ? View.VISIBLE : View.GONE);

        Friend me = new Friend();
        me.handle = handle;
        me.rating = db.kvInt("rating", 0);
        me.maxRating = db.kvInt("max_rating", 0);
        me.week = db.weekSolved();
        me.days = db.weekDays();

        int mint = a.getColor(R.color.mint), violet = a.getColor(R.color.violet);
        LinearLayout body = root.findViewById(R.id.h2h_body);
        body.removeAllViews();

        LinearLayout faces = new LinearLayout(a);
        faces.setGravity(Gravity.CENTER_VERTICAL);
        faces.addView(person(me, mint, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView vs = new TextView(a);
        vs.setText("VS");
        vs.setTextSize(15);
        vs.setTypeface(a.getResources().getFont(R.font.hg_extrabold));
        vs.setTextColor(a.getColor(R.color.faint));
        faces.addView(vs);
        faces.addView(person(them, violet, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        body.addView(faces);

        int[] score = new int[2];
        LinearLayout rows = new LinearLayout(a);
        rows.setOrientation(LinearLayout.VERTICAL);
        stat(rows, "Rating", me.rating, them.rating, score);
        if (me.maxRating > 0 && them.maxRating > 0) stat(rows, "Peak", me.maxRating, them.maxRating, score);
        stat(rows, "This week", me.week, them.week, score);
        stat(rows, "Active days", me.activeDays(), them.activeDays(), score);

        TextView verdict = new TextView(a);
        verdict.setGravity(Gravity.CENTER);
        verdict.setTextSize(15);
        verdict.setTypeface(a.getResources().getFont(R.font.hg_extrabold));
        verdict.setPadding(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 8));
        int vc = score[0] > score[1] ? mint : score[1] > score[0] ? violet : a.getColor(R.color.amber);
        verdict.setText(score[0] > score[1] ? "You lead " + score[0] + "–" + score[1]
                : score[1] > score[0] ? them.handle + " leads " + score[1] + "–" + score[0] : "Tied " + score[0] + "–" + score[1]);
        verdict.setTextColor(vc);
        Ui.iconStart(verdict, score[0] == score[1] ? R.drawable.ic_handshake : score[0] > score[1] ? R.drawable.ic_tab_contests : R.drawable.ic_crown, vc, 18);
        Ui.tint(verdict, vc, 100, Ui.dark ? 0x30 : 0x22);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vp.gravity = Gravity.CENTER_HORIZONTAL;
        vp.topMargin = Ui.dp(a, 14);
        vp.bottomMargin = Ui.dp(a, 6);
        body.addView(verdict, vp);
        body.addView(rows);
        if (entering) {
            verdict.setScaleX(0.4f);
            verdict.setScaleY(0.4f);
            verdict.animate().scaleX(1).scaleY(1).setStartDelay(250).setDuration(380).setInterpolator(new android.view.animation.OvershootInterpolator(2.5f));
        }
        DuelBarsView bars = root.findViewById(R.id.h2h_bars);
        bars.setVisibility(me.activeDays() + them.activeDays() == 0 ? View.GONE : View.VISIBLE);
        bars.set(me.days, them.days);
    }

    private View person(Friend f, int color, boolean left) {
        LinearLayout p = new LinearLayout(a);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView avatar = new TextView(a);
        avatar.setText(f.handle.substring(0, 1).toUpperCase(Locale.ROOT));
        avatar.setGravity(Gravity.CENTER);
        avatar.setTextSize(20);
        avatar.setTypeface(a.getResources().getFont(R.font.hg_extrabold));
        avatar.setTextColor(0xFFFFFFFF);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        avatar.setBackground(g);
        p.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(a, 52), Ui.dp(a, 52)));
        TextView name = new TextView(a);
        name.setText(left ? "You" : f.handle);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setTextSize(14);
        name.setTypeface(a.getResources().getFont(R.font.hg_semibold));
        name.setTextColor(a.getColor(R.color.text));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.topMargin = Ui.dp(a, 6);
        p.addView(name, np);
        return p;
    }

    /** One line of the duel: both values, the bigger one bold in its owner's colour, a split bar under. */
    private void stat(LinearLayout rows, String label, int mine, int theirs, int[] score) {
        boolean rating = label.equals("Rating") || label.equals("Peak");
        int mint = a.getColor(R.color.mint), violet = a.getColor(R.color.violet), faint = a.getColor(R.color.faint);
        if (mine > theirs) score[0]++;
        else if (theirs > mine) score[1]++;
        LinearLayout line = new LinearLayout(a);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView l = value(mine > 0 || !rating ? String.valueOf(mine) : "–", mine >= theirs && mine > 0 ? mint : faint, mine > theirs);
        TextView mid = new TextView(a, null, 0, R.style.Label);
        mid.setText(label);
        mid.setGravity(Gravity.CENTER);
        TextView r = value(theirs > 0 || !rating ? String.valueOf(theirs) : "–", theirs >= mine && theirs > 0 ? violet : faint, theirs > mine);
        r.setGravity(Gravity.END);
        line.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        line.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
        line.addView(r, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(a, 10);
        rows.addView(line, lp);

        // Split bar: your share on the left in mint, theirs on the right in violet.
        LinearLayout bar = new LinearLayout(a);
        int total = Math.max(0, mine) + Math.max(0, theirs);
        View left = new View(a), right = new View(a);
        Ui.tint(left, total == 0 ? a.getColor(R.color.raised) : mint, 3, 0xFF);
        Ui.tint(right, total == 0 ? a.getColor(R.color.raised) : violet, 3, 0xFF);
        float lw = total == 0 ? 1 : Math.max(0.02f, mine / (float) total), rw = total == 0 ? 1 : Math.max(0.02f, theirs / (float) total);
        LinearLayout.LayoutParams a1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, lw);
        a1.rightMargin = Ui.dp(a, 2);
        bar.addView(left, a1);
        bar.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, rw));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 6));
        bp.topMargin = Ui.dp(a, 5);
        rows.addView(bar, bp);
    }

    private TextView value(String text, int color, boolean win) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextSize(win ? 20 : 17);
        t.setTypeface(a.getResources().getFont(win ? R.font.hg_extrabold : R.font.hg_semibold));
        t.setTextColor(color);
        return t;
    }

    // ---------------------------------------------------------------- tag radar

    private void tagRadar() {
        View card = root.findViewById(R.id.radar_card);
        List<TagStat> stats = new ArrayList<TagStat>(db.tagStats().values());
        List<TagStat> pick = new ArrayList<TagStat>();
        for (TagStat t : stats) if (t.solved + t.failed >= (Mode.lc() ? 1 : 2) && !t.tag.startsWith("*")) pick.add(t);
        // The 8 tags you've tried most, then laid out around the circle in alphabetical order.
        Collections.sort(pick, (x, y) -> (y.solved + y.failed) - (x.solved + x.failed));
        if (pick.size() > 8) pick = new ArrayList<TagStat>(pick.subList(0, 8));
        if (pick.size() < 3) {
            card.setVisibility(View.GONE);
            return;
        }
        card.setVisibility(View.VISIBLE);
        Collections.sort(pick, (x, y) -> x.tag.compareTo(y.tag));
        radarStats = pick;
        int maxSolved = 1;
        for (TagStat t : pick) maxSolved = Math.max(maxSolved, t.solved);
        float[] values = new float[pick.size()];
        List<String> names = new ArrayList<String>();
        for (int i = 0; i < pick.size(); i++) {
            TagStat t = pick.get(i);
            // LeetCode only tells us solve counts, so strength there is how much you've done compared with your best tag.
            values[i] = Mode.lc() ? (float) Math.sqrt(t.solved / (float) maxSolved) : (float) (1 - t.weakness());
            names.add(Ui.tag(t.tag));
        }
        // Strong coders score high everywhere, so stretch the spread: the shape shows your best and worst relative to each other.
        float lo = 1, hi = 0;
        for (float v : values) {
            lo = Math.min(lo, v);
            hi = Math.max(hi, v);
        }
        for (int i = 0; i < values.length; i++) values[i] = hi - lo < 0.001f ? 0.8f : 0.2f + 0.8f * (values[i] - lo) / (hi - lo);
        Integer[] order = new Integer[values.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Arrays.sort(order, (x, y) -> Float.compare(values[x], values[y]));
        boolean[] weak = new boolean[values.length];
        for (int i = 0; i < Math.min(3, order.length); i++) weak[order[i]] = true;
        radar.setData(names, values, weak, entering);
        radar.pick(-1);
        tvRadar.setText("Tap a spoke for details");

        radarDrill.removeAllViews();
        for (int i = 0; i < Math.min(3, order.length); i++) {
            final TagStat t = pick.get(order[i]);
            TextView chip = (TextView) a.getLayoutInflater().inflate(R.layout.chip, radarDrill, false);
            chip.setText(Ui.tag(t.tag));
            chip.setTextColor(a.getColor(R.color.coral));
            Ui.iconStart(chip, R.drawable.ic_target, a.getColor(R.color.coral), 18);
            chip.setOnClickListener(v -> drill(t.tag));
            radarDrill.addView(chip);
        }
    }

    private void describeTag(int i) {
        if (i < 0 || i >= radarStats.size()) return;
        TagStat t = radarStats.get(i);
        String text = Ui.tag(t.tag) + "  •  " + t.solved + " solved";
        if (!Mode.lc()) {
            text += "  •  " + t.failed + " not yet";
            if (t.avgRating() > 0) text += "  •  avg " + t.avgRating();
        }
        tvRadar.setText(text);
    }

    /** Unsolved problems with the tag around your level. */
    private void drill(String tag) {
        int target = Recommender.slotTarget(db, 1);
        List<Problem> list = new ArrayList<Problem>(db.ladderPicks(tag, target, 5));
        int[] around = Mode.lc() ? new int[]{target - 1, target + 1} : new int[]{target + 100, target - 100, target + 200};
        for (int r : around) {
            if (list.size() >= 5) break;
            for (Problem p : db.ladderPicks(tag, r, 5 - list.size())) list.add(p);
        }
        if (list.isEmpty()) list.addAll(db.trackProblems(tag, 5));
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        if (list.isEmpty()) {
            TextView t = new TextView(a, null, 0, R.style.Body);
            t.setText(db.problemCount() == 0 ? "Sync to get problems here." : "Nothing unsolved with this tag.");
            body.addView(t);
        }
        for (final Problem p : list) {
            View v = a.getLayoutInflater().inflate(R.layout.item_step, body, false);
            Ui.badge(v.findViewById(R.id.tv_rating), Ui.levelText(p.rating), Ui.levelColor(p.rating));
            ((TextView) v.findViewById(R.id.tv_left)).setText(p.name);
            v.setOnClickListener(x -> Ui.open(a, p.url()));
            v.setOnLongClickListener(x -> {
                a.hideSheet();
                v.postDelayed(() -> ProblemSheet.show(a, p, ProblemSheet.HINTS_TAB), 220);
                return true;
            });
            body.addView(v);
        }
        a.showSheet(Ui.tag(tag), body, null, null);
    }

    private View row(LinearLayout parent, String left, String right, int rightColor) {
        View v = a.getLayoutInflater().inflate(R.layout.item_row, parent, false);
        ((TextView) v.findViewById(R.id.tv_left)).setText(left);
        TextView r = v.findViewById(R.id.tv_right);
        r.setText(right);
        if (rightColor != 0) r.setTextColor(rightColor);
        Ui.glyphs(r);
        parent.addView(v);
        return v;
    }
}
