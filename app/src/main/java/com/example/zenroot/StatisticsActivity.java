package com.example.zenroot;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class StatisticsActivity extends AppCompatActivity {

    private LinearLayout chartContainer;
    private TextView avgTimeText;
    private Button backButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        chartContainer = findViewById(R.id.chartContainer);
        avgTimeText = findViewById(R.id.avgTimeText);
        backButton = findViewById(R.id.backButton);

        loadAndDisplayStatistics();
        setupBackButton();
    }

    private void loadAndDisplayStatistics() {
        SharedPreferences prefs = getSharedPreferences("statistics", MODE_PRIVATE);

        int[] minutesPerDay = new int[7];
        String[] dayLabels = new String[7];

        Calendar calendar = Calendar.getInstance();
        int totalMinutes = 0;
        int daysWithMeditation = 0;

        SimpleDateFormat dayFormat = new SimpleDateFormat("E", new Locale("ru"));

        for (int i = 6; i >= 0; i--) {
            calendar.setTime(new Date());
            calendar.add(Calendar.DAY_OF_YEAR, -i);
            String dateStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.getTime());

            int minutes = prefs.getInt(dateStr, 0);
            minutesPerDay[6 - i] = minutes;
            totalMinutes += minutes;
            if (minutes > 0) daysWithMeditation++;

            dayLabels[6 - i] = dayFormat.format(calendar.getTime());
        }

        int avgMinutes = daysWithMeditation > 0 ? totalMinutes / daysWithMeditation : 0;
        avgTimeText.setText("Среднее за 7 дней: " + avgMinutes + " мин\nМедитировал " + daysWithMeditation + " дней из 7\nВсего минут: " + totalMinutes);

        drawChart(minutesPerDay, dayLabels);
    }

    private void drawChart(int[] minutesPerDay, String[] dayLabels) {
        if (chartContainer == null) return;

        chartContainer.removeAllViews();

        int maxMinutes = 0;
        for (int minutes : minutesPerDay) {
            if (minutes > maxMinutes) maxMinutes = minutes;
        }
        if (maxMinutes == 0) maxMinutes = 1;

        int containerHeight = 200;

        for (int i = 0; i < 7; i++) {
            LinearLayout barLayout = new LinearLayout(this);
            barLayout.setOrientation(LinearLayout.VERTICAL);
            barLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
            ));
            barLayout.setPadding(4, 0, 4, 0);

            View bar = new View(this);
            int barHeight = (int) ((minutesPerDay[i] / (float) maxMinutes) * containerHeight);
            if (barHeight < 4 && minutesPerDay[i] > 0) barHeight = 4;

            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    barHeight
            );
            barParams.bottomMargin = 4;
            bar.setLayoutParams(barParams);

            if (minutesPerDay[i] > 0) {
                bar.setBackgroundColor(ContextCompat.getColor(this, R.color.green_light));
            } else {
                bar.setBackgroundColor(Color.parseColor("#E2D5C4"));
            }

            TextView dayLabel = new TextView(this);
            dayLabel.setText(dayLabels[i]);
            dayLabel.setTextSize(10);
            dayLabel.setTextColor(ContextCompat.getColor(this, R.color.dark_brown));
            dayLabel.setGravity(android.view.Gravity.CENTER_HORIZONTAL);

            TextView minuteValue = new TextView(this);
            minuteValue.setText(minutesPerDay[i] + "м");
            minuteValue.setTextSize(9);
            minuteValue.setTextColor(ContextCompat.getColor(this, R.color.dark_green));
            minuteValue.setGravity(android.view.Gravity.CENTER_HORIZONTAL);

            barLayout.addView(minuteValue);
            barLayout.addView(bar);
            barLayout.addView(dayLabel);

            chartContainer.addView(barLayout);
        }
    }

    private void setupBackButton() {
        if (backButton != null) {
            backButton.setOnClickListener(v -> finish());
        }
    }
}