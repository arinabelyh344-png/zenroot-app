package com.example.zenroot;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class CalendarActivity extends AppCompatActivity {

    private LinearLayout calendarContainer;
    private TextView monthText;
    private Button backButton;
    private Button prevButton;
    private Button nextButton;
    private Calendar currentCalendar;
    private SharedPreferences statsPrefs;
    private SharedPreferences intentPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        calendarContainer = findViewById(R.id.calendarContainer);
        monthText = findViewById(R.id.monthText);
        backButton = findViewById(R.id.backButton);
        prevButton = findViewById(R.id.prevMonth);
        nextButton = findViewById(R.id.nextMonth);

        statsPrefs = getSharedPreferences("statistics", MODE_PRIVATE);
        intentPrefs = getSharedPreferences("daily_intent", MODE_PRIVATE);
        currentCalendar = Calendar.getInstance();

        setupCalendar();
        setupButtons();
    }

    private void setupCalendar() {
        if (calendarContainer == null) return;

        calendarContainer.removeAllViews();

        int year = currentCalendar.get(Calendar.YEAR);
        int month = currentCalendar.get(Calendar.MONTH);

        // Именительный падеж месяцев
        String[] monthNames = {"Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
                "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"};
        monthText.setText(monthNames[month] + " " + year);

        // Строка с заголовками дней недели
        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        headerRow.setOrientation(LinearLayout.HORIZONTAL);

        String[] dayTitles = {"Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"};
        for (String day : dayTitles) {
            TextView title = new TextView(this);
            title.setText(day);
            title.setTextSize(14);
            title.setTextColor(ContextCompat.getColor(this, R.color.dark_brown));
            title.setGravity(android.view.Gravity.CENTER);
            title.setPadding(8, 12, 8, 12);
            title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            headerRow.addView(title);
        }
        calendarContainer.addView(headerRow);

        Calendar firstDay = Calendar.getInstance();
        firstDay.set(year, month, 1);
        int firstDayOfWeek = firstDay.get(Calendar.DAY_OF_WEEK);
        int offset = (firstDayOfWeek == Calendar.SUNDAY) ? 6 : firstDayOfWeek - 2;

        int daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH);

        LinearLayout currentRow = null;
        int dayCounter = 0;

        // Пустые ячейки перед первым днём
        if (offset > 0) {
            currentRow = new LinearLayout(this);
            currentRow.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            currentRow.setOrientation(LinearLayout.HORIZONTAL);

            for (int i = 0; i < offset; i++) {
                TextView empty = new TextView(this);
                empty.setText("");
                empty.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                currentRow.addView(empty);
                dayCounter++;
            }
            calendarContainer.addView(currentRow);
        }

        // Дни месяца
        for (int day = 1; day <= daysInMonth; day++) {
            if (dayCounter == 0) {
                currentRow = new LinearLayout(this);
                currentRow.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                calendarContainer.addView(currentRow);
            }

            Calendar dateCal = Calendar.getInstance();
            dateCal.set(year, month, day);
            String dateStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(dateCal.getTime());

            int minutes = statsPrefs.getInt(dateStr, 0);
            String intent = intentPrefs.getString(dateStr, "");

            TextView dayView = new TextView(this);
            dayView.setText(String.valueOf(day));
            dayView.setTextSize(16);
            dayView.setGravity(android.view.Gravity.CENTER);
            dayView.setPadding(8, 16, 8, 16);
            dayView.setBackgroundColor(getColorForIntent(intent, minutes));
            dayView.setTextColor(Color.WHITE);
            dayView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            String tooltip = getTooltipForIntent(intent, minutes);
            dayView.setOnClickListener(v -> Toast.makeText(this, tooltip, Toast.LENGTH_SHORT).show());

            currentRow.addView(dayView);
            dayCounter++;

            if (dayCounter == 7) {
                dayCounter = 0;
            }
        }

        // Заполняем пустые ячейки в конце
        if (dayCounter > 0 && currentRow != null) {
            for (int i = dayCounter; i < 7; i++) {
                TextView emptyView = new TextView(this);
                emptyView.setText("");
                emptyView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                currentRow.addView(emptyView);
            }
        }
    }

    private int getColorForIntent(String intent, int minutes) {
        if (minutes == 0) return Color.parseColor("#E2D5C4");

        switch (intent) {
            case "Спокойствие": return Color.parseColor("#A3C9A8");
            case "Энергия": return Color.parseColor("#F4A261");
            case "Благодарность": return Color.parseColor("#81B29A");
            case "Прощение": return Color.parseColor("#E9C46A");
            case "Любовь к себе": return Color.parseColor("#E5989B");
            default: return Color.parseColor("#8B9A7A");
        }
    }

    private String getTooltipForIntent(String intent, int minutes) {
        if (minutes == 0) return "Нет медитации";
        return intent + " - " + minutes + " мин";
    }

    private void setupButtons() {
        if (backButton != null) {
            backButton.setOnClickListener(v -> finish());
        }

        if (prevButton != null) {
            prevButton.setOnClickListener(v -> {
                currentCalendar.add(Calendar.MONTH, -1);
                setupCalendar();
            });
        }

        if (nextButton != null) {
            nextButton.setOnClickListener(v -> {
                currentCalendar.add(Calendar.MONTH, 1);
                setupCalendar();
            });
        }
    }
}