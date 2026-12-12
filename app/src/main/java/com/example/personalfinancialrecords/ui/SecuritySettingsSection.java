package com.example.personalfinancialrecords.ui;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.biometric.BiometricManager;
import androidx.fragment.app.FragmentActivity;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.util.BiometricHelper;
import com.example.personalfinancialrecords.util.PinManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.function.Consumer;

/** Bagian "Keamanan" di layar Pengaturan: PIN dan sidik jari. */
public class SecuritySettingsSection {

    private final Context ctx;
    private final FragmentActivity activity;
    private final MaterialSwitch swPin, swBio;
    private final View btnChange;
    private final TextView tvBioInfo;

    // Pendengar dilepas sebentar saat saklar diubah lewat kode, supaya tidak terpicu sendiri
    private final CompoundButton.OnCheckedChangeListener pinListener =
            (button, checked) -> onPinToggled(checked);
    private final CompoundButton.OnCheckedChangeListener bioListener =
            (button, checked) -> onBioToggled(checked);

    public static void bind(View root, FragmentActivity activity) {
        new SecuritySettingsSection(root, activity);
    }

    private SecuritySettingsSection(View root, FragmentActivity activity) {
        this.activity = activity;
        this.ctx = activity;
        swPin = root.findViewById(R.id.switch_pin);
        swBio = root.findViewById(R.id.switch_bio);
        btnChange = root.findViewById(R.id.btn_change_pin);
        tvBioInfo = root.findViewById(R.id.tv_bio_info);

        btnChange.setOnClickListener(v ->
                askCurrent("Ubah PIN", correct -> {
                    if (correct) createPin(ok -> refresh());
                }));

        refresh();
    }

    // ===== Tampilan =====

    /** Menyesuaikan semua saklar dengan kondisi sekarang. */
    private void refresh() {
        boolean pinOn = PinManager.isEnabled(ctx);
        int status = BiometricHelper.status(ctx);
        boolean available = status == BiometricManager.BIOMETRIC_SUCCESS;

        swPin.setOnCheckedChangeListener(null);
        swPin.setChecked(pinOn);
        swPin.setOnCheckedChangeListener(pinListener);
        btnChange.setEnabled(pinOn);

        swBio.setOnCheckedChangeListener(null);
        swBio.setChecked(pinOn && available && PinManager.isBiometricEnabled(ctx));
        swBio.setEnabled(pinOn && available);
        swBio.setOnCheckedChangeListener(bioListener);

        if (!pinOn) {
            tvBioInfo.setText("Nyalakan Kunci PIN dulu untuk memakai sidik jari.");
        } else if (status == BiometricManager.BIOMETRIC_SUCCESS) {
            tvBioInfo.setText("Buka aplikasi dengan sidik jari. PIN tetap bisa dipakai.");
        } else if (status == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            tvBioInfo.setText("Belum ada sidik jari terdaftar di HP. Daftarkan dulu di Pengaturan HP.");
        } else if (status == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE) {
            tvBioInfo.setText("HP ini tidak punya sensor sidik jari yang bisa dipakai.");
        } else {
            tvBioInfo.setText("Sidik jari belum tersedia di HP ini saat ini.");
        }
    }

    // ===== Saklar PIN =====

    private void onPinToggled(boolean checked) {
        if (checked) {
            createPin(ok -> refresh());
        } else {
            askCurrent("Matikan kunci PIN", correct -> {
                if (correct) {
                    PinManager.clearPin(ctx);   // sekaligus mematikan sidik jari
                    Toast.makeText(ctx, "Kunci PIN dimatikan", Toast.LENGTH_SHORT).show();
                }
                refresh();
            });
        }
    }

    // ===== Saklar sidik jari =====

    private void onBioToggled(boolean checked) {
        if (!checked) {
            PinManager.setBiometricEnabled(ctx, false);
            refresh();
            return;
        }
        // Menyalakan: minta satu kali sidik jari untuk memastikan sensornya jalan
        BiometricHelper.prompt(activity, "Aktifkan sidik jari",
                "Tempelkan jari untuk memastikan sensor berfungsi",
                new BiometricHelper.Callback() {
                    @Override
                    public void onSuccess() {
                        PinManager.setBiometricEnabled(ctx, true);
                        Toast.makeText(ctx, "Sidik jari aktif", Toast.LENGTH_SHORT).show();
                        refresh();
                    }

                    @Override
                    public void onError(CharSequence message, boolean userCancelled) {
                        if (!userCancelled) {
                            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show();
                        }
                        refresh();   // saklar kembali mati
                    }
                });
    }

    // ===== Alur PIN =====

    /** Meminta PIN saat ini. result = true kalau benar. */
    private void askCurrent(String title, Consumer<Boolean> result) {
        long wait = PinManager.lockRemainingMs(ctx);
        if (wait > 0) {
            Toast.makeText(ctx, "Terlalu banyak percobaan salah. Coba lagi dalam "
                    + (wait / 1000 + 1) + " detik.", Toast.LENGTH_SHORT).show();
            result.accept(false);
            return;
        }
        askPin(title, "Masukkan PIN saat ini", pin -> {
            boolean ok = PinManager.verify(ctx, pin);
            if (!ok) {
                Toast.makeText(ctx, "PIN salah", Toast.LENGTH_SHORT).show();
            }
            result.accept(ok);
        }, () -> result.accept(false));
    }

    /** Membuat PIN baru (masukkan dua kali). result = true kalau PIN aktif setelahnya. */
    private void createPin(Consumer<Boolean> result) {
        askPin("Buat PIN", "Masukkan 4 digit angka", first ->
                        askPin("Ulangi PIN", "Masukkan PIN yang sama sekali lagi", second -> {
                            if (first.equals(second)) {
                                PinManager.setPin(ctx, first);
                                Toast.makeText(ctx, "PIN tersimpan", Toast.LENGTH_SHORT).show();
                                result.accept(true);
                            } else {
                                Toast.makeText(ctx, "PIN tidak sama, coba lagi", Toast.LENGTH_SHORT).show();
                                result.accept(PinManager.isEnabled(ctx));
                            }
                        }, () -> result.accept(PinManager.isEnabled(ctx))),
                () -> result.accept(PinManager.isEnabled(ctx)));
    }

    /** Dialog satu kolom untuk PIN 4 digit. */
    private void askPin(String title, String message, Consumer<String> onPin, Runnable onCancel) {
        EditText et = new EditText(ctx);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        et.setGravity(Gravity.CENTER);
        et.setTextSize(28);
        et.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);

        int pad = (int) (24 * ctx.getResources().getDisplayMetrics().density);
        FrameLayout box = new FrameLayout(ctx);
        box.setPadding(pad, 8, pad, 0);
        box.addView(et);

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setView(box)
                .setPositiveButton("OK", null)   // diatur manual agar tidak menutup saat salah isi
                .setNegativeButton("Batal", (d, w) -> onCancel.run())
                .setOnCancelListener(d -> onCancel.run())
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String pin = et.getText().toString();
            if (pin.length() != 4) {
                et.setError("PIN harus 4 digit");
                return;
            }
            dialog.dismiss();
            onPin.accept(pin);
        });
    }
}