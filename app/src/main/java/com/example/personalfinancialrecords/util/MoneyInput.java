package com.example.personalfinancialrecords.util;

import android.text.Editable;
import android.text.InputFilter;
import android.text.Selection;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.widget.EditText;

/** Kolom nominal rupiah: titik ribuan muncul otomatis saat mengetik. */
public class MoneyInput {

    private static final int MAX_DIGITS = 10;

    /** Pasang ke sebuah kolom. Panggil SEBELUM setText supaya isi awal ikut diformat. */
    public static void attach(EditText et) {
        // Terima angka dan titik (titiknya dibuat otomatis oleh kode ini)
        et.setKeyListener(DigitsKeyListener.getInstance("0123456789."));
        // Batas panjang dari XML dilepas, penjagaan dilakukan di bawah berdasarkan jumlah angka
        et.setFilters(new InputFilter[0]);

        et.addTextChangedListener(new TextWatcher() {
            private boolean busy = false;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (busy) return;
                busy = true;

                String digits = s.toString().replaceAll("[^0-9]", "");
                if (digits.length() > MAX_DIGITS) digits = digits.substring(0, MAX_DIGITS);
                digits = digits.replaceFirst("^0+(?=.)", "");   // "007" jadi "7", "0" tetap "0"

                String formatted = group(digits);
                if (!formatted.equals(s.toString())) {
                    s.replace(0, s.length(), formatted);
                }
                Selection.setSelection(s, s.length());
                busy = false;
            }
        });
    }

    /** Nilai angka dari kolom, 0 kalau kosong. */
    public static long value(EditText et) {
        String digits = String.valueOf(et.getText()).replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** True kalau kolom belum diisi angka sama sekali. */
    public static boolean isEmpty(EditText et) {
        return String.valueOf(et.getText()).replaceAll("[^0-9]", "").isEmpty();
    }

    // 1234567 jadi "1.234.567"
    private static String group(String digits) {
        StringBuilder sb = new StringBuilder();
        int n = digits.length();
        for (int i = 0; i < n; i++) {
            if (i > 0 && (n - i) % 3 == 0) sb.append('.');
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }
}