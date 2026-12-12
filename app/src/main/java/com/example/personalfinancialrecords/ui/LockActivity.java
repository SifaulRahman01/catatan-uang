package com.example.personalfinancialrecords.ui;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.util.BiometricHelper;
import com.example.personalfinancialrecords.util.PinManager;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class LockActivity extends AppCompatActivity {

    private static final int PIN_LENGTH = 4;

    private final StringBuilder input = new StringBuilder();
    private final List<View> keys = new ArrayList<>();
    private TextView tvDots, tvMsg;
    private CountDownTimer timer;
    private boolean promptShowing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock);
        PinManager.setLockVisible(true);

        tvDots = findViewById(R.id.tv_lock_dots);
        tvMsg = findViewById(R.id.tv_lock_msg);
        buildKeypad(findViewById(R.id.keypad));

        // Tombol Back menyembunyikan aplikasi, tidak membuka isinya
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });

        showDots();
        checkLockout();

        // Sidik jari: hanya kalau diaktifkan, sensor tersedia, dan ada sidik jari terdaftar
        boolean bioReady = PinManager.isBiometricEnabled(this)
                && BiometricHelper.isAvailable(this);
        MaterialButton btnBio = findViewById(R.id.btn_lock_bio);
        if (bioReady) {
            btnBio.setVisibility(View.VISIBLE);
            btnBio.setOnClickListener(v -> startBiometric());
            tvMsg.post(this::startBiometric);   // dialog langsung terbuka
        }
    }

    // ===== Sidik jari =====

    private void startBiometric() {
        if (promptShowing || isFinishing()) return;
        promptShowing = true;

        BiometricHelper.prompt(this, "Buka Catatan Uang", "Tempelkan jari untuk masuk",
                new BiometricHelper.Callback() {
                    @Override
                    public void onSuccess() {
                        promptShowing = false;
                        PinManager.markUnlocked(LockActivity.this);
                        finish();   // kembali ke layar yang tadi terkunci
                    }

                    @Override
                    public void onError(CharSequence message, boolean userCancelled) {
                        promptShowing = false;
                        if (!userCancelled) {
                            tvMsg.setText(message + ". Gunakan PIN.");
                        }
                    }
                });
    }

    // ===== PIN =====

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private void buildKeypad(LinearLayout keypad) {
        String[][] rows = {
                {"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"", "0", "⌫"}};

        for (String[] row : rows) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            keypad.addView(line, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));

            for (String k : row) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(72), 1f);
                lp.setMargins(dp(6), dp(6), dp(6), dp(6));

                if (k.isEmpty()) {
                    line.addView(new View(this), lp);   // tempat kosong
                    continue;
                }
                MaterialButton b = new MaterialButton(this, null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                b.setText(k);
                b.setTextSize(22);
                b.setCornerRadius(dp(20));
                b.setOnClickListener(v -> onKey(k));
                keys.add(b);
                line.addView(b, lp);
            }
        }
    }

    private void onKey(String k) {
        if (PinManager.lockRemainingMs(this) > 0) return;

        if (k.equals("⌫")) {
            if (input.length() > 0) input.deleteCharAt(input.length() - 1);
        } else if (input.length() < PIN_LENGTH) {
            input.append(k);
        }
        showDots();

        if (input.length() == PIN_LENGTH) {
            String pin = input.toString();
            input.setLength(0);

            if (PinManager.verify(this, pin)) {
                finish();   // kembali ke layar yang tadi terkunci
                return;
            }
            showDots();
            if (PinManager.lockRemainingMs(this) > 0) {
                checkLockout();
            } else {
                tvMsg.setText("PIN salah. Sisa percobaan: " + PinManager.attemptsLeft(this));
            }
        }
    }

    private void showDots() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PIN_LENGTH; i++) {
            if (i > 0) sb.append(' ');
            sb.append(i < input.length() ? '●' : '○');
        }
        tvDots.setText(sb.toString());
    }

    private void setKeysEnabled(boolean enabled) {
        for (View v : keys) v.setEnabled(enabled);
    }

    // Kalau sedang dijeda karena terlalu banyak salah: matikan tombol dan hitung mundur
    private void checkLockout() {
        long remaining = PinManager.lockRemainingMs(this);
        if (timer != null) timer.cancel();

        if (remaining <= 0) {
            setKeysEnabled(true);
            return;
        }
        setKeysEnabled(false);
        timer = new CountDownTimer(remaining, 1000) {
            @Override
            public void onTick(long ms) {
                tvMsg.setText("Terlalu banyak percobaan salah. Coba lagi dalam "
                        + (ms / 1000 + 1) + " detik.");
            }

            @Override
            public void onFinish() {
                setKeysEnabled(true);
                tvMsg.setText("Masukkan PIN");
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        PinManager.setLockVisible(false);
        if (timer != null) timer.cancel();
    }
}