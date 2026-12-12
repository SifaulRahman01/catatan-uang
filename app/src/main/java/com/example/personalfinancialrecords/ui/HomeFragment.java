package com.example.personalfinancialrecords.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.DayOverride;
import com.example.personalfinancialrecords.data.QuickItem;
import com.example.personalfinancialrecords.data.Semester;
import com.example.personalfinancialrecords.data.TransactionEntity;
import com.example.personalfinancialrecords.util.BudgetHelper;
import com.example.personalfinancialrecords.util.DayUtil;
import com.example.personalfinancialrecords.util.Format;
import com.example.personalfinancialrecords.util.KipHelper;
import com.example.personalfinancialrecords.util.Notifier;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private AppDatabase db;
    private TextView tvRemaining, tvSpent, tvAllowance, tvKip, tvKuliahHint;
    private MaterialButton btnKuliah;
    private LinearLayout budgetContainer, quickContainer;
    private View fabAdd;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = AppDatabase.get(requireContext());

        // 1. Hubungkan variabel dengan XML
        TextView tvDate = view.findViewById(R.id.tv_date);
        tvAllowance = view.findViewById(R.id.tv_allowance);
        tvKip = view.findViewById(R.id.tv_kip_left);
        tvRemaining = view.findViewById(R.id.tv_remaining_today);
        tvSpent = view.findViewById(R.id.tv_spent_today);
        budgetContainer = view.findViewById(R.id.budget_container);
        quickContainer = view.findViewById(R.id.quick_container);
        fabAdd = view.findViewById(R.id.fab_add);
        btnKuliah = view.findViewById(R.id.btn_toggle_kuliah);
        tvKuliahHint = view.findViewById(R.id.tv_kuliah_hint);

        // 2. Teks tanggal
        tvDate.setText(new SimpleDateFormat("EEEE, d MMMM", new Locale("id", "ID"))
                .format(new Date()));

        // 3. Ringkasan uang saku dan KIP (refresh kalau transaksi, semester, atau catatan hari berubah)
        db.transactionDao().getAllWithCategory()
                .observe(getViewLifecycleOwner(), list -> refreshSummary());
        db.semesterDao().getActive()
                .observe(getViewLifecycleOwner(), s -> refreshSummary());
        db.dayOverrideDao().getAll()
                .observe(getViewLifecycleOwner(), list -> refreshSummary());

        // 4. Status anggaran semua kategori
        db.budgetDao().getBudgetItems()
                .observe(getViewLifecycleOwner(), list -> refreshBudgets());
        db.transactionDao().getAllWithCategory()
                .observe(getViewLifecycleOwner(), list -> refreshBudgets());

        // 5. Lima transaksi terakhir: ketuk = ubah, tahan = hapus
        RecyclerView rvRecent = view.findViewById(R.id.rv_recent);
        TransactionAdapter adapter = new TransactionAdapter();
        rvRecent.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRecent.setAdapter(adapter);
        adapter.setOnClick(item -> TransactionActions.edit(requireContext(), item));
        adapter.setOnLongClick(item -> TransactionActions.confirmDelete(this, item));
        db.transactionDao().getRecentWithCategory()
                .observe(getViewLifecycleOwner(), adapter::setItems);

        // 6. Tombol cepat (dari database, diatur di Pengaturan)
        db.quickTemplateDao().getItems()
                .observe(getViewLifecycleOwner(), this::showQuick);

        // 7. Tombol hari kuliah: tap = ganti kuliah/tidak, tahan = koreksi nominal
        btnKuliah.setOnClickListener(v -> toggleKuliah());
        btnKuliah.setOnLongClickListener(v -> {
            showAllowanceDialog();
            return true;
        });

        // 8. Tombol Catat (form lengkap)
        fabAdd.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddTransactionActivity.class)));

        // 9. Kartu tabungan
        TextView tvSavings = view.findViewById(R.id.tv_savings_total);
        db.savingsDao().getTotal().observe(getViewLifecycleOwner(), t ->
                tvSavings.setText(Format.rupiah(t == null ? 0 : t)));
        view.findViewById(R.id.card_savings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SavingsActivity.class)));
    }

    // ===== Uang saku dan KIP =====

    private String money(long v) {
        return v < 0 ? "-" + Format.rupiah(-v) : Format.rupiah(v);
    }

    private void refreshSummary() {
        AppDatabase.IO.execute(() -> {
            KipHelper.Summary r = KipHelper.load(db);
            Activity a = getActivity();
            if (a == null) return;
            a.runOnUiThread(() -> {
                if (!isAdded() || getView() == null) return;
                showSummary(r);
            });
        });
    }

    private void showSummary(KipHelper.Summary r) {
        long masuk = r.allowanceToday + r.incomeToday;   // uang saku + pemasukan hari ini
        tvAllowance.setText(Format.rupiah(masuk));
        tvSpent.setText(Format.rupiah(r.spentToday));
        tvRemaining.setText(money(masuk - r.spentToday));
        tvKip.setText(r.hasSemester ? money(r.kipRemaining()) : "-");

        int vis = r.hasSemester ? View.VISIBLE : View.GONE;
        btnKuliah.setVisibility(vis);
        tvKuliahHint.setVisibility(vis);
        btnKuliah.setText(r.allowanceToday > 0 ? "Hari ini tidak kuliah" : "Hari ini kuliah");
    }

    private void toggleKuliah() {
        AppDatabase.IO.execute(() -> {
            Semester s = db.semesterDao().getActiveSync();
            if (s == null) return;
            long today = DayUtil.financialEpochDay(System.currentTimeMillis());
            boolean scheduled = KipHelper.isScheduled(s, today);
            DayOverride o = db.dayOverrideDao().getByDaySync(today);
            long current = KipHelper.allowanceForDay(s, today, o);

            if (current > 0) {
                // Sedang dihitung kuliah -> jadikan tidak kuliah
                if (scheduled) saveOverride(today, "skip", -1);
                else db.dayOverrideDao().deleteByDay(today);
            } else {
                // Sedang tidak kuliah -> jadikan kuliah
                if (scheduled) db.dayOverrideDao().deleteByDay(today);
                else saveOverride(today, "extra", -1);
            }
        });
    }

    // Hanya dari background thread
    private void saveOverride(long day, String status, long nominal) {
        DayOverride o = new DayOverride();
        o.tanggal = day;
        o.status = status;
        o.nominal = nominal;
        db.dayOverrideDao().upsert(o);
    }

    private void showAllowanceDialog() {
        EditText et = new EditText(requireContext());
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setHint("contoh: 30000");

        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        FrameLayout box = new FrameLayout(requireContext());
        box.setPadding(pad, 8, pad, 0);
        box.addView(et);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Uang saku hari ini")
                .setMessage("Isi nominal yang sebenarnya kamu terima. Isi 0 kalau tidak dapat.")
                .setView(box)
                .setPositiveButton("Simpan", (d, w) -> {
                    long nominal;
                    try {
                        nominal = Long.parseLong(et.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        Toast.makeText(requireContext(), "Nominal tidak valid",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    final long value = nominal;
                    AppDatabase.IO.execute(() -> {
                        long today = DayUtil.financialEpochDay(System.currentTimeMillis());
                        if (value <= 0) saveOverride(today, "skip", -1);
                        else saveOverride(today, "extra", value);
                    });
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // ===== Anggaran =====

    private void refreshBudgets() {
        AppDatabase.IO.execute(() -> {
            List<BudgetHelper.Status> list = BudgetHelper.load(db);
            Activity a = getActivity();
            if (a == null) return;
            a.runOnUiThread(() -> {
                if (!isAdded() || getView() == null) return;
                showBudgets(list);
            });
        });
    }

    private void showBudgets(List<BudgetHelper.Status> list) {
        budgetContainer.removeAllViews();
        int shown = 0;
        for (BudgetHelper.Status s : list) {
            if (!s.hasLimit()) continue;
            View row = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_budget_progress, budgetContainer, false);
            BudgetHelper.bindRow(row, s);
            budgetContainer.addView(row);
            shown++;
        }
        if (shown == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText("Belum ada batas. Atur di menu Anggaran.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            budgetContainer.addView(empty);
        }
    }

    // ===== Tombol cepat =====

    private void showQuick(List<QuickItem> list) {
        quickContainer.removeAllViews();

        if (list == null || list.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("Belum ada tombol cepat. Atur di Pengaturan.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            quickContainer.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (QuickItem q : list) {
            MaterialButton b = (MaterialButton) inflater.inflate(
                    R.layout.item_quick_button, quickContainer, false);
            b.setText(q.label + " · " + Format.shortRupiah(q.amount));
            b.setOnClickListener(v -> quickAdd(q));
            quickContainer.addView(b);
        }
    }

    private void quickAdd(QuickItem q) {
        AppDatabase.IO.execute(() -> {
            Activity activity = getActivity();
            if (activity == null) return;

            long now = System.currentTimeMillis();
            TransactionEntity t = new TransactionEntity();
            t.amount = q.amount;
            t.tipe = "expense";
            t.categoryId = q.categoryId;
            t.waktu = now;
            t.catatan = "";
            t.isTreated = false;
            t.createdAt = now;
            t.updatedAt = now;
            t.id = db.transactionDao().insert(t);
            Notifier.checkBudgets(activity.getApplicationContext(), db);

            activity.runOnUiThread(() -> {
                if (!isAdded() || getView() == null) return;
                Snackbar.make(requireView(),
                                q.categoryName + " " + Format.rupiah(q.amount) + " tercatat",
                                Snackbar.LENGTH_LONG)
                        .setAnchorView(fabAdd)
                        .setAction("Batalkan", v ->
                                AppDatabase.IO.execute(() -> {
                                    db.transactionDao().delete(t);
                                    Notifier.checkBudgets(activity.getApplicationContext(), db);
                                }))
                        .show();
            });
        });
    }
}