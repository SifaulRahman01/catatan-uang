package com.example.personalfinancialrecords.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;

import java.util.ArrayList;
import java.util.List;

/** Daftar baris generik: titik warna, judul, keterangan, dan teks di kanan. */
public class RowAdapter extends RecyclerView.Adapter<RowAdapter.VH> {

    public static class Row {
        public long id;
        public String title;
        public String sub;     // boleh kosong
        public String right;   // boleh kosong
        public String color;   // contoh "#E53935", null = tanpa titik
        public boolean dim;    // true = tampil pudar (diarsipkan)
    }

    public interface OnRow {
        void run(Row row);
    }

    private List<Row> rows = new ArrayList<>();
    private OnRow onClick;

    public void setOnClick(OnRow listener) {
        this.onClick = listener;
    }

    public void setRows(List<Row> newRows) {
        this.rows = new ArrayList<>(newRows);   // salinan, supaya aman diubah urutannya
        notifyDataSetChanged();
    }

    /** Daftar baris sesuai urutan yang sedang tampil. */
    public List<Row> getRows() {
        return rows;
    }

    /** Memindahkan baris (dipakai saat digeser). */
    public void move(int from, int to) {
        if (from < 0 || to < 0 || from >= rows.size() || to >= rows.size()) return;
        Row r = rows.remove(from);
        rows.add(to, r);
        notifyItemMoved(from, to);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_row, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Row r = rows.get(position);

        h.tvTitle.setText(r.title);

        boolean hasSub = r.sub != null && !r.sub.isEmpty();
        h.tvSub.setText(hasSub ? r.sub : "");
        h.tvSub.setVisibility(hasSub ? View.VISIBLE : View.GONE);

        boolean hasRight = r.right != null && !r.right.isEmpty();
        h.tvRight.setText(hasRight ? r.right : "");
        h.tvRight.setVisibility(hasRight ? View.VISIBLE : View.GONE);

        if (r.color != null) {
            try {
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(Color.parseColor(r.color));
                h.dot.setBackground(g);
                h.dot.setVisibility(View.VISIBLE);
            } catch (IllegalArgumentException e) {
                h.dot.setVisibility(View.GONE);
            }
        } else {
            h.dot.setVisibility(View.GONE);
        }

        h.itemView.setAlpha(r.dim ? 0.5f : 1f);
        h.itemView.setOnClickListener(v -> {
            if (onClick != null) onClick.run(r);
        });
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        View dot;
        TextView tvTitle, tvSub, tvRight;

        VH(@NonNull View itemView) {
            super(itemView);
            dot = itemView.findViewById(R.id.v_dot);
            tvTitle = itemView.findViewById(R.id.tv_row_title);
            tvSub = itemView.findViewById(R.id.tv_row_sub);
            tvRight = itemView.findViewById(R.id.tv_row_right);
        }
    }
}