package com.example.personalfinancialrecords.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.util.BudgetHelper;

import java.util.ArrayList;
import java.util.List;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.VH> {

    public interface OnItemClick {
        void onClick(BudgetHelper.Status status);
    }

    private List<BudgetHelper.Status> items = new ArrayList<>();
    private final OnItemClick listener;

    public BudgetAdapter(OnItemClick listener) {
        this.listener = listener;
    }

    public void setItems(List<BudgetHelper.Status> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_budget_progress, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        BudgetHelper.Status s = items.get(position);
        BudgetHelper.bindRow(h.itemView, s);
        h.itemView.setOnClickListener(v -> listener.onClick(s));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        VH(@NonNull View itemView) {
            super(itemView);
        }
    }
}