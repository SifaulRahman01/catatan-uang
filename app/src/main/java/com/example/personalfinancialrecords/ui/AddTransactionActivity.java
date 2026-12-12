package com.example.personalfinancialrecords.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.Category;
import com.example.personalfinancialrecords.data.TransactionEntity;
import com.example.personalfinancialrecords.util.Notifier;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AddTransactionActivity extends BaseActivity {

    /** Kalau diisi id transaksi, form berjalan dalam mode ubah. */
    public static final String EXTRA_ID = "transaction_id";

    private EditText etAmount;
    private TextInputEditText etNote, etDatetime;
    private ChipGroup chipCategories;
    private MaterialButtonToggleGroup toggleType;
    private MaterialSwitch switchTreated;
    private View cardTreated;
    private TextView tvTitle;
    private MaterialButton btnSave, btnDelete;

    private AppDatabase db;

    private long editId = -1;                 // -1 = transaksi baru
    private TransactionEntity editing;        // terisi setelah data lama selesai dimuat
    private long selectedTime;                // waktu transaksi
    private boolean timeChanged = false;      // apakah pengguna memilih waktu sendiri

    private String currentTipe = "expense";   // jenis yang sedang dipilih
    private long wantedCategory = -1;         // kategori yang harus dipilih saat daftar dimuat
    private LiveData<List<Category>> categoryLive;
    private final Observer<List<Category>> categoryObserver = this::showCategories;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd MMM yyyy, HH.mm", new Locale("id", "ID"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        // 1. Hubungkan variabel dengan komponen di XML
        etAmount = findViewById(R.id.et_amount);
        etNote = findViewById(R.id.et_note);
        etDatetime = findViewById(R.id.et_datetime);
        chipCategories = findViewById(R.id.chip_categories);
        toggleType = findViewById(R.id.toggle_type);
        switchTreated = findViewById(R.id.switch_treated);
        cardTreated = findViewById(R.id.card_treated);
        tvTitle = findViewById(R.id.tv_title);
        btnSave = findViewById(R.id.btn_save);
        btnDelete = findViewById(R.id.btn_delete);

        db = AppDatabase.get(this);

        // 2. Waktu awal = sekarang
        selectedTime = System.currentTimeMillis();
        showTime();
        etDatetime.setOnClickListener(v -> pickDate());

        // 3. Ganti jenis: pengeluaran atau pemasukan
        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            boolean income = checkedId == R.id.btn_income;
            String tipe = income ? "income" : "expense";
            if (!tipe.equals(currentTipe)) loadCategories(tipe);
            // "Dibayari teman" hanya berlaku untuk pengeluaran
            cardTreated.setVisibility(income ? View.GONE : View.VISIBLE);
            if (income) switchTreated.setChecked(false);
        });

        // 4. Kategori (awalnya pengeluaran)
        loadCategories("expense");

        // 5. Mode ubah?
        editId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (editId >= 0) {
            tvTitle.setText("Ubah transaksi");
            btnSave.setText("Simpan perubahan");
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> confirmDelete());
            loadForEdit();
        }

        // 6. Tombol simpan
        btnSave.setOnClickListener(v -> saveTransaction());
    }

    // ===== Memuat data =====

    private void loadForEdit() {
        AppDatabase.IO.execute(() -> {
            TransactionEntity t = db.transactionDao().getByIdSync(editId);
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (t == null) {
                    Toast.makeText(this, "Transaksi tidak ditemukan", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                editing = t;
                etAmount.setText(String.valueOf(t.amount));
                etNote.setText(t.catatan == null ? "" : t.catatan);
                switchTreated.setChecked(t.isTreated);
                selectedTime = t.waktu;
                showTime();

                wantedCategory = t.categoryId;
                if ("income".equals(t.tipe)) {
                    // Memicu pemuatan kategori pemasukan, lalu wantedCategory dipilih di sana
                    toggleType.check(R.id.btn_income);
                } else if (selectCategory(t.categoryId)) {
                    wantedCategory = -1;
                }
            });
        });
    }

    private void loadCategories(String tipe) {
        if (categoryLive != null) categoryLive.removeObserver(categoryObserver);
        currentTipe = tipe;
        categoryLive = db.categoryDao().getActiveByType(tipe);
        categoryLive.observe(this, categoryObserver);
    }

    private void showCategories(List<Category> list) {
        long keep = checkedCategoryId();   // pertahankan pilihan kalau daftar dimuat ulang
        chipCategories.removeAllViews();
        for (Category c : list) {
            Chip chip = new Chip(this);
            chip.setText(c.nama);
            chip.setCheckable(true);
            chip.setId(View.generateViewId());
            chip.setTag(c.id);              // simpan id kategori di chip
            chipCategories.addView(chip);
        }

        long target = wantedCategory != -1 ? wantedCategory : keep;
        wantedCategory = -1;
        boolean found = target != -1 && selectCategory(target);
        if (!found && chipCategories.getChildCount() > 0) {
            ((Chip) chipCategories.getChildAt(0)).setChecked(true);
        }
    }

    /** Id kategori yang sedang dipilih, atau -1. */
    private long checkedCategoryId() {
        int id = chipCategories.getCheckedChipId();
        if (id == View.NO_ID) return -1;
        Chip chip = chipCategories.findViewById(id);
        return chip == null ? -1 : (Long) chip.getTag();
    }

    /** Memilih chip dengan id kategori tertentu. Mengembalikan true kalau ketemu. */
    private boolean selectCategory(long categoryId) {
        for (int i = 0; i < chipCategories.getChildCount(); i++) {
            Chip chip = (Chip) chipCategories.getChildAt(i);
            if (chip.getTag() != null && (Long) chip.getTag() == categoryId) {
                chip.setChecked(true);
                return true;
            }
        }
        return false;
    }

    // ===== Tanggal dan jam =====

    private void showTime() {
        etDatetime.setText(dateFormat.format(new Date(selectedTime)));
    }

    private void pickDate() {
        // MaterialDatePicker memakai tengah malam UTC
        long selection = LocalDateTime
                .ofInstant(Instant.ofEpochMilli(selectedTime), ZoneId.systemDefault())
                .toLocalDate()
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli();

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Tanggal transaksi")
                .setSelection(selection)
                .build();
        picker.addOnPositiveButtonClickListener(millis -> {
            LocalDate date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate();
            pickTime(date);
        });
        picker.show(getSupportFragmentManager(), "date");
    }

    private void pickTime(LocalDate date) {
        LocalDateTime cur = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(selectedTime), ZoneId.systemDefault());

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(cur.getHour())
                .setMinute(cur.getMinute())
                .setTitleText("Jam transaksi")
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            long ms = date.atTime(picker.getHour(), picker.getMinute())
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli();
            if (ms > System.currentTimeMillis()) {
                Toast.makeText(this, "Waktu tidak boleh di masa depan",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            selectedTime = ms;
            timeChanged = true;
            showTime();
        });
        picker.show(getSupportFragmentManager(), "time");
    }

    // ===== Simpan =====

    private void saveTransaction() {
        // Validasi nominal
        String raw = etAmount.getText().toString().trim();
        if (raw.isEmpty()) {
            etAmount.setError("Isi nominal dulu");
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(raw);
        } catch (NumberFormatException e) {
            etAmount.setError("Nominal tidak valid");
            return;
        }
        if (amount <= 0) {
            etAmount.setError("Nominal harus lebih dari 0");
            return;
        }

        // Validasi kategori
        long categoryId = checkedCategoryId();
        if (categoryId == -1) {
            Toast.makeText(this, "Pilih kategori dulu", Toast.LENGTH_SHORT).show();
            return;
        }

        // Mode ubah tapi data lama belum selesai dimuat
        if (editId >= 0 && editing == null) {
            Toast.makeText(this, "Data masih dimuat, coba lagi", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean income = toggleType.getCheckedButtonId() == R.id.btn_income;
        long now = System.currentTimeMillis();
        final boolean isEdit = editing != null;
        // Transaksi baru yang waktunya tidak diubah memakai waktu saat tombol ditekan
        long waktu = (isEdit || timeChanged) ? selectedTime : now;
        String note = etNote.getText() == null ? "" : etNote.getText().toString().trim();

        final TransactionEntity t;
        if (isEdit) {
            t = editing;
        } else {
            t = new TransactionEntity();
            t.createdAt = now;
        }
        t.tipe = income ? "income" : "expense";
        t.amount = amount;
        t.categoryId = categoryId;
        t.waktu = waktu;
        t.catatan = note;
        t.isTreated = !income && switchTreated.isChecked();
        t.updatedAt = now;

        btnSave.setEnabled(false);   // cegah tap dobel

        // Room dilarang di main thread
        AppDatabase.IO.execute(() -> {
            if (isEdit) {
                db.transactionDao().update(t);
            } else {
                db.transactionDao().insert(t);
            }
            Notifier.checkBudgets(getApplicationContext(), db);
            runOnUiThread(() -> {
                Toast.makeText(this, isEdit ? "Perubahan tersimpan" : "Tersimpan",
                        Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    // ===== Hapus (mode ubah) =====

    private void confirmDelete() {
        final TransactionEntity t = editing;
        if (t == null) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle("Hapus transaksi?")
                .setMessage("Transaksi ini akan dihapus permanen.")
                .setPositiveButton("Hapus", (d, w) ->
                        AppDatabase.IO.execute(() -> {
                            db.transactionDao().delete(t);
                            Notifier.checkBudgets(getApplicationContext(), db);
                            runOnUiThread(() -> {
                                Toast.makeText(this, "Transaksi dihapus",
                                        Toast.LENGTH_SHORT).show();
                                finish();
                            });
                        }))
                .setNegativeButton("Batal", null)
                .show();
    }
}