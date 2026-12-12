package com.example.personalfinancialrecords.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.Category;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public class CategoriesActivity extends BaseActivity {

    private static final String[] PALETTE = {
            "#E53935", "#D81B60", "#8E24AA", "#5E35B1", "#1E88E5",
            "#00ACC1", "#43A047", "#FB8C00", "#6D4C41", "#757575"};

    private AppDatabase db;
    private RowAdapter adapter;
    private List<Category> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        db = AppDatabase.get(this);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_add).setOnClickListener(v -> showDialog(null));

        adapter = new RowAdapter();
        adapter.setOnClick(row -> {
            for (Category c : items) {
                if (c.id == row.id) {
                    showDialog(c);
                    return;
                }
            }
        });
        RecyclerView rv = findViewById(R.id.rv_rows);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        db.categoryDao().getAllLive().observe(this, list -> {
            items = list == null ? new ArrayList<>() : list;
            List<RowAdapter.Row> rows = new ArrayList<>();
            for (Category c : items) {
                RowAdapter.Row r = new RowAdapter.Row();
                r.id = c.id;
                r.title = c.nama;
                r.sub = c.isArchived ? "Diarsipkan"
                        : ("income".equals(c.tipe) ? "Pemasukan" : "");
                r.color = c.warna;
                r.dim = c.isArchived;
                rows.add(r);
            }
            adapter.setRows(rows);
        });
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    // Menggambar deretan lingkaran warna; yang terpilih diberi garis tepi
    private void buildSwatches(LinearLayout box, String[] selected) {
        box.removeAllViews();
        for (String hex : PALETTE) {
            View v = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(40));
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));

            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.parseColor(hex));
            if (hex.equalsIgnoreCase(selected[0])) {
                g.setStroke(dp(3), ContextCompat.getColor(this, R.color.text_primary));
            }
            v.setBackground(g);
            v.setOnClickListener(x -> {
                selected[0] = hex;
                buildSwatches(box, selected);
            });
            box.addView(v, lp);
        }
    }

    private void showDialog(@Nullable Category existing) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_category, null, false);
        EditText etName = content.findViewById(R.id.et_cat_name);
        LinearLayout box = content.findViewById(R.id.swatches);

        final String[] color = {
                existing != null && existing.warna != null ? existing.warna : PALETTE[0]};
        if (existing != null) etName.setText(existing.nama);
        buildSwatches(box, color);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Kategori baru" : "Ubah kategori")
                .setView(content)
                .setPositiveButton("Simpan", null)   // diatur manual agar tidak menutup saat salah isi
                .setNegativeButton("Batal", null);

        if (existing != null) {
            final long id = existing.id;
            builder.setNeutralButton(existing.isArchived ? "Pulihkan" : "Arsipkan",
                    (d, w) -> toggleArchive(id));
        }

        AlertDialog dialog = builder.create();
        dialog.show();

        final long editId = existing == null ? 0 : existing.id;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("Isi nama kategori");
                return;
            }
            String hex = color[0];

            AppDatabase.IO.execute(() -> {
                if (db.categoryDao().countByNameExcept(name, editId) > 0) {
                    runOnUiThread(() -> etName.setError("Nama sudah dipakai"));
                    return;
                }
                if (editId == 0) {
                    Category c = new Category();
                    c.nama = name;
                    c.warna = hex;
                    c.tipe = "expense";
                    c.isDefault = false;
                    c.isArchived = false;
                    db.categoryDao().insert(c);
                } else {
                    Category c = db.categoryDao().getByIdSync(editId);
                    if (c == null) return;
                    c.nama = name;
                    c.warna = hex;
                    db.categoryDao().update(c);
                }
                runOnUiThread(() -> {
                    Toast.makeText(this, "Kategori tersimpan", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                });
            });
        });
    }

    private void toggleArchive(long id) {
        AppDatabase.IO.execute(() -> {
            Category c = db.categoryDao().getByIdSync(id);
            if (c == null) return;

            boolean archive = !c.isArchived;
            if (archive && db.categoryDao().countActiveByType(c.tipe) <= 1) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Minimal satu kategori harus tetap aktif", Toast.LENGTH_SHORT).show());
                return;
            }
            db.categoryDao().setArchived(id, archive);
            runOnUiThread(() -> Toast.makeText(this,
                    archive ? "Diarsipkan. Transaksi lamanya tetap tersimpan."
                            : "Kategori dipulihkan",
                    Toast.LENGTH_SHORT).show());
        });
    }
}