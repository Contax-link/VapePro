package it.fabiomatacena.vapepro;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.ZoneId;

/**
 * Notifiche di maturazione: promemoria locale alla data pronta (ore 9 circa).
 * Alarm inesatto (setAndAllowWhileIdle): nessun permesso speciale per
 * allarmi esatti, l'orario può slittare di qualche minuto.
 */
public class SteepReceiver extends BroadcastReceiver {
    static final String CHANNEL = "maturazione";
    static final String ACTION_READY = "it.fabiomatacena.vapepro.STEEP_READY";

    @Override public void onReceive(Context ctx, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            scheduleAll(ctx);
            return;
        }
        String name = intent == null ? "Liquido" : intent.getStringExtra("name");
        int id = intent == null ? 1 : intent.getIntExtra("id", 1);
        showNotification(ctx, id, name == null ? "Liquido" : name);
    }

    static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null || nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL,
                "Liquidi pronti", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Avvisa quando un liquido in maturazione è pronto.");
        nm.createNotificationChannel(ch);
    }

    static boolean notificationsAllowed(Context ctx) {
        if (Build.VERSION.SDK_INT >= 33) {
            return ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
        }
        NotificationManager nm = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm == null || nm.areNotificationsEnabled();
    }

    private static PendingIntent pending(Context ctx, int id, String name) {
        Intent i = new Intent(ctx, SteepReceiver.class);
        i.setAction(ACTION_READY);
        i.setData(Uri.parse("vapepro://steep/" + id));
        i.putExtra("id", id);
        i.putExtra("name", name);
        return PendingIntent.getBroadcast(ctx, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Programma (o riprogramma) il promemoria di un liquido. */
    static void scheduleOne(Context ctx, JSONObject o) {
        if (o == null) return;
        int id = o.optInt("id", 0);
        if (id == 0) return;
        cancel(ctx, id);
        if (o.optBoolean("tasted", false)) return;
        int offsetMin = ZoneId.systemDefault().getRules()
                .getOffset(java.time.Instant.now()).getTotalSeconds() / 60;
        long trigger = Calc.steepTriggerMillis(o.optLong("mix", 0), o.optInt("days", 7), offsetMin);
        if (trigger <= System.currentTimeMillis()) return; // già pronto: si vede in app
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        ensureChannel(ctx);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger,
                pending(ctx, id, o.optString("name", "Liquido")));
    }

    static void cancel(Context ctx, int id) {
        if (id == 0) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pending(ctx, id, ""));
        NotificationManager nm = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(id);
    }

    /** Riprogramma tutti i liquidi non assaggiati (avvio app e dopo riavvio). */
    static void scheduleAll(Context ctx) {
        try {
            SharedPreferences p = ctx.getSharedPreferences("maturazione", Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(p.getString("lista", "[]"));
            boolean changed = false;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (o.optInt("id", 0) == 0) {
                    o.put("id", (int) (System.currentTimeMillis() & 0x3fffffff) + i + 1);
                    changed = true;
                }
                scheduleOne(ctx, o);
            }
            if (changed) p.edit().putString("lista", arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private void showNotification(Context ctx, int id, String name) {
        ensureChannel(ctx);
        Intent open = new Intent(ctx, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent tap = PendingIntent.getActivity(ctx, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL)
                : new Notification.Builder(ctx);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("🎉 " + name + " è pronto!")
                .setContentText("La maturazione è finita: puoi assaggiarlo.")
                .setContentIntent(tap)
                .setAutoCancel(true);
        NotificationManager nm = (NotificationManager)
                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            try { nm.notify(id, b.build()); } catch (SecurityException ignored) { }
        }
    }
}
