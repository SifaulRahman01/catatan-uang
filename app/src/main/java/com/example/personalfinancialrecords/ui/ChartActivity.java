package com.example.personalfinancialrecords.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalfinancialrecords.R;
import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.TransactionItem;
import com.example.personalfinancialrecords.util.DayUtil;
import com.example.personalfinancialrecords.util.Format;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChartActivity extends BaseActivity {

    /** Bulan yang dibuka, format "2026-12". Kalau kosong, bulan ini. */
    public static final String EXTRA_MONTH = "month";

    private static final int TREND_MONTHS = 6;
    private static final String[] MONTH_SHORT = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    private static final Locale ID = new Locale("id", "ID");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy", ID);
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("d MMM", ID);

    private DonutChartView donut;
    private BarChartView barChart;
    private TrendChartView trendChart;
    private TextView tvMonth, tvInfo, tvNote, tvEmpty, tvListTitle;
    private TextView tvBarInfo, tvCompareMain, tvCompareSub, tvTrendInfo;
    private View btnNext, sectionDaily, sectionCompare, sectionTrend;
    private RowAdapter adapter;

    private YearMonth month;
    private List<TransactionItem> all = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chart);

        // 1. Hubungkan variabel dengan XML
        donut = findViewById(R.id.donut);
        barChart = findViewById(R.id.bar_chart);
        trendChart = findViewById(R.id.trend_chart);
        tvMonth = findViewById(R.id.tv_month);
        tvInfo = findViewById(R.id.tv_chart_info);
        tvNote = findViewById(R.id.tv_chart_note);
        tvEmpty = findViewById(R.id.tv_chart_empty);
        tvListTitle = findViewById(R.id.tv_chart_list_title);
        tvBarInfo = findViewById(R.id.tv_bar_info);
        tvCompareMain = findViewById(R.id.tv_compare_main);
        tvCompareSub = findViewById(R.id.tv_compare_sub);
        tvTrendInfo = findViewById(R.id.tv_trend_info);
        sectionDaily = findViewById(R.id.section_daily);
        sectionCompare = findViewById(R.id.section_compare);
        sectionTrend = findViewById(R.id.section_trend);
        btnNext = findViewById(R.id.btn_next_month);

        // 2. Bulan awal: dari Riwayat, atau bulan ini
        YearMonth parsed = null;
        String extra = getIntent().getStringExtra(EXTRA_MONTH);
        if (extra != null) {
            try {
                parsed = YearMonth.parse(extra);
            } catch (Exception ignored) {
                parsed = null;
            }
        }
        month = parsed != null ? parsed : currentMonth();

        // 3. Tombol
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_prev_month).setOnClickListener(v -> {
            month = month.minusMonths(1);
            render();
        });
        btnNext.setOnClickListener(v -> {
            if (month.isBefore(currentMonth())) {
                month = month.plusMonths(1);
                render();
            }
        });

        // 4. Daftar kategori
        adapter = new RowAdapter();
        RecyclerView rv = findViewById(R.id.rv_chart);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        // 5. Data (diperbarui otomatis kalau transaksi berubah)
        AppDatabase.get(this).transactionDao().getAllWithCategory().observe(this, list -> {
            all = list == null ? new ArrayList<>() : list;
            render();
        });
    }

    // ===== Tanggal =====

    private LocalDate today() {
        return LocalDate.ofEpochDay(DayUtil.financialEpochDay(System.currentTimeMillis()));
    }

    private YearMonth currentMonth() {
        return YearMonth.from(today());
    }

    private int parseColor(String hex) {
        try {
            return Color.parseColor(hex);
        } catch (Exception e) {
            return Color.GRAY;
        }
    }

    // ===== Menampilkan =====

    private void render() {
        YearMonth cur = currentMonth();
        boolean isCurrent = month.equals(cur);
        YearMonth prev = month.minusMonths(1);
        int daysInMonth = month.lengthOfMonth();

        // Bulan berjalan dibandingkan dengan tanggal yang sama di bulan lalu
        int cutoff = isCurrent
                ? Math.min(today().getDayOfMonth(), prev.lengthOfMonth())
                : prev.lengthOfMonth();

        Map<String, long[]> sums = new LinkedHashMap<>();   // nama -> {jumlah, banyak transaksi}
        Map<String, String> colors = new LinkedHashMap<>();
        long[] perDay = new long[daysInMonth];
        long[] trend = new long[TREND_MONTHS];   // trend[5] = bulan yang dipilih
        long total = 0;
        long treated = 0;
        long prevBase = 0;   // pengeluaran bulan lalu yang dipakai sebagai pembanding

        for (TransactionItem t : all) {
            if (!"expense".equals(t.tipe)) continue;

            // Tanggal keuangan (jam 00.00-02.59 masuk hari sebelumnya)
            LocalDate d = LocalDate.ofEpochDay(DayUtil.financialEpochDay(t.waktu));
            YearMonth ym = YearMonth.from(d);

            if (t.isTreated) {                    // dibayari teman tidak dihitung
                if (ym.equals(month)) treated += t.amount;
                continue;
            }

            // Tren 6 bulan: 0 = bulan yang dipilih, 5 = lima bulan sebelumnya
            long back = ChronoUnit.MONTHS.between(ym, month);
            if (back >= 0 && back < TREND_MONTHS) {
                trend[(int) (TREND_MONTHS - 1 - back)] += t.amount;
            }

            if (ym.equals(month)) {
                long[] s = sums.get(t.categoryName);
                if (s == null) {
                    s = new long[]{0, 0};
                    sums.put(t.categoryName, s);
                }
                s[0] += t.amount;
                s[1]++;
                total += t.amount;
                perDay[d.getDayOfMonth() - 1] += t.amount;
                colors.put(t.categoryName, t.categoryColor);
            } else if (ym.equals(prev) && d.getDayOfMonth() <= cutoff) {
                prevBase += t.amount;
            }
        }

        // ----- Donat dan daftar kategori -----
        List<Map.Entry<String, long[]>> entries = new ArrayList<>(sums.entrySet());
        entries.sort((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]));

        List<DonutChartView.Slice> slices = new ArrayList<>();
        List<RowAdapter.Row> rows = new ArrayList<>();
        int id = 0;
        for (Map.Entry<String, long[]> e : entries) {
            long value = e.getValue()[0];
            long count = e.getValue()[1];
            int color = parseColor(colors.get(e.getKey()));
            slices.add(new DonutChartView.Slice(value, color));

            long percent = Math.round(value * 100.0 / total);
            RowAdapter.Row row = new RowAdapter.Row();
            row.id = id++;
            row.title = e.getKey();
            row.sub = (percent < 1 ? "<1%" : percent + "%") + " · " + count + " transaksi";
            row.right = Format.rupiah(value);
            row.color = String.format(Locale.US, "#%06X", 0xFFFFFF & color);
            rows.add(row);
        }

        tvMonth.setText(month.format(MONTH_FMT));
        btnNext.setEnabled(month.isBefore(cur));
        donut.setData(slices, Format.rupiah(total), "pengeluaran");
        adapter.setRows(rows);

        // Bulan berjalan dibagi jumlah hari yang sudah lewat, bulan lain dibagi seluruh hari
        int divisor = isCurrent ? Math.max(1, today().getDayOfMonth()) : daysInMonth;
        long average = total / divisor;

        if (total > 0) {
            tvInfo.setText("Rata-rata " + Format.rupiah(average) + " per hari · terbesar: "
                    + entries.get(0).getKey());
            tvListTitle.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
        } else {
            tvInfo.setText("");
            tvListTitle.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        }

        if (treated > 0) {
            tvNote.setText("Dibayari teman " + Format.rupiah(treated) + " tidak dihitung.");
            tvNote.setVisibility(View.VISIBLE);
        } else {
            tvNote.setVisibility(View.GONE);
        }

        // ----- Grafik per hari -----
        if (total > 0) {
            barChart.setData(perDay, average);

            int peak = 0;
            for (int i = 1; i < perDay.length; i++) {
                if (perDay[i] > perDay[peak]) peak = i;
            }
            tvBarInfo.setText("Hari terboros: " + month.atDay(peak + 1).format(DAY_FMT)
                    + " (" + Format.rupiah(perDay[peak]) + "). Garis putus-putus = rata-rata.");
            sectionDaily.setVisibility(View.VISIBLE);
        } else {
            sectionDaily.setVisibility(View.GONE);
        }

        // ----- Perbandingan dengan bulan lalu -----
        String baseLabel = isCurrent
                ? "tanggal 1-" + cutoff + " bulan lalu"
                : "bulan lalu (" + prev.format(MONTH_FMT) + ")";

        if (total > 0 || prevBase > 0) {
            showCompare(total, prevBase, baseLabel);
            sectionCompare.setVisibility(View.VISIBLE);
        } else {
            sectionCompare.setVisibility(View.GONE);
        }

        // ----- Tren 6 bulan -----
        showTrend(trend, isCurrent);
    }

    private void showTrend(long[] trend, boolean isCurrent) {
        boolean any = false;
        for (long v : trend) {
            if (v > 0) {
                any = true;
                break;
            }
        }
        if (!any) {
            sectionTrend.setVisibility(View.GONE);
            return;
        }

        String[] labels = new String[TREND_MONTHS];
        for (int i = 0; i < TREND_MONTHS; i++) {
            YearMonth ym = month.minusMonths(TREND_MONTHS - 1 - i);
            labels[i] = MONTH_SHORT[ym.getMonthValue() - 1];
        }
        trendChart.setData(trend, labels, TREND_MONTHS - 1);

        // Rata-rata dari bulan-bulan SEBELUM bulan yang dipilih, hanya yang ada datanya
        long sum = 0;
        int count = 0;
        for (int i = 0; i < TREND_MONTHS - 1; i++) {
            if (trend[i] > 0) {
                sum += trend[i];
                count++;
            }
        }

        StringBuilder info = new StringBuilder();
        if (count > 0) {
            info.append("Rata-rata ").append(count).append(" bulan sebelumnya: ")
                    .append(Format.rupiah(sum / count)).append(" per bulan.");
        } else {
            info.append("Belum ada bulan sebelumnya sebagai pembanding.");
        }
        if (isCurrent) {
            info.append(" Bulan ini belum selesai, jadi batangnya masih bisa naik.");
        }
        tvTrendInfo.setText(info.toString());
        sectionTrend.setVisibility(View.VISIBLE);
    }

    private void showCompare(long total, long base, String baseLabel) {
        if (base <= 0) {
            tvCompareMain.setText("Belum ada pembanding");
            tvCompareMain.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvCompareSub.setText("Tidak ada pengeluaran tercatat pada " + baseLabel + ".");
            return;
        }

        long diff = total - base;
        long percent = Math.round(Math.abs(diff) * 100.0 / base);

        if (diff == 0) {
            tvCompareMain.setText("Sama persis");
            tvCompareMain.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        } else if (diff < 0) {
            tvCompareMain.setText("Lebih hemat " + Format.rupiah(-diff));
            tvCompareMain.setTextColor(ContextCompat.getColor(this, R.color.status_green));
        } else {
            tvCompareMain.setText("Lebih boros " + Format.rupiah(diff));
            tvCompareMain.setTextColor(ContextCompat.getColor(this, R.color.status_red));
        }

        String arah = diff < 0 ? "turun " + percent + "%"
                : diff > 0 ? "naik " + percent + "%"
                : "tidak berubah";
        tvCompareSub.setText(Format.rupiah(total) + " dibanding " + Format.rupiah(base)
                + " pada " + baseLabel + " (" + arah + ").");
    }
}