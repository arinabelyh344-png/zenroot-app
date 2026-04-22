package com.example.zenroot;

import android.animation.ValueAnimator;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView timerText, quoteText, streakText;
    private ProgressBar circularProgress;
    private ImageView breathingCircle;
    private Button playButton, pauseButton, resetButton;
    private Spinner timeSpinner;
    private Spinner intentSpinner, soundSpinner;
    private SeekBar volumeSeekBar;
    private Button statisticsButton;
    private View mainLayout;

    private CountDownTimer countDownTimer;
    private long timeLeftInMillis = 0;
    private long selectedTimeInMillis = 0;
    private boolean isTimerRunning = false;
    private boolean isInfiniteMode = false;

    private ValueAnimator breathingAnimator;
    private boolean isBreathing = false;

    private GradientDrawable gradientDrawable;
    private ValueAnimator gradientAnimator;

    private MediaPlayer natureSoundPlayer;
    private MediaPlayer bellPlayer;
    private MediaPlayer voicePlayer;
    private static final String[] SOUND_FILES = {"forest", "rain", "fire", "ocean"};
    private int currentSoundIndex = -1;
    private boolean isSoundPlaying = false;

    private Handler voiceHandler;
    private Runnable startVoiceRunnable;
    private Runnable middleVoiceRunnable;
    private Runnable endVoiceRunnable;
    private boolean hasPlayedStartVoice = false;
    private int accumulatedMinutes = 0;

    private String selectedIntent = "Спокойствие";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupGradientAnimation();
        setupQuoteAndStreak();
        setupIntentSpinner();
        setupTimeButtons();
        setupSoundSpinner();
        setupVolumeControl();
        setupStatisticsButton();
        setupControlButtons();
        setupBreathingCircle();
        setupMenuButton();
        setupCalendarButton();
        createNotificationChannel();

        voiceHandler = new Handler();
        setupVoiceCommands();

        if (getIntent() != null && getIntent().hasExtra("quick_meditate")) {
            int minutes = getIntent().getIntExtra("quick_meditate", 5);
            selectedTimeInMillis = minutes * 60 * 1000L;
            timeLeftInMillis = selectedTimeInMillis;
            isInfiniteMode = false;
            updateTimerUI();
            startMeditation();
        }
    }

    private void initViews() {
        timerText = findViewById(R.id.timerText);
        quoteText = findViewById(R.id.quoteText);
        streakText = findViewById(R.id.streakText);
        circularProgress = findViewById(R.id.circularProgress);
        breathingCircle = findViewById(R.id.breathingCircle);
        playButton = findViewById(R.id.playButton);
        pauseButton = findViewById(R.id.pauseButton);
        resetButton = findViewById(R.id.resetButton);
        timeSpinner = findViewById(R.id.timeSpinner);
        intentSpinner = findViewById(R.id.intentSpinner);
        soundSpinner = findViewById(R.id.soundSpinner);
        volumeSeekBar = findViewById(R.id.volumeSeekBar);
        statisticsButton = findViewById(R.id.statisticsButton);
        mainLayout = findViewById(R.id.mainLayout);
    }

    private void setupGradientAnimation() {
        if (mainLayout != null) {
            GradientDrawable gradient = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[] {
                            ContextCompat.getColor(this, R.color.green_pale),
                            ContextCompat.getColor(this, R.color.brown_pale)
                    }
            );
            mainLayout.setBackground(gradient);
            gradientDrawable = gradient;

            gradientAnimator = ValueAnimator.ofFloat(0f, 1f);
            gradientAnimator.setDuration(8000);
            gradientAnimator.setRepeatCount(ValueAnimator.INFINITE);
            gradientAnimator.setRepeatMode(ValueAnimator.REVERSE);
            gradientAnimator.addUpdateListener(animation -> {
                float fraction = (float) animation.getAnimatedValue();
                int startColor = ContextCompat.getColor(this, R.color.green_pale);
                int endColor = ContextCompat.getColor(this, R.color.brown_pale);
                int mixedColor = blendColors(startColor, endColor, fraction);
                gradientDrawable.setColor(mixedColor);
            });
            gradientAnimator.start();
        }
    }

    private int blendColors(int color1, int color2, float ratio) {
        int r = (int)(((color1 >> 16) & 0xFF) * (1 - ratio) + ((color2 >> 16) & 0xFF) * ratio);
        int g = (int)(((color1 >> 8) & 0xFF) * (1 - ratio) + ((color2 >> 8) & 0xFF) * ratio);
        int b = (int)((color1 & 0xFF) * (1 - ratio) + (color2 & 0xFF) * ratio);
        return Color.rgb(r, g, b);
    }

    private void setupQuoteAndStreak() {
        quoteText.setText(QuoteManager.getTodaysQuote(this));
        int streak = StreakManager.getCurrentStreak(this);
        streakText.setText(getString(R.string.streak_days_format, streak));
    }

    private void setupIntentSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.intents, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        intentSpinner.setAdapter(adapter);
        intentSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedIntent = parent.getItemAtPosition(position).toString();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupTimeButtons() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.time_options, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        timeSpinner.setAdapter(adapter);

        timeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                resetTimer();
                switch (position) {
                    case 0:
                        selectedTimeInMillis = 5 * 60 * 1000;
                        break;
                    case 1:
                        selectedTimeInMillis = 10 * 60 * 1000;
                        break;
                    case 2:
                        selectedTimeInMillis = 15 * 60 * 1000;
                        break;
                    case 3:
                        selectedTimeInMillis = 20 * 60 * 1000;
                        break;
                    case 4:
                        isInfiniteMode = true;
                        selectedTimeInMillis = 0;
                        timerText.setText(R.string.infinity_symbol);
                        circularProgress.setProgress(0);
                        return;
                }
                isInfiniteMode = false;
                timeLeftInMillis = selectedTimeInMillis;
                updateTimerUI();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupSoundSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.sounds, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        soundSpinner.setAdapter(adapter);

        soundSpinner.setSelection(4);

        soundSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                stopNatureSound();
                if (position == 4) {
                    currentSoundIndex = -1;
                    return;
                }
                currentSoundIndex = position;
                int soundResId = getSoundResourceId(SOUND_FILES[currentSoundIndex]);
                if (soundResId != 0) {
                    try {
                        if (natureSoundPlayer != null) {
                            natureSoundPlayer.release();
                        }
                        natureSoundPlayer = MediaPlayer.create(MainActivity.this, soundResId);
                        if (natureSoundPlayer != null) {
                            natureSoundPlayer.setLooping(true);
                            int volume = volumeSeekBar.getProgress();
                            float vol = volume / 100f;
                            natureSoundPlayer.setVolume(vol, vol);
                            if (isTimerRunning || isInfiniteMode) {
                                natureSoundPlayer.start();
                                isSoundPlaying = true;
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Звук не найден", Toast.LENGTH_SHORT).show();
                    }
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private int getSoundResourceId(String soundName) {
        switch (soundName) {
            case "forest": return getResources().getIdentifier("forest", "raw", getPackageName());
            case "rain": return getResources().getIdentifier("rain", "raw", getPackageName());
            case "fire": return getResources().getIdentifier("fire", "raw", getPackageName());
            case "ocean": return getResources().getIdentifier("ocean", "raw", getPackageName());
            default: return 0;
        }
    }

    private void setupVolumeControl() {
        volumeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (natureSoundPlayer != null) {
                    float vol = progress / 100f;
                    natureSoundPlayer.setVolume(vol, vol);
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void setupControlButtons() {
        playButton.setOnClickListener(v -> startMeditation());
        pauseButton.setOnClickListener(v -> pauseMeditation());
        resetButton.setOnClickListener(v -> resetTimer());
    }

    private void startMeditation() {
        if (selectedTimeInMillis == 0 && !isInfiniteMode) {
            Toast.makeText(this, R.string.select_time_message, Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isTimerRunning) {
            if (!isInfiniteMode && timeLeftInMillis <= 0) {
                resetTimer();
            }

            if (!isInfiniteMode) {
                accumulatedMinutes = (int)((selectedTimeInMillis - timeLeftInMillis) / 60000);

                countDownTimer = new CountDownTimer(timeLeftInMillis, 1000) {
                    @Override
                    public void onTick(long millisUntilFinished) {
                        timeLeftInMillis = millisUntilFinished;
                        updateTimerUI();

                        int currentMinutes = (int)((selectedTimeInMillis - timeLeftInMillis) / 60000);
                        if (currentMinutes > accumulatedMinutes) {
                            accumulatedMinutes = currentMinutes;
                            saveStatistics(1);
                        }

                        if (selectedTimeInMillis > 0) {
                            int progress = (int)((selectedTimeInMillis - timeLeftInMillis) * 100 / selectedTimeInMillis);
                            circularProgress.setProgress(progress);
                        }
                    }
                    @Override
                    public void onFinish() {
                        isTimerRunning = false;
                        timerText.setText(R.string.zero_time);
                        circularProgress.setProgress(100);
                        onMeditationComplete();
                    }
                }.start();
            }

            isTimerRunning = true;
            startBreathing();
            playBell();

            if (!hasPlayedStartVoice) {
                startVoiceCommands();
                hasPlayedStartVoice = true;
            }

            if (currentSoundIndex != -1 && natureSoundPlayer != null) {
                try {
                    natureSoundPlayer.start();
                    isSoundPlaying = true;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            Intent serviceIntent = new Intent(this, MeditationService.class);
            serviceIntent.putExtra("time_left", timeLeftInMillis);
            serviceIntent.putExtra("infinite_mode", isInfiniteMode);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
        }
    }

    private void pauseMeditation() {
        if (isTimerRunning) {
            if (countDownTimer != null) countDownTimer.cancel();
            isTimerRunning = false;
            pauseBreathing();
            if (natureSoundPlayer != null && isSoundPlaying && natureSoundPlayer.isPlaying()) {
                natureSoundPlayer.pause();
            }
            stopVoiceCommands();
        }
    }

    private void resetTimer() {
        if (countDownTimer != null) countDownTimer.cancel();
        isTimerRunning = false;
        isInfiniteMode = false;
        hasPlayedStartVoice = false;
        accumulatedMinutes = 0;
        if (selectedTimeInMillis > 0) {
            timeLeftInMillis = selectedTimeInMillis;
        } else {
            timeLeftInMillis = 5 * 60 * 1000;
            selectedTimeInMillis = timeLeftInMillis;
        }
        updateTimerUI();
        circularProgress.setProgress(0);
        stopBreathing();
        stopNatureSound();
        stopVoiceCommands();
        stopService(new Intent(this, MeditationService.class));
    }

    private void updateTimerUI() {
        if (!isInfiniteMode) {
            int minutes = (int) (timeLeftInMillis / 1000) / 60;
            int seconds = (int) (timeLeftInMillis / 1000) % 60;
            timerText.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));
        } else {
            timerText.setText(R.string.infinity_symbol);
        }
    }

    private void onMeditationComplete() {
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(500);
            }
        }

        playBell();

        int newStreak = StreakManager.updateStreak(this);
        streakText.setText(getString(R.string.streak_days_format, newStreak));

        if (selectedTimeInMillis > 0) {
            saveIntentForDay(selectedIntent);
        }

        Toast.makeText(this, selectedIntent + " - " + getString(R.string.meditation_complete), Toast.LENGTH_LONG).show();

        sendNotification();

        stopBreathing();
        stopNatureSound();
        stopVoiceCommands();
        stopService(new Intent(this, MeditationService.class));
        hasPlayedStartVoice = false;
    }

    private void saveStatistics(int minutes) {
        SharedPreferences prefs = getSharedPreferences("statistics", MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        int totalToday = prefs.getInt(today, 0);
        prefs.edit().putInt(today, totalToday + minutes).apply();
    }

    private void saveIntentForDay(String intent) {
        SharedPreferences prefs = getSharedPreferences("daily_intent", MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        prefs.edit().putString(today, intent).apply();
    }

    private void sendNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager == null) return;

        Intent intent = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, flags);

        String notificationText = getString(R.string.meditation_complete);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "meditation_channel")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(notificationText)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        manager.notify(1, builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "meditation_channel",
                    getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private void playBell() {
        if (bellPlayer != null) {
            bellPlayer.release();
            bellPlayer = null;
        }
        try {
            int bellResId = getResources().getIdentifier("bell_start", "raw", getPackageName());
            if (bellResId != 0) {
                bellPlayer = MediaPlayer.create(this, bellResId);
                if (bellPlayer != null) {
                    bellPlayer.start();
                }
            }
        } catch (Exception e) {
            // Файл не найден
        }
    }

    private void setupBreathingCircle() {
        breathingCircle.setOnClickListener(v -> {
            if (isBreathing) {
                pauseBreathing();
            } else {
                startBreathing();
            }
        });
    }

    private void startBreathing() {
        if (breathingAnimator != null && breathingAnimator.isRunning()) {
            breathingAnimator.resume();
            return;
        }

        breathingAnimator = ValueAnimator.ofFloat(0.85f, 1.15f);
        breathingAnimator.setDuration(4000);
        breathingAnimator.setRepeatCount(ValueAnimator.INFINITE);
        breathingAnimator.setRepeatMode(ValueAnimator.REVERSE);
        breathingAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        breathingAnimator.addUpdateListener(animation -> {
            float scale = (float) animation.getAnimatedValue();
            breathingCircle.setScaleX(scale);
            breathingCircle.setScaleY(scale);
        });
        breathingAnimator.start();
        isBreathing = true;
    }

    private void pauseBreathing() {
        if (breathingAnimator != null && breathingAnimator.isRunning()) {
            breathingAnimator.pause();
            isBreathing = false;
        }
    }

    private void stopBreathing() {
        if (breathingAnimator != null) {
            breathingAnimator.cancel();
            breathingCircle.setScaleX(1f);
            breathingCircle.setScaleY(1f);
            isBreathing = false;
        }
    }

    private void setupVoiceCommands() {
        startVoiceRunnable = () -> playVoice("voice_start");
        middleVoiceRunnable = () -> playVoice("voice_middle");
        endVoiceRunnable = () -> playVoice("voice_end");
    }

    private void startVoiceCommands() {
        voiceHandler.postDelayed(startVoiceRunnable, 2000);
        if (!isInfiniteMode && selectedTimeInMillis > 60000) {
            voiceHandler.postDelayed(middleVoiceRunnable, selectedTimeInMillis / 2);
        }
        if (!isInfiniteMode && selectedTimeInMillis > 5000) {
            voiceHandler.postDelayed(endVoiceRunnable, selectedTimeInMillis - 5000);
        }
    }

    private void stopVoiceCommands() {
        voiceHandler.removeCallbacks(startVoiceRunnable);
        voiceHandler.removeCallbacks(middleVoiceRunnable);
        voiceHandler.removeCallbacks(endVoiceRunnable);
        if (voicePlayer != null) {
            if (voicePlayer.isPlaying()) {
                voicePlayer.stop();
            }
            voicePlayer.release();
            voicePlayer = null;
        }
    }

    private void playVoice(String voiceName) {
        if (voicePlayer != null) {
            voicePlayer.release();
            voicePlayer = null;
        }
        try {
            int voiceResId = getResources().getIdentifier(voiceName, "raw", getPackageName());
            if (voiceResId != 0) {
                voicePlayer = MediaPlayer.create(this, voiceResId);
                if (voicePlayer != null) {
                    voicePlayer.start();
                }
            }
        } catch (Exception e) {
            // Файл не найден
        }
    }

    private void stopNatureSound() {
        if (natureSoundPlayer != null) {
            if (natureSoundPlayer.isPlaying()) {
                natureSoundPlayer.stop();
            }
            natureSoundPlayer.release();
            natureSoundPlayer = null;
            isSoundPlaying = false;
        }
    }

    private void setupStatisticsButton() {
        statisticsButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, StatisticsActivity.class);
            startActivity(intent);
        });
    }

    private void setupMenuButton() {
        ImageButton menuButton = findViewById(R.id.menuButton);
        if (menuButton != null) {
            menuButton.setOnClickListener(v -> showIntentInfoDialog());
        }
    }

    private void showIntentInfoDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_intent_info, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        Button closeButton = dialogView.findViewById(R.id.closeButton);
        if (closeButton != null) {
            closeButton.setOnClickListener(v -> dialog.dismiss());
        }

        dialog.show();
    }

    private void setupCalendarButton() {
        Button calendarButton = findViewById(R.id.calendarButton);
        calendarButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CalendarActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        if (gradientAnimator != null) {
            gradientAnimator.cancel();
        }
        if (breathingAnimator != null) {
            breathingAnimator.cancel();
        }
        if (natureSoundPlayer != null) {
            natureSoundPlayer.release();
        }
        if (bellPlayer != null) {
            bellPlayer.release();
        }
        if (voicePlayer != null) {
            voicePlayer.release();
        }
        stopVoiceCommands();
        stopService(new Intent(this, MeditationService.class));
    }
}