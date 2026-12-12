package com.example.personalfinancialrecords.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.personalfinancialrecords.data.AppDatabase;

import java.util.concurrent.TimeUnit;

/** Dijalankan WorkManager di background untuk pengingat harian dan cadangan. */
public class ReminderWorker extends Worker {

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        String type = getInputData().getString("type");

        if ("daily".equals(type)) {
            if (Reminders.dailyOn(ctx)) {
                AppDatabase db = AppDatabase.get(ctx);
                long now = System.currentTimeMillis();
                long start = DayUtil.startOfFinancialDay(now);
                long end = DayUtil.endOfFinancialDay(now);
                // Ingatkan hanya kalau hari ini belum ada pengeluaran tercatat
                if (db.transactionDao().getExpensesSync(start, end).isEmpty()) {
                    Notifier.showDailyReminder(ctx);
                }
            }
        } else if ("backup".equals(type)) {
            if (Reminders.backupOn(ctx)) {
                long sinceBackup = System.currentTimeMillis() - Reminders.lastBackup(ctx);
                // Lewati kalau sudah ekspor dalam 6 hari terakhir
                if (sinceBackup > TimeUnit.DAYS.toMillis(6)) {
                    Notifier.showBackupReminder(ctx);
                }
            }
        }
        return Result.success();
    }
}