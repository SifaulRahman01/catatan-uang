package com.example.personalfinancialrecords.util;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

public class DayUtil {

    // Hari keuangan berganti jam 03.00
    private static final int DAY_START_HOUR = 3;

    // Tanggal keuangan untuk sebuah waktu (jam 00.30 dihitung tanggal kemarin)
    private static LocalDate financialDate(long timeMillis, ZoneId zone) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(timeMillis), zone)
                .minusHours(DAY_START_HOUR)
                .toLocalDate();
    }

    private static long toMillis(LocalDate date, ZoneId zone) {
        return date.atTime(DAY_START_HOUR, 0)
                .atZone(zone)
                .toInstant()
                .toEpochMilli();
    }

    /** Awal hari keuangan (jam 03.00) yang memuat waktu tertentu. */
    public static long startOfFinancialDay(long timeMillis) {
        ZoneId zone = ZoneId.systemDefault();
        return toMillis(financialDate(timeMillis, zone), zone);
    }

    /** Akhir hari keuangan (awal hari berikutnya). */
    public static long endOfFinancialDay(long timeMillis) {
        ZoneId zone = ZoneId.systemDefault();
        return toMillis(financialDate(timeMillis, zone).plusDays(1), zone);
    }

    /** Nomor hari (epoch day) dari hari keuangan yang memuat waktu tertentu. */
    public static long financialEpochDay(long timeMillis) {
        return financialDate(timeMillis, ZoneId.systemDefault()).toEpochDay();
    }

    /** Awal (jam 03.00) dari sebuah nomor hari. */
    public static long startMillisOfEpochDay(long epochDay) {
        return toMillis(LocalDate.ofEpochDay(epochDay), ZoneId.systemDefault());
    }

    /**
     * Rentang waktu {awal, akhir} sesuai periode: "daily", "weekly" (mulai Senin),
     * atau "monthly" (mulai tanggal 1). Selain itu dianggap harian.
     */
    public static long[] range(String periode, long timeMillis) {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate d = financialDate(timeMillis, zone);
        LocalDate s;
        LocalDate e;
        if ("weekly".equals(periode)) {
            s = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            e = s.plusWeeks(1);
        } else if ("monthly".equals(periode)) {
            s = d.withDayOfMonth(1);
            e = s.plusMonths(1);
        } else {
            s = d;
            e = d.plusDays(1);
        }
        return new long[]{toMillis(s, zone), toMillis(e, zone)};
    }
}