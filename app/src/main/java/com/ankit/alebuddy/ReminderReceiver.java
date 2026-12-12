package com.ankit.alebuddy;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

public class ReminderReceiver extends BroadcastReceiver {
    static final String CHANNEL = "alebuddy_nudges";

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Alebuddy nudges",
                    NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Water nudges, check-ins and breathing checks");
            ch.enableVibration(true);
            c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }

    private static PendingIntent pi(Context c, int id, Intent i) {
        return PendingIntent.getBroadcast(c, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c, int id, int minutes, String title, String text, boolean repeat) {
        Intent i = new Intent(c, ReminderReceiver.class);
        i.putExtra("id", id);
        i.putExtra("minutes", minutes);
        i.putExtra("title", title);
        i.putExtra("text", text);
        i.putExtra("repeat", repeat);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long at = SystemClock.elapsedRealtime() + minutes * 60_000L;
        am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi(c, id, i));
    }

    static void cancel(Context c, int id) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pi(c, id, new Intent(c, ReminderReceiver.class)));
        c.getSystemService(NotificationManager.class).cancel(id);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        ensureChannel(c);
        int id = intent.getIntExtra("id", 1);
        String title = intent.getStringExtra("title");
        String text = intent.getStringExtra("text");

        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent tap = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CHANNEL)
                : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(tap);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        try {
            c.getSystemService(NotificationManager.class).notify(id, b.build());
        } catch (SecurityException ignored) { }

        if (intent.getBooleanExtra("repeat", false)) {
            schedule(c, id, intent.getIntExtra("minutes", 15), title, text, true);
        }
    }
}
