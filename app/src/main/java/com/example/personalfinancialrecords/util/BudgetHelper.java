package com.example.personalfinancialrecords.util;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.BudgetItem;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

public class BudgetHelper {

    /** Satu kategori beserta batas dan pemakaiannya. */
    public static class Status {
        public BudgetItem item;
        public long spent;

        public boolean hasLimit() {
            return item.batas > 0;
        }

        public int percent() {
            if (!hasLimit()) return 0;
            return (int) Math.min(100, spent * 100 / item.batas);
        }

        // Hijau < 70%, kuning 70-99%, merah kalau sudah mencapai batas
        public int colorRes() {
            if (!hasLimit()) return R.color.divider;
            if (spent >= item.batas) return R.color.status_red;
            if (spent * 100 >= item.batas * 70) return R.color.status_yellow;
            return R.color.status_green;
        }
    }

    /** HANYA boleh dipanggil dari background thread (AppDatabase.IO). */
    public static List<Status> load(AppDatabase db) {
        long now = System.currentTimeMillis();
        List<Status> result = new ArrayList<>();
        for (BudgetItem item : db.budgetDao().getBudgetItemsSync()) {
            long[] r = DayUtil.range(item.periode, now);
            Status s = new Status();
            s.item = item;
            s.spent = db.transactionDao().sumByCategorySync(item.categoryId, r[0], r[1]);
            result.add(s);
        }
        return result;
    }

    public static String periodLabel(String periode) {
        if ("weekly".equals(periode)) return "Mingguan";
        if ("monthly".equals(periode)) return "Bulanan";
        return "Harian";
    }

    /** Mengisi satu baris item_budget_progress dengan data Status. */
    public static void bindRow(View row, Status s) {
        Context ctx = row.getContext();
        TextView name = row.findViewById(R.id.tv_budget_name);
        TextView value = row.findViewById(R.id.tv_budget_value);
        LinearProgressIndicator bar = row.findViewById(R.id.progress_budget);

        if (s.hasLimit()) {
            name.setText(s.item.categoryName + " · " + periodLabel(s.item.periode));
            value.setText(Format.rupiah(s.spent) + " / " + Format.rupiah(s.item.batas));
            bar.setProgress(s.percent());
        } else {
            name.setText(s.item.categoryName);
            value.setText("Ketuk untuk atur batas");
            bar.setProgress(0);
        }
        bar.setIndicatorColor(ContextCompat.getColor(ctx, s.colorRes()));
    }
}