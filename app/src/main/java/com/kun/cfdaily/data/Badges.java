package com.kun.cfdaily.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.kun.cfdaily.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Achievements worked out from what the app already knows, so nothing needs storing except which ones
 * you've already been told about. Practice badges are per site; learning badges are shared.
 */
public class Badges {

    public static class Badge {
        /** Unique across sites: practice ids start with cf. or lc. */
        public String id;
        public int icon;
        public String name;
        public String how;
        /** Colour pair index: 0 mint, 1 sky, 2 lilac, 3 peach, 4 butter, 5 rose. */
        public int color;
        public int have;
        public int need;
        public boolean learn;

        public boolean earned() {
            return have >= need;
        }
    }

    public static final int[] FILLS = {R.color.p_mint, R.color.p_sky, R.color.p_lilac, R.color.p_peach, R.color.p_butter, R.color.p_rose};
    public static final int[] INKS = {R.color.mint, R.color.blue, R.color.violet, R.color.coral, R.color.amber, R.color.pink};

    private static Badge add(List<Badge> out, String id, int icon, String name, String how, int color, int have, int need, boolean learn) {
        Badge b = new Badge();
        b.id = id;
        b.icon = icon;
        b.name = name;
        b.how = how;
        b.color = color;
        b.have = Math.max(0, have);
        b.need = need;
        b.learn = learn;
        out.add(b);
        return b;
    }

    public static List<Badge> all(Context c) {
        Db db = Db.get(c);
        LearnDb ldb = LearnDb.get(c);
        String site = db.lc ? "lc." : "cf.";
        List<Badge> out = new ArrayList<>();

        int solved = db.solvedCount();
        add(out, site + "solved1", R.drawable.ic_target, "First blood", "Solve your first problem", 0, solved, 1, false);
        add(out, site + "solved50", R.drawable.ic_grid, "Half century", "Solve 50 problems", 1, solved, 50, false);
        add(out, site + "solved100", R.drawable.ic_tab_contests, "Centurion", "Solve 100 problems", 2, solved, 100, false);
        add(out, site + "solved500", R.drawable.ic_terrain, "Summit", "Solve 500 problems", 5, solved, 500, false);

        int best = db.streaks()[1];
        add(out, site + "streak3", R.drawable.ic_fire, "Warming up", "Finish the daily picks 3 days in a row", 3, best, 3, false);
        add(out, site + "streak7", R.drawable.ic_bolt, "On fire", "Finish the daily picks 7 days in a row", 4, best, 7, false);
        add(out, site + "streak30", R.drawable.ic_fire, "Unstoppable", "Finish the daily picks 30 days in a row", 3, best, 30, false);

        if (db.lc) {
            add(out, site + "hard1", R.drawable.ic_trending, "Climber", "Solve a Hard problem", 5, db.kvInt("solved_3", 0), 1, false);
            add(out, site + "hard10", R.drawable.ic_flight, "Eagle", "Solve 10 Hard problems", 2, db.kvInt("solved_3", 0), 10, false);
        } else {
            List<int[]> byRating = db.solvedByRating();
            int top = byRating.isEmpty() ? 0 : byRating.get(byRating.size() - 1)[0];
            add(out, site + "r1600", R.drawable.ic_trending, "Climber", "Solve a problem rated 1600 or more", 5, top >= 1600 ? 1 : 0, 1, false);
            add(out, site + "r2000", R.drawable.ic_flight, "Eagle", "Solve a problem rated 2000 or more", 2, top >= 2000 ? 1 : 0, 1, false);
        }

        int contests = db.ratingHistory().size();
        add(out, site + "contest1", R.drawable.ic_flag, "Debut", "Take part in a rated contest", 1, contests, 1, false);
        add(out, site + "contest10", R.drawable.ic_medal, "Regular", "Take part in 10 rated contests", 4, contests, 10, false);

        int tags = 0;
        for (Map.Entry<String, Models.TagStat> e : db.tagStats().entrySet()) if (e.getValue().solved > 0) tags++;
        add(out, site + "tags10", R.drawable.ic_compass, "Explorer", "Solve problems in 10 different tags", 0, tags, 10, false);

        List<Models.Friend> friends = db.friends();
        add(out, site + "friend", R.drawable.ic_group, "Rivals", "Add a friend in Profile", 1, friends.size(), 1, false);
        int mine = db.weekSolved();
        boolean leader = !friends.isEmpty() && mine > 0;
        for (Models.Friend f : friends) if (f.week >= mine) leader = false;
        add(out, site + "leader", R.drawable.ic_crown, "Top of the board", "Solve the most among your friends this week", 4, leader ? 1 : 0, 1, false);

        add(out, "learn.lesson1", R.drawable.ic_book, "First lesson", "Finish a lesson in Learn", 1, ldb.lessonsDone(), 1, true);
        add(out, "learn.perfect", R.drawable.ic_sparkle, "Flawless", "Finish a lesson with no mistakes", 4, ldb.perfectLessons(), 1, true);
        add(out, "learn.unit", R.drawable.ic_school, "Graduate", "Finish every lesson in a unit", 2, unitsDone(c, ldb, 1), 1, true);
        add(out, "learn.master", R.drawable.ic_star, "Master", "Get 3 stars on every lesson in a unit", 4, unitsDone(c, ldb, 3), 1, true);
        add(out, "learn.xp100", R.drawable.ic_bulb, "Curious", "Earn 100 XP", 0, ldb.totalXp(), 100, true);
        add(out, "learn.xp500", R.drawable.ic_diamond, "Scholar", "Earn 500 XP", 5, ldb.totalXp(), 500, true);
        add(out, "learn.streak7", R.drawable.ic_calendar, "Habit", "Learn 7 days in a row", 3, ldb.bestStreak(), 7, true);
        // Once earned, always earned: the weekly crown can't be taken back.
        Set<String> seen = prefs(c).getStringSet("seen", new HashSet<>());
        for (Badge b : out) if (seen.contains(b.id)) b.have = Math.max(b.have, b.need);
        return out;
    }

    /** Units where every lesson has at least this many stars. */
    private static int unitsDone(Context c, LearnDb ldb, int minStars) {
        int n = 0;
        for (Lessons.Track t : Lessons.tracks(c)) {
            for (Lessons.Unit u : t.units) {
                boolean all = !u.lessons.isEmpty();
                for (Lessons.Lesson l : u.lessons) if (ldb.stars(l.id) < minStars) all = false;
                if (all) n++;
            }
        }
        return n;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("badges", 0);
    }

    /**
     * Badges earned since the last call, now marked as seen. The first call only takes note of what you
     * already have, so long-time users aren't flooded.
     */
    public static List<Badge> fresh(Context c) {
        SharedPreferences p = prefs(c);
        Set<String> seen = new HashSet<>(p.getStringSet("seen", new HashSet<>()));
        List<Badge> all = all(c);
        String site = Db.get(c).lc ? "lc" : "cf";
        boolean firstLook = !p.getBoolean("init." + site, false);
        boolean firstLearn = !p.getBoolean("init.learn", false);
        List<Badge> out = new ArrayList<>();
        for (Badge b : all) {
            if (!b.earned() || seen.contains(b.id)) continue;
            seen.add(b.id);
            if (!(b.learn ? firstLearn : firstLook)) out.add(b);
        }
        p.edit().putStringSet("seen", seen).putBoolean("init." + site, true).putBoolean("init.learn", true).apply();
        return out;
    }
}
