package com.example.personalfinancialrecords.ui;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.TransactionItem;
import com.example.personalfinancialrecords.util.Format;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.VH> {

    public interface OnItem {
        void run(TransactionItem item);
    }

    private List<TransactionItem> items = new ArrayList<>();
    private OnItem onClick;
    private OnItem onLongClick;
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("dd MMM, HH.mm", new Locale("id", "ID"));

    public void setOnClick(OnItem listener) {
        this.onClick = listener;
    }

    public void setOnLongClick(OnItem listener) {
        this.onLongClick = listener;
    }

    public void setItems(List<TransactionItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        TransactionItem t = items.get(position);

        h.tvCategory.setText(t.categoryName);

        String waktu = dateFormat.format(new Date(t.waktu));
        boolean adaCatatan = t.catatan != null && !t.catatan.isEmpty();
        h.tvNote.setText(adaCatatan ? waktu + " · " + t.catatan : waktu);

        boolean income = "income".equals(t.tipe);
        h.tvAmount.setText((income ? "+" : "-") + Format.rupiah(t.amount));
        h.tvAmount.setTextColor(ContextCompat.getColor(
                h.itemView.getContext(),
                income ? R.color.income : R.color.expense));

        h.tvTreated.setVisibility(t.isTreated ? View.VISIBLE : View.GONE);

        try {
            h.imgCategory.setColorFilter(Color.parseColor(t.categoryColor));
        } catch (Exception e) {
            // warna tidak valid, biarkan warna bawaan
        }

        if (onClick != null) {
            h.itemView.setOnClickListener(v -> onClick.run(t));
        } else {
            h.itemView.setOnClickListener(null);
            h.itemView.setClickable(false);
        }
        if (onLongClick != null) {
            h.itemView.setOnLongClickListener(v -> {
                onLongClick.run(t);
                return true;
            });
        } else {
            h.itemView.setOnLongClickListener(null);
            h.itemView.setLongClickable(false);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvCategory, tvNote, tvAmount, tvTreated;
        ImageView imgCategory;

        VH(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tv_category);
            tvNote = itemView.findViewById(R.id.tv_note);
            tvAmount = itemView.findViewById(R.id.tv_amount);
            tvTreated = itemView.findViewById(R.id.tv_treated);
            imgCategory = itemView.findViewById(R.id.img_category);
        }
    }
}