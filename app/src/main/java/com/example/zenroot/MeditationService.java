package com.example.zenroot;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.IBinder;
import android.os.VibrationEffect;
import android.os.Vibrator;

import androidx.core.app.NotificationCompat;

public class MeditationService extends Service {

    private CountDownTimer timer;
    private long timeLeft;
    private boolean isInfiniteMode;

    private static final String CHANNEL_ID = "meditation_service_channel";
    private static final int NOTIFICATION_ID = 2;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            timeLeft = intent.getLongExtra("time_left", 0);
            isInfiniteMode = intent.getBooleanExtra("infinite_mode", false);

            if (!isInfiniteMode && timeLeft > 0) {
                startTimer();
            }

            startForeground(NOTIFICATION_ID, createNotification());
        }
        return START_STICKY;
    }

    private void startTimer() {
        timer = new CountDownTimer(timeLeft, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeft = millisUntilFinished;
                updateNotification();
            }

            @Override
            public void onFinish() {
                onMeditationComplete();
                stopSelf();
            }
        }.start();
    }

    private void onMeditationComplete() {
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(500);
            }
        }

        StreakManager.updateStreak(this);

        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "meditation_channel")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("ZenRoot")
                .setContentText("Медитация завершена!")
                .setPriority(NotificationCompat.PRIORITY_HIGH);
        manager.notify(3, builder.build());
    }

    private Notification createNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, flags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("ZenRoot")
                .setContentText(isInfiniteMode ? "Медитация в процессе..." : "Осталось: " + formatTime(timeLeft))
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(pendingIntent);

        return builder.build();
    }

    private void updateNotification() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("ZenRoot")
                .setContentText("Осталось: " + formatTime(timeLeft))
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build();
        manager.notify(NOTIFICATION_ID, notification);
    }

    private String formatTime(long millis) {
        int minutes = (int) (millis / 1000) / 60;
        int seconds = (int) (millis / 1000) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "ZenRoot Сервис",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onDestroy() {
        if (timer != null) timer.cancel();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}