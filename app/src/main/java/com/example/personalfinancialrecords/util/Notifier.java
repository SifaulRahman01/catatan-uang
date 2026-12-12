package com.example.personalfinancialrecords.util;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.ui.MainActivity;

import java.util.Arrays;

public class Notifier {

    public static final String CH_SOFT = "batas_lembut";
    public static final String CH_STRICT = "batas_tegas";
    public static final String CH_REMIND = "pengingat";

    private static final String STATE_PREFS = "notif_state";
    private static final int ID_DAILY = 1;
    private static final int ID_BACKUP = 2;
    private static final int ID_TEST = 3;
    private static final int ID_BUDGET_BASE = 1000;

    // Ikon bawaan Android. Boleh diganti ikon sendiri nanti.
    private static final int ICON = android.R.drawable.stat_sys_warning;

    // ===== Channel =====

    public static void createChannels(Context ctx) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return;

        NotificationChannel soft = new NotificationChannel(
                CH_SOFT, "Peringatan batas (lembut)", NotificationManager.IMPORTANCE_DEFAULT);
        soft.setDescription("Saat pemakaian mencapai 70% dari batas");

        NotificationChannel strict = new NotificationChannel(
                CH_STRICT, "Batas terlewati (tegas)", NotificationManager.IMPORTANCE_HIGH);
        strict.setDescription("Saat batas pengeluaran tercapai atau terlewati");
        strict.enableVibration(true);
        strict.setVibrationPattern(new long[]{0, 400, 200, 400});

        NotificationChannel remind = new NotificationChannel(
                CH_REMIND, "Pengingat", NotificationManager.IMPORTANCE_DEFAULT);
        remind.setDescription("Pengingat mencatat dan mencadangkan data");

        nm.createNotificationChannels(Arrays.asList(soft, strict, remind));
    }

    // ===== Peringatan batas =====

    /** HANYA dari background thread. Memeriksa semua batas dan mengirim notifikasi bila perlu. */
    public static void checkBudgets(Context ctx, AppDatabase db) {
        Context app = ctx.getApplicationContext();
        if (!Reminders.alertsOn(app)) return;

        SharedPreferences sp = app.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor ed = sp.edit();
        long now = System.currentTimeMillis();

        for (BudgetHelper.Status s : BudgetHelper.load(db)) {
            if (!s.hasLimit()) continue;

            int level = 0;                                   // 0 aman, 1 hampir, 2 habis
            if (s.spent >= s.item.batas) level = 2;
            else if (s.spent * 100 >= s.item.batas * 70) level = 1;

            // Level lama hanya berlaku di periode yang sama (harian/mingguan/bulanan)
            long periodStart = DayUtil.range(s.item.periode, now)[0];
            String key = "lvl_" + s.item.categoryId;
            String stored = sp.getString(key, "");
            int prev = 0;
            if (stored.startsWith(periodStart + ":")) {
                try {
                    prev = Integer.parseInt(stored.substring(stored.indexOf(':') + 1));
                } catch (NumberFormatException ignored) {
                    prev = 0;
                }
            }

            int id = ID_BUDGET_BASE + (int) s.item.categoryId;
            if (level > prev) {
                sendBudget(app, id, s, level);
            } else if (level < prev) {
                NotificationManagerCompat.from(app).cancel(id);   // misal setelah Batalkan
            }
            ed.putString(key, periodStart + ":" + level);
        }
        ed.apply();
    }

    private static String periodWord(String periode) {
        if ("weekly".equals(periode)) return "minggu ini";
        if ("monthly".equals(periode)) return "bulan ini";
        return "hari ini";
    }

    private static void sendBudget(Context ctx, int id, BudgetHelper.Status s, int level) {
        String name = s.item.categoryName;
        String when = periodWord(s.item.periode);

        if (level == 1) {
            long remaining = s.item.batas - s.spent;
            post(ctx, id, CH_SOFT,
                    "Hampir habis: " + name,
                    "Sisa jatah " + name + " " + when + " " + Format.rupiah(remaining)
                            + " dari " + Format.rupiah(s.item.batas) + ".");
        } else {
            long over = s.spent - s.item.batas;
            String text = over > 0
                    ? "Jatah " + name + " " + when + " sudah habis. Kamu sudah lewat "
                    + Format.rupiah(over) + ". Stop dulu."
                    : "Jatah " + name + " " + when + " sudah habis. Stop dulu, jangan tambah lagi.";
            post(ctx, id, CH_STRICT, "Jatah " + name + " habis!", text);
        }
    }

    // ===== Pengingat =====

    public static void showDailyReminder(Context ctx) {
        post(ctx, ID_DAILY, CH_REMIND,
                "Sudah catat pengeluaran hari ini?",
                "Belum ada pengeluaran tercatat hari ini. Ada yang lupa dicatat?");
    }

    public static void showBackupReminder(Context ctx) {
        post(ctx, ID_BACKUP, CH_REMIND,
                "Waktunya cadangkan data",
                "Buka Pengaturan lalu Ekspor cadangan, simpan ke Google Drive.");
    }

    public static void showTest(Context ctx) {
        post(ctx, ID_TEST, CH_REMIND,
                "Notifikasi aktif",
                "Kalau kamu melihat ini, pengingat akan sampai ke HP-mu.");
    }

    // ===== Pengirim =====

    @SuppressLint("MissingPermission")   // izin dicek lewat areNotificationsEnabled()
    private static void post(Context ctx, int id, String channel, String title, String text) {
        Context app = ctx.getApplicationContext();
        NotificationManagerCompat nm = NotificationManagerCompat.from(app);
        if (!nm.areNotificationsEnabled()) return;
        createChannels(app);

        Intent open = new Intent(app, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(app, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Versi untuk layar kunci: tanpa nominal
        Notification publicVersion = new NotificationCompat.Builder(app, channel)
                .setSmallIcon(ICON)
                .setContentTitle("Catatan Uang")
                .setContentText("Ada pemberitahuan baru")
                .build();

        Notification n = new NotificationCompat.Builder(app, channel)
                .setSmallIcon(ICON)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(CH_STRICT.equals(channel)
                        ? NotificationCompat.PRIORITY_HIGH
                        : NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
                .build();

        nm.notify(id, n);
    }
}