package com.example.personalfinancialrecords.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.Category;
import com.example.personalfinancialrecords.data.TransactionItem;
import com.example.personalfinancialrecords.util.DayUtil;
import com.example.personalfinancialrecords.util.Format;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistoryFragment extends Fragment {

    private static final DateTimeFormatter MONTH_FMT =
            DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("id", "ID"));

    private TransactionAdapter adapter;
    private TextView tvMonth, tvSummary, tvEmpty;
    private View btnNext;
    private ChipGroup chipFilter;

    private YearMonth month;                       // bulan yang sedang dilihat
    private String categoryFilter = null;          // null = semua kategori
    private List<TransactionItem> all = new ArrayList<>();
    private boolean building = false;              // true saat chip sedang dibuat ulang

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        AppDatabase db = AppDatabase.get(requireContext());

        // 1. Hubungkan variabel dengan XML
        RecyclerView rv = view.findViewById(R.id.rv_history);
        tvEmpty = view.findViewById(R.id.tv_empty);
        tvMonth = view.findViewById(R.id.tv_month);
        tvSummary = view.findViewById(R.id.tv_summary);
        chipFilter = view.findViewById(R.id.chip_filter);
        btnNext = view.findViewById(R.id.btn_next_month);
        View btnPrev = view.findViewById(R.id.btn_prev_month);

        // 2. Bulan awal = bulan hari keuangan sekarang
        month = currentMonth();

        // 3. Daftar transaksi: ketuk = ubah, tahan = hapus
        adapter = new TransactionAdapter();
        adapter.setOnClick(item -> TransactionActions.edit(requireContext(), item));
        adapter.setOnLongClick(item -> TransactionActions.confirmDelete(this, item));
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        // 4. Pindah bulan
        btnPrev.setOnClickListener(v -> {
            month = month.minusMonths(1);
            applyFilter();
        });
        btnNext.setOnClickListener(v -> {
            if (month.isBefore(currentMonth())) {
                month = month.plusMonths(1);
                applyFilter();
            }
        });

        // 5. Pilih kategori
        chipFilter.setOnCheckedStateChangeListener((group, ids) -> {
            if (building || ids.isEmpty()) return;
            Chip chip = group.findViewById(ids.get(0));
            if (chip == null) return;
            Object tag = chip.getTag();
            categoryFilter = tag == null ? null : (String) tag;
            applyFilter();
        });

        // 6. Chip kategori mengikuti data kategori
        db.categoryDao().getActive().observe(getViewLifecycleOwner(), this::buildChips);

        // 7. Semua transaksi (otomatis diperbarui saat ada ubah, hapus, atau tambah)
        db.transactionDao().getAllWithCategory()
                .observe(getViewLifecycleOwner(), list -> {
                    all = list == null ? new ArrayList<>() : list;
                    applyFilter();
                });

        // 8. Tombol Catat
        view.findViewById(R.id.fab_add).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddTransactionActivity.class)));

        // 9. Tombol grafik: membuka bulan yang sedang dilihat
        view.findViewById(R.id.btn_chart).setOnClickListener(v -> {
            Intent i = new Intent(requireContext(), ChartActivity.class);
            i.putExtra(ChartActivity.EXTRA_MONTH, month.toString());
            startActivity(i);
        });
    }

    // ===== Bulan =====

    private YearMonth currentMonth() {
        long day = DayUtil.financialEpochDay(System.currentTimeMillis());
        return YearMonth.from(LocalDate.ofEpochDay(day));
    }

    /** Rentang waktu {awal, akhir} dari bulan yang dipilih, mengikuti hari keuangan jam 03.00. */
    private long[] monthRange() {
        long mid = month.atDay(15).atTime(12, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
        return DayUtil.range("monthly", mid);
    }

    // ===== Chip kategori =====

    private void buildChips(List<Category> categories) {
        building = true;
        chipFilter.removeAllViews();

        boolean found = false;
        Chip chipAll = newChip("Semua", null);
        chipFilter.addView(chipAll);

        for (Category c : categories) {
            Chip chip = newChip(c.nama, c.nama);
            chipFilter.addView(chip);
            if (c.nama.equals(categoryFilter)) {
                chip.setChecked(true);
                found = true;
            }
        }

        // Kategori yang dipilih sudah tidak ada -> kembali ke Semua
        if (!found) {
            categoryFilter = null;
            chipAll.setChecked(true);
        }
        building = false;
        applyFilter();
    }

    private Chip newChip(String label, @Nullable String tag) {
        Chip chip = new Chip(requireContext());
        chip.setText(label);
        chip.setCheckable(true);
        chip.setId(View.generateViewId());
        chip.setTag(tag);   // null = chip "Semua"
        return chip;
    }

    // ===== Menyaring dan menampilkan =====

    private void applyFilter() {
        if (getView() == null) return;

        long[] r = monthRange();
        List<TransactionItem> out = new ArrayList<>();
        long total = 0;
        long income = 0;

        for (TransactionItem t : all) {
            if (t.waktu < r[0] || t.waktu >= r[1]) continue;
            if (categoryFilter != null && !categoryFilter.equals(t.categoryName)) continue;
            out.add(t);
            // Pengeluaran yang dibayari teman tidak dihitung
            if ("expense".equals(t.tipe) && !t.isTreated) total += t.amount;
            if ("income".equals(t.tipe)) income += t.amount;
        }

        adapter.setItems(out);

        tvMonth.setText(month.format(MONTH_FMT));
        btnNext.setEnabled(month.isBefore(currentMonth()));
        tvSummary.setText("Keluar " + Format.rupiah(total)
                + " · Masuk " + Format.rupiah(income)
                + " · " + out.size() + " transaksi");

        if (out.isEmpty()) {
            tvEmpty.setText(all.isEmpty()
                    ? "Belum ada transaksi.\nKetuk Catat untuk mulai."
                    : "Tidak ada transaksi pada filter ini.");
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }
}