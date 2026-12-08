package com.dagcimax.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Günlük hatırlatma bildirimini gösterir. */
public class NotifyReceiver extends BroadcastReceiver {

    static final String CHANNEL = "dagcimax_daily";

    static void ensureChannel(Context c) {
        try {
            if (android.os.Build.VERSION.SDK_INT < 26) return;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            Class<?> chCls = Class.forName("android.app.NotificationChannel");
            Object ch = chCls.getConstructor(String.class, CharSequence.class, int.class)
                    .newInstance(CHANNEL, "Günlük hatırlatma", 3);
            NotificationManager.class.getMethod("createNotificationChannel", chCls).invoke(nm, ch);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onReceive(Context c, Intent it) {
        try {
            String title = it.getStringExtra("t");
            String body = it.getStringExtra("b");
            if (title == null) title = "Dağcı Max";
            if (body == null) body = "Günlük hediyen hazır.";
            ensureChannel(c);

            Intent open = new Intent(c, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) flags |= 0x04000000; // FLAG_IMMUTABLE
            PendingIntent pi = PendingIntent.getActivity(c, 0, open, flags);

            Notification.Builder b;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                b = (Notification.Builder) Notification.Builder.class
                        .getConstructor(Context.class, String.class).newInstance(c, CHANNEL);
            } else {
                b = new Notification.Builder(c);
            }
            b.setContentTitle(title)
                    .setContentText(body)
                    .setSmallIcon(c.getApplicationInfo().icon)
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.notify(41, b.build());
        } catch (Throwable ignored) {
        }
    }
}
