package com.example.personalfinancialrecords.util;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.WindowManager;

/** Pengaturan untuk menyembunyikan isi aplikasi di daftar aplikasi terbaru. */
public class ScreenPrivacy {

    private static final String PREFS = "privacy_settings";
    private static final String KEY = "secure_screen";

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context c) {
        return sp(c).getBoolean(KEY, false);
    }

    public static void setEnabled(Context c, boolean value) {
        sp(c).edit().putBoolean(KEY, value).apply();
    }

    /** Memasang atau melepas tanda aman pada jendela sebuah layar sesuai pengaturan. */
    public static void apply(Activity activity) {
        if (isEnabled(activity)) {
            activity.getWindow().setFlags(
                    WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }
}