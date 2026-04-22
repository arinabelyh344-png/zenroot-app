package com.example.zenroot;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class QuoteManager {
    private static final String[] QUOTES = {
            "Тишина — это не отсутствие звука, а присутствие себя.",
            "Дыши. Ты уже дома.",
            "Медитация — это не остановка мыслей, а умение с ними не отождествляться.",
            "Счастье не нужно искать, оно в каждом вдохе.",
            "Будь здесь и сейчас. Остальное — иллюзия.",
            "Как трава пробивается сквозь асфальт, так и покой пробьётся сквозь суету.",
            "Внутри тебя есть тишина, к которой можно вернуться в любой момент.",
            "Корни спокойствия всегда внутри тебя."
    };

    public static String getTodaysQuote(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("quote_prefs", Context.MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String cachedQuote = prefs.getString(today, null);

        if (cachedQuote != null) return cachedQuote;

        Random random = new Random();
        String newQuote = QUOTES[random.nextInt(QUOTES.length)];
        prefs.edit().putString(today, newQuote).apply();
        return newQuote;
    }
}