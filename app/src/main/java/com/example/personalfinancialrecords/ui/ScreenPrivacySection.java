package com.example.personalfinancialrecords.ui;

import android.app.Activity;
import android.view.View;
import android.widget.Toast;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.util.ScreenPrivacy;
import com.google.android.material.materialswitch.MaterialSwitch;

/** Saklar "Sembunyikan isi di aplikasi terbaru" di layar Pengaturan. */
public class ScreenPrivacySection {

    public static void bind(View root, Activity activity) {
        MaterialSwitch sw = root.findViewById(R.id.switch_secure);

        // Isi kondisi awal dulu, baru pasang pendengar (supaya tidak terpicu sendiri)
        sw.setChecked(ScreenPrivacy.isEnabled(activity));

        sw.setOnCheckedChangeListener((button, on) -> {
            ScreenPrivacy.setEnabled(activity, on);
            ScreenPrivacy.apply(activity);   // berlaku langsung di layar ini
            Toast.makeText(activity,
                    on ? "Aktif. Screenshot di aplikasi ini juga diblokir."
                            : "Dimatikan. Screenshot kembali bisa dipakai.",
                    Toast.LENGTH_LONG).show();
        });
    }
}