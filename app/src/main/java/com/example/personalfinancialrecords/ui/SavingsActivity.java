package com.example.personalfinancialrecords.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.personalfinancialrecords.util.MoneyInput;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.SavingEntry;
import com.example.personalfinancialrecords.data.SavingGoal;
import com.example.personalfinancialrecords.util.Format;
import com.example.personalfinancialrecords.util.KipHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class SavingsActivity extends AppCompatActivity {

    private AppDatabase db;
    private TextView tvTotal, tvGoal, tvGoalInfo, tvKip, tvEmpty;
    private LinearProgressIndicator bar;
    private SavingAdapter adapter;

    private long total = 0;
    private SavingGoal goal = null;
    private KipHelper.Summary summary = null;   // null = belum selesai dimuat

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_savings);

        db = AppDatabase.get(this);

        // 1. Hubungkan variabel dengan XML
        tvTotal = findViewById(R.id.tv_sav_total);
        tvGoal = findViewById(R.id.tv_sav_goal);
        tvGoalInfo = findViewById(R.id.tv_sav_goal_info);
        tvKip = findViewById(R.id.tv_sav_kip);
        tvEmpty = findViewById(R.id.tv_sav_empty);
        bar = findViewById(R.id.progress_sav);
        RecyclerView rv = findViewById(R.id.rv_savings);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_deposit).setOnClickListener(v -> showAmountDialog(true));
        findViewById(R.id.btn_withdraw).setOnClickListener(v -> showAmountDialog(false));
        findViewById(R.id.btn_goal).setOnClickListener(v -> showGoalDialog());

        // 2. Daftar catatan
        adapter = new SavingAdapter();
        adapter.setOnLongClick(this::deleteEntry);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        // 3. Data
        db.savingsDao().getAll().observe(this, list -> {
            adapter.setItems(list);
            tvEmpty.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });
        db.savingsDao().getTotal().observe(this, t -> {
            total = t == null ? 0 : t;
            showTotals();
            loadKip();
        });
        db.savingsDao().getGoal().observe(this, g -> {
            goal = g;
            showTotals();
        });
    }

    // ===== Tampilan =====

    private void showTotals() {
        tvTotal.setText(Format.rupiah(total));

        if (goal != null && goal.target > 0) {
            int percent = (int) Math.min(100, total * 100 / goal.target);
            tvGoal.setText("Tujuan: " + goal.nama);
            bar.setProgress(percent);
            long left = goal.target - total;
            tvGoalInfo.setText(left > 0
                    ? Format.rupiah(total) + " dari " + Format.rupiah(goal.target)
                    + " (" + percent + "%). Kurang " + Format.rupiah(left) + "."
                    : "Tujuan tercapai! " + Format.rupiah(total) + " dari "
                    + Format.rupiah(goal.target) + ".");
        } else {
            tvGoal.setText("Belum ada tujuan");
            bar.setProgress(0);
            tvGoalInfo.setText("Ketuk Atur tujuan kalau ingin punya patokan.");
        }

        if (summary != null && summary.hasSemester) {
            long free = summary.kipRemaining() - total;
            tvKip.setText("Sisa KIP " + money(summary.kipRemaining())
                    + " · tabungan " + Format.rupiah(total)
                    + " · KIP yang bebas dipakai " + money(free));
        } else {
            tvKip.setText("");
        }
    }

    private String money(long v) {
        return v < 0 ? "-" + Format.rupiah(-v) : Format.rupiah(v);
    }

    private void loadKip() {
        AppDatabase.IO.execute(() -> {
            KipHelper.Summary s = KipHelper.load(db);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                summary = s;
                showTotals();
            });
        });
    }

    // ===== Tabung / Ambil =====

    private void showAmountDialog(boolean deposit) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_saving, null, false);
        TextView hint = content.findViewById(R.id.tv_dlg_hint);
        EditText etAmount = content.findViewById(R.id.et_dlg_amount);
        MoneyInput.attach(etAmount);
        EditText etNote = content.findViewById(R.id.et_dlg_note);

        etAmount.setHint(deposit ? "Nominal ditabung (Rp)" : "Nominal diambil (Rp)");
        etNote.setHint("Catatan (opsional)");

        if (deposit && summary != null && summary.hasSemester && summary.kipTotal > 0) {
            hint.setText("Saran: 10% dari KIP = " + Format.rupiah(summary.kipTotal / 10)
                    + ". Boleh berapa pun.");
            hint.setVisibility(View.VISIBLE);
        } else if (!deposit) {
            hint.setText("Tabungan saat ini " + Format.rupiah(total));
            hint.setVisibility(View.VISIBLE);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(deposit ? "Tabung" : "Ambil dari tabungan")
                .setView(content)
                .setPositiveButton("Simpan", null)   // diatur manual agar tidak menutup saat salah
                .setNegativeButton("Batal", null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long amount = parse(etAmount);
            if (amount <= 0) {
                etAmount.setError("Isi nominal lebih dari 0");
                return;
            }
            if (!deposit && amount > total) {
                etAmount.setError("Melebihi tabungan (" + Format.rupiah(total) + ")");
                return;
            }

            SavingEntry e = new SavingEntry();
            e.waktu = System.currentTimeMillis();
            e.amount = deposit ? amount : -amount;
            e.catatan = etNote.getText().toString().trim();

            AppDatabase.IO.execute(() -> db.savingsDao().insert(e));
            Toast.makeText(this, deposit ? "Tabungan bertambah" : "Tabungan diambil",
                    Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
    }

    // ===== Tujuan =====

    private void showGoalDialog() {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_saving, null, false);
        EditText etTarget = content.findViewById(R.id.et_dlg_amount);
        MoneyInput.attach(etTarget);
        EditText etName = content.findViewById(R.id.et_dlg_note);

        etTarget.setHint("Target (Rp)");
        etName.setHint("Nama tujuan, contoh: Laptop");
        if (goal != null) {
            etTarget.setText(String.valueOf(goal.target));
            etName.setText(goal.nama);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Tujuan tabungan")
                .setView(content)
                .setPositiveButton("Simpan", null)
                .setNegativeButton("Batal", null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            long target = parse(etTarget);
            if (name.isEmpty()) {
                etName.setError("Isi nama tujuan");
                return;
            }
            if (target <= 0) {
                etTarget.setError("Isi target lebih dari 0");
                return;
            }

            SavingGoal g = new SavingGoal();
            g.id = goal == null ? 0 : goal.id;   // 0 = baru, selain itu menimpa yang lama
            g.nama = name;
            g.target = target;

            AppDatabase.IO.execute(() -> db.savingsDao().upsertGoal(g));
            Toast.makeText(this, "Tujuan tersimpan", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
    }

    // ===== Hapus catatan =====

    private void deleteEntry(SavingEntry e) {
        // Menghapus catatan menabung tidak boleh membuat saldo minus
        if (total - e.amount < 0) {
            Toast.makeText(this,
                    "Tidak bisa dihapus: saldo tabungan akan minus. Hapus catatan pengambilan dulu.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        AppDatabase.IO.execute(() -> db.savingsDao().delete(e));
        Snackbar.make(findViewById(android.R.id.content), "Catatan dihapus", Snackbar.LENGTH_LONG)
                .setAction("Batalkan", v ->
                        AppDatabase.IO.execute(() -> db.savingsDao().insert(e)))
                .show();
    }

    private long parse(EditText et) {
        return MoneyInput.value(et);
    }
}