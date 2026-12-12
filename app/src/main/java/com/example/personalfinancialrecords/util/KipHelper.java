package com.example.personalfinancialrecords.util;

import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.DayOverride;
import com.example.personalfinancialrecords.data.Semester;
import com.example.personalfinancialrecords.data.TransactionEntity;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class KipHelper {

    /** Ringkasan uang masuk hari ini dan dana KIP. */
    public static class Summary {
        public boolean hasSemester;
        public long allowanceToday;   // uang saku hari ini
        public long incomeToday;      // pemasukan manual hari ini
        public long spentToday;
        public long kipTotal;
        public long kipUsed;

        public long kipRemaining() {
            return kipTotal - kipUsed;
        }
    }

    /** Apakah hari ini termasuk jadwal kuliah (dan masih di dalam rentang semester)? */
    public static boolean isScheduled(Semester s, long epochDay) {
        if (epochDay < s.tanggalMulai || epochDay > s.tanggalSelesai) return false;
        int dow = LocalDate.ofEpochDay(epochDay).getDayOfWeek().getValue(); // 1 = Senin
        return (s.kuliahMask & (1 << (dow - 1))) != 0;
    }

    /** Uang saku untuk satu hari, memperhitungkan catatan "tidak kuliah / kuliah" (boleh null). */
    public static long allowanceForDay(Semester s, long epochDay, DayOverride o) {
        if (o != null) {
            if ("skip".equals(o.status)) return 0;
            if ("extra".equals(o.status)) {
                return o.nominal >= 0 ? o.nominal : s.allowancePerDay;
            }
        }
        return isScheduled(s, epochDay) ? s.allowancePerDay : 0;
    }

    /** HANYA boleh dipanggil dari background thread (AppDatabase.IO). */
    public static Summary load(AppDatabase db) {
        Summary r = new Summary();
        Semester s = db.semesterDao().getActiveSync();
        if (s == null) return r;
        r.hasSemester = true;
        r.kipTotal = s.kipTotal;

        Map<Long, DayOverride> overrides = new HashMap<>();
        for (DayOverride o : db.dayOverrideDao().getAllSync()) {
            overrides.put(o.tanggal, o);
        }

        long today = DayUtil.financialEpochDay(System.currentTimeMillis());
        long last = Math.min(today, s.tanggalSelesai);

        long from = DayUtil.startMillisOfEpochDay(Math.min(s.tanggalMulai, today));
        long to = DayUtil.startMillisOfEpochDay(today + 1);

        // Pengeluaran per hari keuangan
        Map<Long, Long> spent = new HashMap<>();
        for (TransactionEntity t : db.transactionDao().getExpensesSync(from, to)) {
            long day = DayUtil.financialEpochDay(t.waktu);
            Long cur = spent.get(day);
            spent.put(day, (cur == null ? 0 : cur) + t.amount);
        }

        // Pemasukan manual per hari keuangan
        Map<Long, Long> income = new HashMap<>();
        for (TransactionEntity t : db.transactionDao().getIncomesSync(from, to)) {
            long day = DayUtil.financialEpochDay(t.waktu);
            Long cur = income.get(day);
            income.put(day, (cur == null ? 0 : cur) + t.amount);
        }

        // KIP terpakai = pengeluaran yang melebihi (uang saku + pemasukan), dihitung per hari
        long used = 0;
        for (long d = s.tanggalMulai; d <= last; d++) {
            Long sp = spent.get(d);
            Long inc = income.get(d);
            long spentDay = sp == null ? 0 : sp;
            long money = allowanceForDay(s, d, overrides.get(d)) + (inc == null ? 0 : inc);
            if (spentDay > money) used += spentDay - money;
        }
        r.kipUsed = used;

        r.allowanceToday = allowanceForDay(s, today, overrides.get(today));
        Long it = income.get(today);
        r.incomeToday = it == null ? 0 : it;
        Long st = spent.get(today);
        r.spentToday = st == null ? 0 : st;
        return r;
    }
}