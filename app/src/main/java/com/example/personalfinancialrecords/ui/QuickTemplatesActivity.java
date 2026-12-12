package com.example.personalfinancialrecords.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.Category;
import com.example.personalfinancialrecords.data.QuickItem;
import com.example.personalfinancialrecords.data.QuickTemplate;
import com.example.personalfinancialrecords.util.Format;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class QuickTemplatesActivity extends BaseActivity {

    private AppDatabase db;
    private RowAdapter adapter;
    private List<QuickItem> items = new ArrayList<>();
    private List<Category> cats = new ArrayList<>();
    private boolean moved = false;   // true kalau urutan berubah selama digeser

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quick);

        db = AppDatabase.get(this);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_add).setOnClickListener(v -> showDialog(null));

        adapter = new RowAdapter();
        adapter.setOnClick(row -> {
            for (QuickItem q : items) {
                if (q.id == row.id) {
                    showDialog(q);
                    return;
                }
            }
        });
        RecyclerView rv = findViewById(R.id.rv_rows);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        // Tahan lalu geser untuk mengubah urutan
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {

            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                adapter.move(viewHolder.getBindingAdapterPosition(),
                        target.getBindingAdapterPosition());
                moved = true;
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                // tidak dipakai (geser ke samping dimatikan)
            }

            // Dipanggil saat jari dilepas
            @Override
            public void clearView(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder) {
                super.clearView(recyclerView, viewHolder);
                saveOrder();
            }
        }).attachToRecyclerView(rv);

        db.categoryDao().getActiveByType("expense").observe(this, list ->
                cats = list == null ? new ArrayList<>() : list);

        db.quickTemplateDao().getItems().observe(this, list -> {
            items = list == null ? new ArrayList<>() : list;
            List<RowAdapter.Row> rows = new ArrayList<>();
            for (QuickItem q : items) {
                RowAdapter.Row r = new RowAdapter.Row();
                r.id = q.id;
                r.title = q.label;
                r.sub = q.categoryName;
                r.right = Format.rupiah(q.amount);
                rows.add(r);
            }
            adapter.setRows(rows);
        });
    }

    // ===== Urutan =====

    private void saveOrder() {
        if (!moved) return;
        moved = false;

        List<Long> ids = new ArrayList<>();
        for (RowAdapter.Row r : adapter.getRows()) ids.add(r.id);

        // Satu transaksi supaya Beranda hanya menyegarkan sekali
        AppDatabase.IO.execute(() -> db.runInTransaction(() -> {
            for (int i = 0; i < ids.size(); i++) {
                db.quickTemplateDao().setOrder(ids.get(i), i);
            }
        }));
    }

    // ===== Tambah / ubah =====

    private long parse(EditText et) {
        try {
            return Long.parseLong(et.getText().toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void showDialog(@Nullable QuickItem existing) {
        if (cats.isEmpty()) {
            Toast.makeText(this, "Belum ada kategori aktif", Toast.LENGTH_SHORT).show();
            return;
        }

        View content = LayoutInflater.from(this).inflate(R.layout.dialog_template, null, false);
        EditText etLabel = content.findViewById(R.id.et_tpl_label);
        EditText etAmount = content.findViewById(R.id.et_tpl_amount);
        ChipGroup group = content.findViewById(R.id.chip_tpl_cat);

        for (Category c : cats) {
            Chip chip = new Chip(this);
            chip.setText(c.nama);
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            chip.setTag(c.id);
            group.addView(chip);
            if (existing != null && existing.categoryId == c.id) chip.setChecked(true);
        }
        if (group.getCheckedChipId() == View.NO_ID && group.getChildCount() > 0) {
            ((Chip) group.getChildAt(0)).setChecked(true);
        }
        if (existing != null) {
            etLabel.setText(existing.label);
            etAmount.setText(String.valueOf(existing.amount));
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Tombol baru" : "Ubah tombol")
                .setView(content)
                .setPositiveButton("Simpan", null)   // diatur manual agar tidak menutup saat salah isi
                .setNegativeButton("Batal", null);

        if (existing != null) {
            builder.setNeutralButton("Hapus", (d, w) -> delete(existing));
        }

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String label = etLabel.getText().toString().trim();
            long amount = parse(etAmount);

            if (label.isEmpty()) {
                etLabel.setError("Isi nama tombol");
                return;
            }
            if (amount <= 0) {
                etAmount.setError("Isi nominal lebih dari 0");
                return;
            }
            int checked = group.getCheckedChipId();
            Chip chip = checked == View.NO_ID ? null : group.findViewById(checked);
            if (chip == null) {
                Toast.makeText(this, "Pilih kategori dulu", Toast.LENGTH_SHORT).show();
                return;
            }
            long categoryId = (Long) chip.getTag();

            AppDatabase.IO.execute(() -> {
                QuickTemplate q = new QuickTemplate();
                q.categoryId = categoryId;
                q.label = label;
                q.amount = amount;
                if (existing == null) {
                    q.urutan = db.quickTemplateDao().maxUrutanSync() + 1;   // paling belakang
                    db.quickTemplateDao().insert(q);
                } else {
                    q.id = existing.id;
                    q.urutan = existing.urutan;
                    db.quickTemplateDao().update(q);
                }
                runOnUiThread(() -> {
                    Toast.makeText(this, "Tombol tersimpan", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                });
            });
        });
    }

    private void delete(QuickItem item) {
        QuickTemplate q = new QuickTemplate();
        q.id = item.id;
        q.categoryId = item.categoryId;
        q.label = item.label;
        q.amount = item.amount;
        q.urutan = item.urutan;

        AppDatabase.IO.execute(() -> db.quickTemplateDao().delete(q));
        Snackbar.make(findViewById(android.R.id.content), "Tombol dihapus", Snackbar.LENGTH_LONG)
                .setAction("Batalkan", v ->
                        AppDatabase.IO.execute(() -> db.quickTemplateDao().insert(q)))
                .show();
    }
}