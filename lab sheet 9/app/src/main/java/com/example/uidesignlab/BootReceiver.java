
package com.example.uidesignlab;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "AlarmLab";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null
                || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }

        SharedPreferences preferences = context.getSharedPreferences(
                AlarmActivity.ALARM_PREFS,
                Context.MODE_PRIVATE
        );

        long triggerTime = preferences.getLong(
                AlarmActivity.KEY_ALARM_TIME,
                0L
        );

        // Check whether the saved alarm time is still in the future.
        if (triggerTime <= System.currentTimeMillis()) {

            preferences.edit()
                    .remove(AlarmActivity.KEY_ALARM_TIME)
                    .apply();

            Log.d(TAG, "No future alarm to restore after reboot");
            return;
        }

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager is unavailable");
            return;
        }

        Intent alarmIntent = new Intent(context, AlarmReceiver.class);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        try {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                if (alarmManager.canScheduleExactAlarms()) {

                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerTime,
                            pendingIntent
                    );

                    Log.d(TAG, "Exact alarm restored after reboot");

                } else {

                    alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerTime,
                            pendingIntent
                    );

                    Log.w(TAG, "Inexact alarm restored after reboot");
                }

            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                );

                Log.d(TAG, "Exact alarm restored after reboot");

            } else {

                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        triggerTime,
                        pendingIntent
                );

                Log.d(TAG, "Alarm restored after reboot");
            }

        } catch (SecurityException e) {

            Log.e(TAG, "Permission error while restoring alarm", e);
        }
    }
}
