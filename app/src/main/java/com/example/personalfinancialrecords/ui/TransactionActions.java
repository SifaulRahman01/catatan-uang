package com.example.personalfinancialrecords.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.TransactionEntity;
import com.example.personalfinancialrecords.data.TransactionItem;
import com.example.personalfinancialrecords.util.Format;
import com.example.personalfinancialrecords.util.Notifier;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/** Aksi ubah dan hapus transaksi yang dipakai beberapa layar. */
public class TransactionActions {

    /** Membuka form dalam mode ubah. */
    public static void edit(Context ctx, TransactionItem item) {
        Intent i = new Intent(ctx, AddTransactionActivity.class);
        i.putExtra(AddTransactionActivity.EXTRA_ID, item.id);
        ctx.startActivity(i);
    }

    /** Dialog konfirmasi, lalu hapus dengan Snackbar Batalkan. */
    public static void confirmDelete(Fragment f, TransactionItem item) {
        Context ctx = f.requireContext();
        String label = item.categoryName + " " + Format.rupiah(item.amount);
        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Hapus transaksi?")
                .setMessage(label + " akan dihapus.")
                .setPositiveButton("Hapus", (d, w) -> delete(f, item.id, label))
                .setNegativeButton("Batal", null)
                .show();
    }

    private static void delete(Fragment f, long id, String label) {
        Context app = f.requireContext().getApplicationContext();
        AppDatabase db = AppDatabase.get(app);

        AppDatabase.IO.execute(() -> {
            TransactionEntity t = db.transactionDao().getByIdSync(id);
            if (t == null) return;
            db.transactionDao().delete(t);
            Notifier.checkBudgets(app, db);

            Activity a = f.getActivity();
            if (a == null) return;
            a.runOnUiThread(() -> {
                if (!f.isAdded() || f.getView() == null) return;
                Snackbar.make(f.requireView(), label + " dihapus", Snackbar.LENGTH_LONG)
                        .setAction("Batalkan", v -> AppDatabase.IO.execute(() -> {
                            // id lama ikut dikembalikan, jadi transaksi persis seperti semula
                            db.transactionDao().insert(t);
                            Notifier.checkBudgets(app, db);
                        }))
                        .show();
            });
        });
    }
}