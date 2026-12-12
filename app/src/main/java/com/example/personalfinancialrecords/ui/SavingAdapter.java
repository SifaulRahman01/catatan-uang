package com.example.personalfinancialrecords.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.SavingEntry;
import com.example.personalfinancialrecords.util.Format;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SavingAdapter extends RecyclerView.Adapter<SavingAdapter.VH> {

    public interface OnItem {
        void run(SavingEntry entry);
    }

    private List<SavingEntry> items = new ArrayList<>();
    private OnItem onLongClick;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("d MMM yyyy, HH.mm", new Locale("id", "ID"));

    public void setOnLongClick(OnItem listener) {
        this.onLongClick = listener;
    }

    public void setItems(List<SavingEntry> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_saving, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        SavingEntry e = items.get(position);
        boolean deposit = e.amount >= 0;

        h.tvTitle.setText(deposit ? "Menabung" : "Diambil");

        String waktu = dateFormat.format(new Date(e.waktu));
        boolean adaCatatan = e.catatan != null && !e.catatan.isEmpty();
        h.tvSub.setText(adaCatatan ? waktu + " · " + e.catatan : waktu);

        long abs = Math.abs(e.amount);
        h.tvAmount.setText((deposit ? "+" : "-") + Format.rupiah(abs));
        h.tvAmount.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                deposit ? R.color.income : R.color.expense));

        h.itemView.setOnLongClickListener(v -> {
            if (onLongClick != null) onLongClick.run(e);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSub, tvAmount;

        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_sav_title);
            tvSub = itemView.findViewById(R.id.tv_sav_sub);
            tvAmount = itemView.findViewById(R.id.tv_sav_amount);
        }
    }
}