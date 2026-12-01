
package com.example.uidesignlab;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class AlarmActivity extends AppCompatActivity {

    private static final String TAG = "AlarmLab";
    public static final String CHANNEL_ID = "notify_001";

    // Task 05: Save alarm time
    public static final String ALARM_PREFS = "alarm_preferences";
    public static final String KEY_ALARM_TIME = "scheduled_alarm_time";

    private EditText editSeconds;
    private TextView txtAlarmStatus;
    private AlarmManager alarmManager;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) {
                            scheduleAlarm();
                        } else {
                            txtAlarmStatus.setText(
                                    "Notification permission was denied. Allow it in Settings."
                            );
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm);

        editSeconds = findViewById(R.id.editSeconds);
        txtAlarmStatus = findViewById(R.id.txtAlarmStatus);

        Button btnScheduleAlarm = findViewById(R.id.btnScheduleAlarm);
        Button btnCancelAlarm = findViewById(R.id.btnCancelAlarm);

        alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);

        createNotificationChannel();

        // Task 05: Show saved alarm status
        long savedAlarmTime = getSharedPreferences(
                ALARM_PREFS, MODE_PRIVATE
        ).getLong(KEY_ALARM_TIME, 0L);

        if (savedAlarmTime > System.currentTimeMillis()) {
            txtAlarmStatus.setText(
                    "Alarm scheduled. It will be restored after a restart."
            );
        } else if (savedAlarmTime != 0L) {
            getSharedPreferences(ALARM_PREFS, MODE_PRIVATE)
                    .edit()
                    .remove(KEY_ALARM_TIME)
                    .apply();
        }

        btnScheduleAlarm.setOnClickListener(v -> {

            if (Build.VERSION.SDK_INT >= 33
                    && ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                );
                return;
            }

            scheduleAlarm();
        });

        btnCancelAlarm.setOnClickListener(v -> cancelAlarm());
    }

    private void createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
            );

            channel.setDescription(
                    getString(R.string.channel_description)
            );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private PendingIntent buildPendingIntent() {

        Intent intent = new Intent(this, AlarmReceiver.class);

        return PendingIntent.getBroadcast(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private void scheduleAlarm() {

        int seconds;

        try {
            seconds = Integer.parseInt(
                    editSeconds.getText().toString().trim()
            );

            if (seconds <= 0) {
                Toast.makeText(
                        this,
                        "Enter a number greater than zero.",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "Please enter valid seconds.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        long triggerTime =
                System.currentTimeMillis() + seconds * 1000L;

        PendingIntent pendingIntent = buildPendingIntent();

        boolean usingInexactAlarm = false;

        // Android 12 and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            if (alarmManager.canScheduleExactAlarms()) {

                // Exact alarm when permission is available
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                );

                Log.d(TAG, "Exact alarm scheduled");

            } else {

                // Task 03: Inexact alarm fallback
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                );

                usingInexactAlarm = true;

                Log.d(TAG, "Inexact alarm scheduled as fallback");
            }

        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

            // Android 6 to Android 11
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );

            Log.d(TAG, "Exact alarm scheduled");

        } else {

            // Older Android versions
            alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );

            Log.d(TAG, "Exact alarm scheduled");
        }

        // Task 05: Save alarm time
        getSharedPreferences(ALARM_PREFS, MODE_PRIVATE)
                .edit()
                .putLong(KEY_ALARM_TIME, triggerTime)
                .apply();

        String message;

        if (usingInexactAlarm) {

            message = "Alarm scheduled using an inexact alarm. "
                    + "It may be a little late.";

        } else {

            message = "Alarm Scheduled for " + seconds + " seconds!";
        }

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();

        txtAlarmStatus.setText(message);

        Log.d(TAG, message);
    }

    private void cancelAlarm() {

        alarmManager.cancel(buildPendingIntent());

        // Task 05: Remove saved alarm time
        getSharedPreferences(ALARM_PREFS, MODE_PRIVATE)
                .edit()
                .remove(KEY_ALARM_TIME)
                .apply();

        txtAlarmStatus.setText("Alarm cancelled");

        Toast.makeText(
                this,
                "Alarm cancelled",
                Toast.LENGTH_SHORT
        ).show();

        Log.d(TAG, "Alarm cancelled");
    }
}
