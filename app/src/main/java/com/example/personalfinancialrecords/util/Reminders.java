package com.example.personalfinancialrecords.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.concurrent.TimeUnit;

/** Pengaturan notifikasi dan penjadwalan pengingat. */
public class Reminders {

    private static final String PREFS = "notif_settings";
    private static final String WORK_DAILY = "reminder_daily";
    private static final String WORK_BACKUP = "reminder_backup";

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ===== Pengaturan =====

    public static boolean alertsOn(Context c) { return sp(c).getBoolean("alerts_on", true); }
    public static void setAlertsOn(Context c, boolean v) { sp(c).edit().putBoolean("alerts_on", v).apply(); }

    public static boolean dailyOn(Context c) { return sp(c).getBoolean("daily_on", true); }
    public static void setDailyOn(Context c, boolean v) { sp(c).edit().putBoolean("daily_on", v).apply(); }

    public static int dailyHour(Context c) { return sp(c).getInt("daily_hour", 20); }
    public static int dailyMinute(Context c) { return sp(c).getInt("daily_min", 0); }
    public static void setDailyTime(Context c, int hour, int minute) {
        sp(c).edit().putInt("daily_hour", hour).putInt("daily_min", minute).apply();
    }

    public static boolean backupOn(Context c) { return sp(c).getBoolean("backup_on", true); }
    public static void setBackupOn(Context c, boolean v) { sp(c).edit().putBoolean("backup_on", v).apply(); }

    public static long lastBackup(Context c) { return sp(c).getLong("last_backup", 0); }
    public static void markBackupDone(Context c) {
        sp(c).edit().putLong("last_backup", System.currentTimeMillis()).apply();
    }

    // ===== Penjadwalan =====

    /** Dipanggil saat aplikasi dibuka: jadwal yang sudah ada dibiarkan. */
    public static void ensureScheduled(Context c) {
        apply(c, ExistingPeriodicWorkPolicy.KEEP);
    }

    /** Dipanggil saat pengaturan diubah: jadwal dibuat ulang. */
    public static void reschedule(Context c) {
        apply(c, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE);
    }

    private static void apply(Context c, ExistingPeriodicWorkPolicy policy) {
        Context app = c.getApplicationContext();
        WorkManager wm = WorkManager.getInstance(app);

        if (dailyOn(app)) {
            enqueue(wm, WORK_DAILY, "daily", 1,
                    delayMillis(dailyHour(app), dailyMinute(app), false), policy);
        } else {
            wm.cancelUniqueWork(WORK_DAILY);
        }

        if (backupOn(app)) {
            enqueue(wm, WORK_BACKUP, "backup", 7,
                    delayMillis(19, 0, true), policy);
        } else {
            wm.cancelUniqueWork(WORK_BACKUP);
        }
    }

    private static void enqueue(WorkManager wm, String name, String type, int days,
                                long delayMs, ExistingPeriodicWorkPolicy policy) {
        PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(
                ReminderWorker.class, days, TimeUnit.DAYS)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(new Data.Builder().putString("type", type).build())
                .build();
        wm.enqueueUniquePeriodicWork(name, policy, req);
    }

    // Selisih dari sekarang ke jam target berikutnya (weekly = hari Minggu)
    private static long delayMillis(int hour, int minute, boolean weekly) {
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime t = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);
        if (weekly) t = t.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        if (!t.isAfter(now)) t = t.plusDays(weekly ? 7 : 1);
        return Duration.between(now, t).toMillis();
    }
}