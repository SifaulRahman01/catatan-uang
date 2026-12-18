package com.example.personalfinancialrecords.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.personalfinancialrecords.util.MoneyInput;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.Semester;
import com.example.personalfinancialrecords.util.BackupHelper;
import com.example.personalfinancialrecords.util.Format;
import com.example.personalfinancialrecords.util.Reminders;
import com.google.android.material.chip.Chip;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Locale;

public class SettingsFragment extends Fragment {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("d MMM yyyy", new Locale("id", "ID"));

    private AppDatabase db;
    private TextInputEditText etName, etStart, etEnd, etKip, etAllowance;
    private TextView tvInfo, tvBackupStatus;
    private final Chip[] dayChips = new Chip[7];

    // Tanggal disimpan sebagai epoch day; -1 = belum diisi
    private long startDay = -1;
    private long endDay = -1;
    private long existingId = 0;   // 0 = belum ada semester tersimpan
    private boolean loaded = false;

    // Pemilih file bawaan Android (tidak butuh izin). Harus dibuat sebelum fragment tampil.
    private final ActivityResultLauncher<String> exportLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.CreateDocument("application/json"),
                    uri -> {
                        if (uri != null) doExport(uri);
                    });

    private final ActivityResultLauncher<String[]> importLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    uri -> {
                        if (uri != null) doImport(uri);
                    });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = AppDatabase.get(requireContext());

        etName = view.findViewById(R.id.et_sem_name);
        etStart = view.findViewById(R.id.et_sem_start);
        etEnd = view.findViewById(R.id.et_sem_end);
        etKip = view.findViewById(R.id.et_sem_kip);
        etAllowance = view.findViewById(R.id.et_sem_allowance);
        MoneyInput.attach(etKip);
        MoneyInput.attach(etAllowance);
        tvInfo = view.findViewById(R.id.tv_sem_info);
        tvBackupStatus = view.findViewById(R.id.tv_backup_status);

        int[] chipIds = {R.id.chip_d1, R.id.chip_d2, R.id.chip_d3, R.id.chip_d4,
                R.id.chip_d5, R.id.chip_d6, R.id.chip_d7};
        for (int i = 0; i < 7; i++) {
            dayChips[i] = view.findViewById(chipIds[i]);
        }

        // Isi form dari data tersimpan, hanya sekali (agar ketikan tidak tertimpa)
        db.semesterDao().getActive().observe(getViewLifecycleOwner(), s -> {
            if (loaded) return;
            loaded = true;
            fillForm(s);
        });

        etStart.setOnClickListener(v -> pickDate(true));
        etEnd.setOnClickListener(v -> pickDate(false));
        view.findViewById(R.id.btn_sem_save).setOnClickListener(v -> save());

        // Cadangan
        view.findViewById(R.id.btn_backup_export).setOnClickListener(v -> {
            String name = "catatan-uang-"
                    + new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date())
                    + ".json";
            exportLauncher.launch(name);
        });
        view.findViewById(R.id.btn_backup_import).setOnClickListener(v -> confirmImport());

        // Notifikasi dan pengingat
        NotifSettingsSection.bind(view, getChildFragmentManager());

        // Keamanan: PIN dan sidik jari
        SecuritySettingsSection.bind(view, requireActivity());
        ScreenPrivacySection.bind(view, requireActivity());

        // Kategori dan tombol cepat
        view.findViewById(R.id.btn_manage_categories).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CategoriesActivity.class)));
        view.findViewById(R.id.btn_manage_quick).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), QuickTemplatesActivity.class)));
    }

    // ===== Form semester =====

    private void fillForm(@Nullable Semester s) {
        if (s == null) {
            existingId = 0;
            return;
        }
        existingId = s.id;
        etName.setText(s.nama);
        etKip.setText(String.valueOf(s.kipTotal));
        etAllowance.setText(String.valueOf(s.allowancePerDay));
        startDay = s.tanggalMulai;
        endDay = s.tanggalSelesai;
        for (int i = 0; i < 7; i++) {
            dayChips[i].setChecked((s.kuliahMask & (1 << i)) != 0);
        }
        showDates();
    }

    private void pickDate(boolean isStart) {
        long current = isStart ? startDay : endDay;
        long selection = current >= 0
                ? current * 86400000L
                : MaterialDatePicker.todayInUtcMilliseconds();

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(isStart ? "Tanggal mulai" : "Tanggal selesai")
                .setSelection(selection)
                .build();
        picker.addOnPositiveButtonClickListener(millis -> {
            long day = millis / 86400000L;   // millis dari picker = tengah malam UTC
            if (isStart) startDay = day; else endDay = day;
            showDates();
        });
        picker.show(getChildFragmentManager(), "date");
    }

    private void showDates() {
        if (startDay >= 0) etStart.setText(LocalDate.ofEpochDay(startDay).format(FMT));
        if (endDay >= 0) etEnd.setText(LocalDate.ofEpochDay(endDay).format(FMT));

        long kip = parse(etKip);
        if (startDay >= 0 && endDay > startDay && kip > 0) {
            long days = ChronoUnit.DAYS.between(
                    LocalDate.ofEpochDay(startDay), LocalDate.ofEpochDay(endDay)) + 1;
            long perMonth = kip * 30 / days;
            tvInfo.setText("Semester " + days + " hari. Jatah KIP sekitar "
                    + Format.rupiah(perMonth) + " per bulan.");
        } else {
            tvInfo.setText("");
        }
    }

    private long parse(TextInputEditText et) {
        return MoneyInput.value(et);
    }

    private void save() {
        String name = String.valueOf(etName.getText()).trim();
        long kip = parse(etKip);
        long allowance = parse(etAllowance);

        int mask = 0;
        for (int i = 0; i < 7; i++) {
            if (dayChips[i].isChecked()) mask |= (1 << i);
        }

        if (name.isEmpty()) { etName.setError("Isi nama semester"); return; }
        if (startDay < 0) { etStart.setError("Pilih tanggal mulai"); return; }
        if (endDay < 0) { etEnd.setError("Pilih tanggal selesai"); return; }
        if (endDay <= startDay) { etEnd.setError("Harus setelah tanggal mulai"); return; }
        if (kip <= 0) { etKip.setError("Isi total KIP"); return; }
        if (allowance <= 0) { etAllowance.setError("Isi uang saku per hari"); return; }
        if (mask == 0) {
            Toast.makeText(requireContext(), "Pilih minimal satu hari kuliah",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Semester s = new Semester();
        s.id = existingId;          // 0 = baru, selain itu menimpa yang lama
        s.nama = name;
        s.tanggalMulai = startDay;
        s.tanggalSelesai = endDay;
        s.kipTotal = kip;
        s.allowancePerDay = allowance;
        s.kuliahMask = mask;
        s.isActive = true;

        AppDatabase.IO.execute(() -> {
            long id = db.semesterDao().upsert(s);
            Activity a = getActivity();
            if (a == null) return;
            a.runOnUiThread(() -> {
                existingId = id;
                showDates();
                Toast.makeText(a, "Tersimpan", Toast.LENGTH_SHORT).show();
            });
        });
    }

    // ===== Cadangan =====

    private void doExport(Uri uri) {
        Context app = requireContext().getApplicationContext();
        AppDatabase.IO.execute(() -> {
            String message;
            try {
                String json = BackupHelper.export(db);
                // "wt" = tulis dan kosongkan dulu isi file kalau sudah ada
                try (OutputStream out = app.getContentResolver().openOutputStream(uri, "wt")) {
                    if (out == null) throw new IllegalStateException("Tidak bisa menulis file");
                    out.write(json.getBytes(StandardCharsets.UTF_8));
                }
                message = "Cadangan tersimpan";
                Reminders.markBackupDone(app);
            } catch (Exception e) {
                message = "Gagal membuat cadangan: " + e.getMessage();
            }
            showBackupResult(message, true);
        });
    }

    private void confirmImport() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Pulihkan dari cadangan?")
                .setMessage("Semua data di aplikasi ini akan DIGANTI dengan isi file cadangan. "
                        + "Catatan yang belum diekspor akan hilang.")
                .setPositiveButton("Pilih file", (d, w) ->
                        importLauncher.launch(new String[]{"*/*"}))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void doImport(Uri uri) {
        Context app = requireContext().getApplicationContext();
        AppDatabase.IO.execute(() -> {
            String message;
            try {
                String json;
                try (InputStream in = app.getContentResolver().openInputStream(uri)) {
                    if (in == null) throw new IllegalStateException("Tidak bisa membaca file");
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int n;
                    while ((n = in.read(chunk)) != -1) {
                        buffer.write(chunk, 0, n);
                    }
                    json = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
                }

                int count = BackupHelper.restore(db, json);
                message = "Data dipulihkan (" + count + " transaksi)";

                // Isi ulang form semester dengan data hasil impor
                Semester s = db.semesterDao().getActiveSync();
                Activity a = getActivity();
                if (a != null) {
                    a.runOnUiThread(() -> {
                        if (!isAdded() || getView() == null) return;
                        loaded = true;
                        fillForm(s);
                    });
                }
            } catch (JSONException e) {
                message = "File tidak valid: " + e.getMessage();
            } catch (Exception e) {
                message = "Gagal memulihkan: " + e.getMessage();
            }
            showBackupResult(message, false);
        });
    }

    private void showBackupResult(String message, boolean isExport) {
        Activity a = getActivity();
        if (a == null) return;
        a.runOnUiThread(() -> {
            Toast.makeText(a, message, Toast.LENGTH_LONG).show();
            if (isAdded() && getView() != null && tvBackupStatus != null) {
                String time = new SimpleDateFormat("d MMM yyyy, HH.mm",
                        new Locale("id", "ID")).format(new Date());
                tvBackupStatus.setText((isExport ? "Ekspor terakhir: " : "Impor terakhir: ") + time);
            }
        });
    }
}