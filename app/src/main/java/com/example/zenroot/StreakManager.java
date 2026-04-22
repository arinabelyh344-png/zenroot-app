package com.example.zenroot;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StreakManager {
    private static final String PREFS = "meditation_prefs";
    private static final String LAST_DATE = "last_meditation_date";
    private static final String STREAK = "streak";

    public static int updateStreak(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String lastDate = prefs.getString(LAST_DATE, "");

        int currentStreak = prefs.getInt(STREAK, 0);

        if (lastDate.equals(today)) {
            return currentStreak;
        }

        String yesterday = getYesterdayDate();
        if (lastDate.equals(yesterday)) {
            currentStreak++;
        } else {
            currentStreak = 1;
        }

        prefs.edit()
                .putString(LAST_DATE, today)
                .putInt(STREAK, currentStreak)
                .apply();

        return currentStreak;
    }

    private static String getYesterdayDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Date date = new Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000);
        return sdf.format(date);
    }

    public static int getCurrentStreak(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(STREAK, 0);
    }
}