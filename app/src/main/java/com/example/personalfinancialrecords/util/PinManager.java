package com.example.personalfinancialrecords.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** Menyimpan PIN (sebagai hash) dan mengatur kapan aplikasi harus terkunci. */
public class PinManager {

    private static final String PREFS = "pin_settings";
    private static final long TIMEOUT_MS = 30_000;   // terkunci lagi setelah 30 detik di luar aplikasi
    private static final int MAX_TRIES = 5;
    private static final long LOCKOUT_MS = 30_000;   // jeda setelah 5 kali salah

    private static boolean unlocked = false;   // hilang saat proses aplikasi mati
    private static boolean lockVisible = false;
    private static int started = 0;            // jumlah layar aplikasi yang sedang tampil
    private static long bgTime = 0;            // kapan aplikasi terakhir masuk latar belakang

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context c) {
        return sp(c).contains("hash");
    }

    // ===== Sidik jari =====

    /** Sidik jari hanya berlaku kalau PIN juga aktif. */
    public static boolean isBiometricEnabled(Context c) {
        return isEnabled(c) && sp(c).getBoolean("bio", false);
    }

    public static void setBiometricEnabled(Context c, boolean value) {
        sp(c).edit().putBoolean("bio", value).apply();
    }

    /** Dipanggil setelah sidik jari berhasil: aplikasi dianggap sudah dibuka. */
    public static void markUnlocked(Context c) {
        unlocked = true;
        sp(c).edit().putInt("fails", 0).apply();
    }

    // ===== Mengatur PIN =====

    public static void setPin(Context c, String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String saltText = Base64.encodeToString(salt, Base64.NO_WRAP);
        sp(c).edit()
                .putString("salt", saltText)
                .putString("hash", hash(saltText, pin))
                .putInt("fails", 0)
                .putLong("lock_until", 0)
                .apply();
        unlocked = true;   // baru membuat PIN, jangan langsung dikunci
    }

    /** Menghapus PIN beserta pengaturan sidik jari. */
    public static void clearPin(Context c) {
        sp(c).edit().clear().apply();
        unlocked = true;
    }

    private static String hash(String salt, String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest((salt + ":" + pin).getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // ===== Memeriksa PIN =====

    /** Sisa waktu jeda (ms) kalau terlalu banyak salah, 0 kalau tidak sedang dijeda. */
    public static long lockRemainingMs(Context c) {
        long left = sp(c).getLong("lock_until", 0) - System.currentTimeMillis();
        return Math.max(0, left);
    }

    public static int attemptsLeft(Context c) {
        return Math.max(0, MAX_TRIES - sp(c).getInt("fails", 0));
    }

    /** Mengembalikan true kalau PIN benar. Salah berulang memicu jeda. */
    public static boolean verify(Context c, String pin) {
        if (lockRemainingMs(c) > 0) return false;

        SharedPreferences p = sp(c);
        String salt = p.getString("salt", "");
        String stored = p.getString("hash", "");
        boolean ok = MessageDigest.isEqual(
                hash(salt, pin).getBytes(StandardCharsets.UTF_8),
                stored.getBytes(StandardCharsets.UTF_8));

        if (ok) {
            p.edit().putInt("fails", 0).apply();
            unlocked = true;
            return true;
        }

        int fails = p.getInt("fails", 0) + 1;
        SharedPreferences.Editor ed = p.edit();
        if (fails >= MAX_TRIES) {
            ed.putInt("fails", 0).putLong("lock_until", System.currentTimeMillis() + LOCKOUT_MS);
        } else {
            ed.putInt("fails", fails);
        }
        ed.apply();
        return false;
    }

    // ===== Siklus layar (dipanggil BaseActivity) =====

    /** Dipanggil saat sebuah layar tampil. Mengembalikan true kalau layar kunci perlu dibuka. */
    public static boolean onActivityStarted(Context c) {
        boolean first = started == 0;
        started++;

        if (!isEnabled(c)) {
            unlocked = true;
            return false;
        }
        if (first && bgTime > 0 && System.currentTimeMillis() - bgTime > TIMEOUT_MS) {
            unlocked = false;
        }
        if (first) bgTime = 0;
        return !unlocked && !lockVisible;
    }

    public static void onActivityStopped() {
        if (started > 0) started--;
        if (started == 0) bgTime = System.currentTimeMillis();
    }

    public static void setLockVisible(boolean v) {
        lockVisible = v;
    }
}