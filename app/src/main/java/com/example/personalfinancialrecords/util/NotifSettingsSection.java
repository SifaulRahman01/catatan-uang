package com.example.personalfinancialrecords.ui;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import androidx.core.app.NotificationManagerCompat;
import androidx.fragment.app.FragmentManager;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.util.Notifier;
import com.example.personalfinancialrecords.util.Reminders;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.Locale;

/** Menghubungkan bagian "Notifikasi" di layar Pengaturan dengan datanya. */
public class NotifSettingsSection {

    public static void bind(View root, FragmentManager fm) {
        Context ctx = root.getContext();

        MaterialSwitch swAlerts = root.findViewById(R.id.switch_alerts);
        MaterialSwitch swDaily = root.findViewById(R.id.switch_daily);
        MaterialSwitch swBackup = root.findViewById(R.id.switch_backup);
        MaterialButton btnTime = root.findViewById(R.id.btn_daily_time);
        TextView tvWarn = root.findViewById(R.id.tv_notif_warn);

        // Isi kondisi awal dulu, baru pasang pendengar (supaya tidak terpicu sendiri)
        swAlerts.setChecked(Reminders.alertsOn(ctx));
        swDaily.setChecked(Reminders.dailyOn(ctx));
        swBackup.setChecked(Reminders.backupOn(ctx));
        btnTime.setText(timeText(Reminders.dailyHour(ctx), Reminders.dailyMinute(ctx)));
        btnTime.setEnabled(swDaily.isChecked());

        swAlerts.setOnCheckedChangeListener((b, on) -> Reminders.setAlertsOn(ctx, on));

        swDaily.setOnCheckedChangeListener((b, on) -> {
            Reminders.setDailyOn(ctx, on);
            btnTime.setEnabled(on);
            Reminders.reschedule(ctx);
        });

        swBackup.setOnCheckedChangeListener((b, on) -> {
            Reminders.setBackupOn(ctx, on);
            Reminders.reschedule(ctx);
        });

        btnTime.setOnClickListener(v -> {
            MaterialTimePicker picker = new MaterialTimePicker.Builder()
                    .setTimeFormat(TimeFormat.CLOCK_24H)
                    .setHour(Reminders.dailyHour(ctx))
                    .setMinute(Reminders.dailyMinute(ctx))
                    .setTitleText("Jam pengingat harian")
                    .build();
            picker.addOnPositiveButtonClickListener(x -> {
                Reminders.setDailyTime(ctx, picker.getHour(), picker.getMinute());
                btnTime.setText(timeText(picker.getHour(), picker.getMinute()));
                Reminders.reschedule(ctx);
            });
            picker.show(fm, "time");
        });

        root.findViewById(R.id.btn_notif_test).setOnClickListener(v -> Notifier.showTest(ctx));

        // Peringatan kalau notifikasi dimatikan di pengaturan HP
        boolean enabled = NotificationManagerCompat.from(ctx).areNotificationsEnabled();
        tvWarn.setVisibility(enabled ? View.GONE : View.VISIBLE);
        tvWarn.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, ctx.getPackageName());
            ctx.startActivity(i);
        });
    }

    private static String timeText(int hour, int minute) {
        return "Jam " + String.format(Locale.US, "%02d.%02d", hour, minute);
    }
}