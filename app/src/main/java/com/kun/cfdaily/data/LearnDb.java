package com.kun.cfdaily.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.time.LocalDate;

/** Lesson results and daily XP. One database for both sites: what you learn doesn't depend on where you practise. */
public class LearnDb extends SQLiteOpenHelper {

    public static final int LESSON_XP = 10;
    public static final int PERFECT_BONUS = 5;
    public static final int DAILY_GOAL = 20;

    private static LearnDb instance;

    public static synchronized LearnDb get(Context c) {
        if (instance == null) instance = new LearnDb(c.getApplicationContext());
        return instance;
    }

    private LearnDb(Context c) {
        super(c, "learn.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE lessons(id TEXT PRIMARY KEY, stars INTEGER, xp INTEGER, completions INTEGER, first_at INTEGER)");
        db.execSQL("CREATE TABLE days(day TEXT PRIMARY KEY, xp INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    public static int stars(int mistakes) {
        return mistakes == 0 ? 3 : mistakes <= 2 ? 2 : 1;
    }

    public static int xp(int mistakes) {
        return LESSON_XP + (mistakes == 0 ? PERFECT_BONUS : 0);
    }

    /** Records a finished lesson and returns the XP it earned. Replays earn XP too; the best stars are kept. */
    public synchronized int complete(String lessonId, int mistakes) {
        int stars = stars(mistakes), xp = xp(mistakes);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // No UPSERT: Android 8 to 10 ship SQLite older than 3.24.
            db.execSQL("INSERT OR IGNORE INTO lessons VALUES(?,?,?,0,?)", new Object[]{lessonId, stars, xp, System.currentTimeMillis()});
            db.execSQL("UPDATE lessons SET stars=MAX(stars,?), xp=MAX(xp,?), completions=completions+1 WHERE id=?",
                    new Object[]{stars, xp, lessonId});
            String today = LocalDate.now().toString();
            db.execSQL("INSERT OR IGNORE INTO days VALUES(?,0)", new Object[]{today});
            db.execSQL("UPDATE days SET xp=xp+? WHERE day=?", new Object[]{xp, today});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return xp;
    }

    /** Best stars for a lesson, 0 when not done yet. */
    public int stars(String lessonId) {
        return intQuery("SELECT stars FROM lessons WHERE id=?", lessonId);
    }

    public int todayXp() {
        return intQuery("SELECT xp FROM days WHERE day=?", LocalDate.now().toString());
    }

    public int totalXp() {
        return intQuery("SELECT SUM(xp) FROM days");
    }

    public int lessonsDone() {
        return intQuery("SELECT COUNT(*) FROM lessons");
    }

    public int starsTotal() {
        return intQuery("SELECT SUM(stars) FROM lessons");
    }

    /** Days in a row with a lesson, counting today or, if nothing yet today, up to yesterday. */
    public int streak() {
        LocalDate day = LocalDate.now();
        if (todayXp() == 0) day = day.minusDays(1);
        int n = 0;
        while (intQuery("SELECT xp FROM days WHERE day=?", day.toString()) > 0) {
            n++;
            day = day.minusDays(1);
        }
        return n;
    }

    public int perfectLessons() {
        return intQuery("SELECT COUNT(*) FROM lessons WHERE stars=3");
    }

    /** Longest run of days in a row with a lesson. */
    public int bestStreak() {
        Cursor c = getReadableDatabase().rawQuery("SELECT day FROM days WHERE xp>0 ORDER BY day", null);
        int best = 0, run = 0;
        LocalDate prev = null;
        try {
            while (c.moveToNext()) {
                LocalDate d = LocalDate.parse(c.getString(0));
                run = prev != null && prev.plusDays(1).equals(d) ? run + 1 : 1;
                best = Math.max(best, run);
                prev = d;
            }
        } finally {
            c.close();
        }
        return best;
    }

    private int intQuery(String sql, String... args) {
        Cursor c = getReadableDatabase().rawQuery(sql, args);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

}
