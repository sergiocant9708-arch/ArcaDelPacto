package com.serclaude.arcadelpacto;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Notificación diaria con la lectura del día. */
public class Recordatorio extends BroadcastReceiver {
    static final String AVISAR = "com.serclaude.arcadelpacto.AVISAR";

    static void programar(Context c) {
        SharedPreferences p = c.getSharedPreferences("arca", Context.MODE_PRIVATE);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 1,
                new Intent(c, Recordatorio.class).setAction(AVISAR),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        if (!p.getBoolean("aviso", false)) return;
        ZonedDateTime ahora = ZonedDateTime.now(ZoneId.systemDefault());
        ZonedDateTime cuando = ahora.withHour(p.getInt("hora", 7)).withMinute(p.getInt("minuto", 0))
                .withSecond(0).withNano(0);
        if (!cuando.isAfter(ahora)) cuando = cuando.plusDays(1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando.toInstant().toEpochMilli(), pi);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        if (AVISAR.equals(intent.getAction())) avisar(c);
        programar(c);
    }

    private void avisar(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("diaria", "Lectura diaria",
                NotificationManager.IMPORTANCE_DEFAULT));
        String[] ref = Biblia.lecturaDelDia().split(" ");
        Intent abrir = new Intent(c, MainActivity.class).putExtra("hoy", true)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 2, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1, new Notification.Builder(c, "diaria")
                .setSmallIcon(R.drawable.aviso)
                .setContentTitle("Tu lectura de hoy")
                .setContentText(new Biblia(c).libro(ref[0]).nombre + " " + ref[1])
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build());
    }
}
