package com.example.personalfinancialrecords.util;

import java.text.NumberFormat;
import java.util.Locale;

public class Format {

    private static final NumberFormat NF =
            NumberFormat.getInstance(new Locale("id", "ID"));

    public static String rupiah(long amount) {
        return "Rp " + NF.format(amount);
    }

    /** 20000 jadi "20rb". Nominal lain tampil lengkap, misalnya "Rp 1.500.000". */
    public static String shortRupiah(long amount) {
        if (amount >= 1000 && amount < 1_000_000 && amount % 1000 == 0) {
            return (amount / 1000) + "rb";
        }
        return rupiah(amount);
    }
}