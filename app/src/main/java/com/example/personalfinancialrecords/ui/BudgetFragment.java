package com.example.personalfinancialrecords.ui;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.Budget;
import com.example.personalfinancialrecords.util.BudgetHelper;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

public class BudgetFragment extends Fragment {

    private AppDatabase db;
    private BudgetAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_budget, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = AppDatabase.get(requireContext());

        RecyclerView rv = view.findViewById(R.id.rv_budget);
        adapter = new BudgetAdapter(this::showEditDialog);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        // Dua pemicu: batas berubah, atau ada transaksi baru/berubah
        db.budgetDao().getBudgetItems()
                .observe(getViewLifecycleOwner(), list -> refresh());
        db.transactionDao().getAllWithCategory()
                .observe(getViewLifecycleOwner(), list -> refresh());
    }

    private void refresh() {
        AppDatabase.IO.execute(() -> {
            List<BudgetHelper.Status> list = BudgetHelper.load(db);
            Activity a = getActivity();
            if (a == null) return;
            a.runOnUiThread(() -> {
                if (!isAdded() || getView() == null) return;
                adapter.setItems(list);
            });
        });
    }

    private void showEditDialog(BudgetHelper.Status status) {
        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_budget, null, false);
        MaterialButtonToggleGroup toggle = content.findViewById(R.id.toggle_period);
        EditText etLimit = content.findViewById(R.id.et_limit);

        // Isi nilai yang sudah ada
        if (status.hasLimit()) {
            etLimit.setText(String.valueOf(status.item.batas));
            if ("weekly".equals(status.item.periode)) {
                toggle.check(R.id.btn_weekly);
            } else if ("monthly".equals(status.item.periode)) {
                toggle.check(R.id.btn_monthly);
            } else {
                toggle.check(R.id.btn_daily);
            }
        } else {
            toggle.check(R.id.btn_daily);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Batas " + status.item.categoryName)
                .setView(content)
                .setPositiveButton("Simpan", null)   // diatur manual di bawah
                .setNegativeButton("Batal", null);

        if (status.hasLimit()) {
            builder.setNeutralButton("Hapus batas", (d, w) ->
                    AppDatabase.IO.execute(() ->
                            db.budgetDao().deleteByCategory(status.item.categoryId)));
        }

        AlertDialog dialog = builder.create();
        dialog.show();

        // Diatur manual supaya dialog tidak tertutup kalau isiannya salah
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String raw = etLimit.getText().toString().trim();
            long batas;
            try {
                batas = Long.parseLong(raw);
            } catch (NumberFormatException e) {
                etLimit.setError("Isi batas dulu");
                return;
            }
            if (batas <= 0) {
                etLimit.setError("Batas harus lebih dari 0");
                return;
            }

            int checked = toggle.getCheckedButtonId();
            String periode = "daily";
            if (checked == R.id.btn_weekly) periode = "weekly";
            else if (checked == R.id.btn_monthly) periode = "monthly";

            Budget b = new Budget();
            b.categoryId = status.item.categoryId;
            b.periode = periode;
            b.batas = batas;
            b.isActive = true;

            AppDatabase.IO.execute(() -> db.budgetDao().upsert(b));
            Toast.makeText(requireContext(), "Batas tersimpan", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
    }
}