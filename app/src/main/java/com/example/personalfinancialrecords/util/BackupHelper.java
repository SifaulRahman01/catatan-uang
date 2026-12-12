package com.example.personalfinancialrecords.util;

import com.example.personalfinancialrecords.data.AppDatabase;
import com.example.personalfinancialrecords.data.Budget;
import com.example.personalfinancialrecords.data.Category;
import com.example.personalfinancialrecords.data.DayOverride;
import com.example.personalfinancialrecords.data.QuickTemplate;
import com.example.personalfinancialrecords.data.SavingEntry;
import com.example.personalfinancialrecords.data.SavingGoal;
import com.example.personalfinancialrecords.data.Semester;
import com.example.personalfinancialrecords.data.TransactionEntity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Ekspor dan impor seluruh data ke format JSON. HANYA dari background thread. */
public class BackupHelper {

    private static final String APP = "catatan_uang";
    private static final int FORMAT = 1;

    // ===== EKSPOR =====

    public static String export(AppDatabase db) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("app", APP);
        root.put("format", FORMAT);
        root.put("dibuat", System.currentTimeMillis());

        JSONArray cats = new JSONArray();
        for (Category c : db.categoryDao().getAllSync()) {
            JSONObject o = new JSONObject();
            o.put("id", c.id);
            o.put("nama", nul(c.nama));
            o.put("tipe", nul(c.tipe));
            o.put("warna", nul(c.warna));
            o.put("isDefault", c.isDefault);
            o.put("isArchived", c.isArchived);
            cats.put(o);
        }
        root.put("categories", cats);

        JSONArray trx = new JSONArray();
        for (TransactionEntity t : db.transactionDao().getAllSync()) {
            JSONObject o = new JSONObject();
            o.put("id", t.id);
            o.put("amount", t.amount);
            o.put("tipe", nul(t.tipe));
            o.put("categoryId", t.categoryId);
            o.put("waktu", t.waktu);
            o.put("catatan", nul(t.catatan));
            o.put("isTreated", t.isTreated);
            o.put("createdAt", t.createdAt);
            o.put("updatedAt", t.updatedAt);
            trx.put(o);
        }
        root.put("transactions", trx);

        JSONArray sems = new JSONArray();
        for (Semester s : db.semesterDao().getAllSync()) {
            JSONObject o = new JSONObject();
            o.put("id", s.id);
            o.put("nama", nul(s.nama));
            o.put("tanggalMulai", s.tanggalMulai);
            o.put("tanggalSelesai", s.tanggalSelesai);
            o.put("allowancePerDay", s.allowancePerDay);
            o.put("kipTotal", s.kipTotal);
            o.put("isActive", s.isActive);
            o.put("kuliahMask", s.kuliahMask);
            sems.put(o);
        }
        root.put("semesters", sems);

        JSONArray buds = new JSONArray();
        for (Budget b : db.budgetDao().getAllSync()) {
            JSONObject o = new JSONObject();
            o.put("id", b.id);
            o.put("categoryId", b.categoryId);
            o.put("periode", nul(b.periode));
            o.put("batas", b.batas);
            o.put("isActive", b.isActive);
            buds.put(o);
        }
        root.put("budgets", buds);

        JSONArray days = new JSONArray();
        for (DayOverride d : db.dayOverrideDao().getAllSync()) {
            JSONObject o = new JSONObject();
            o.put("id", d.id);
            o.put("tanggal", d.tanggal);
            o.put("status", nul(d.status));
            o.put("nominal", d.nominal);
            days.put(o);
        }
        root.put("dayOverrides", days);

        JSONArray sav = new JSONArray();
        for (SavingEntry e : db.savingsDao().getAllSync()) {
            JSONObject o = new JSONObject();
            o.put("id", e.id);
            o.put("waktu", e.waktu);
            o.put("amount", e.amount);
            o.put("catatan", nul(e.catatan));
            sav.put(o);
        }
        root.put("savings", sav);

        JSONArray goals = new JSONArray();
        for (SavingGoal g : db.savingsDao().getAllGoalsSync()) {
            JSONObject o = new JSONObject();
            o.put("id", g.id);
            o.put("nama", nul(g.nama));
            o.put("target", g.target);
            goals.put(o);
        }
        root.put("savingGoals", goals);

        JSONArray quick = new JSONArray();
        for (QuickTemplate q : db.quickTemplateDao().getAllSync()) {
            JSONObject o = new JSONObject();
            o.put("id", q.id);
            o.put("categoryId", q.categoryId);
            o.put("label", nul(q.label));
            o.put("amount", q.amount);
            o.put("urutan", q.urutan);
            quick.put(o);
        }
        root.put("quickTemplates", quick);

        return root.toString(2);
    }

    // ===== IMPOR =====

    /**
     * Mengganti SEMUA data dengan isi file. File dibaca dan diperiksa dulu sebelum
     * database disentuh. Mengembalikan jumlah transaksi yang dipulihkan.
     * Melempar JSONException kalau file bukan cadangan yang valid.
     */
    public static int restore(AppDatabase db, String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (!APP.equals(root.optString("app"))) {
            throw new JSONException("Bukan file cadangan Catatan Uang");
        }
        if (root.optInt("format", 0) != FORMAT) {
            throw new JSONException("Versi file cadangan tidak dikenali");
        }

        final List<Category> cats = new ArrayList<>();
        JSONArray ca = root.getJSONArray("categories");
        for (int i = 0; i < ca.length(); i++) {
            JSONObject o = ca.getJSONObject(i);
            Category c = new Category();
            c.id = o.getLong("id");
            c.nama = str(o, "nama");
            c.tipe = str(o, "tipe");
            c.warna = str(o, "warna");
            c.isDefault = o.getBoolean("isDefault");
            c.isArchived = o.getBoolean("isArchived");
            cats.add(c);
        }

        // Cadangan lama tidak punya kategori pemasukan: tambahkan yang bawaan
        boolean hasIncome = false;
        for (Category c : cats) {
            if ("income".equals(c.tipe)) {
                hasIncome = true;
                break;
            }
        }
        if (!hasIncome) cats.addAll(AppDatabase.defaultIncomeCategories());

        final List<TransactionEntity> trx = new ArrayList<>();
        JSONArray ta = root.getJSONArray("transactions");
        for (int i = 0; i < ta.length(); i++) {
            JSONObject o = ta.getJSONObject(i);
            TransactionEntity t = new TransactionEntity();
            t.id = o.getLong("id");
            t.amount = o.getLong("amount");
            t.tipe = str(o, "tipe");
            t.categoryId = o.getLong("categoryId");
            t.waktu = o.getLong("waktu");
            t.catatan = str(o, "catatan");
            t.isTreated = o.getBoolean("isTreated");
            t.createdAt = o.getLong("createdAt");
            t.updatedAt = o.getLong("updatedAt");
            trx.add(t);
        }

        final List<Semester> sems = new ArrayList<>();
        JSONArray sa = root.getJSONArray("semesters");
        for (int i = 0; i < sa.length(); i++) {
            JSONObject o = sa.getJSONObject(i);
            Semester s = new Semester();
            s.id = o.getLong("id");
            s.nama = str(o, "nama");
            s.tanggalMulai = o.getLong("tanggalMulai");
            s.tanggalSelesai = o.getLong("tanggalSelesai");
            s.allowancePerDay = o.getLong("allowancePerDay");
            s.kipTotal = o.getLong("kipTotal");
            s.isActive = o.getBoolean("isActive");
            s.kuliahMask = o.getInt("kuliahMask");
            sems.add(s);
        }

        final List<Budget> buds = new ArrayList<>();
        JSONArray ba = root.getJSONArray("budgets");
        for (int i = 0; i < ba.length(); i++) {
            JSONObject o = ba.getJSONObject(i);
            Budget b = new Budget();
            b.id = o.getLong("id");
            b.categoryId = o.getLong("categoryId");
            b.periode = str(o, "periode");
            b.batas = o.getLong("batas");
            b.isActive = o.getBoolean("isActive");
            buds.add(b);
        }

        final List<DayOverride> days = new ArrayList<>();
        JSONArray da = root.getJSONArray("dayOverrides");
        for (int i = 0; i < da.length(); i++) {
            JSONObject o = da.getJSONObject(i);
            DayOverride d = new DayOverride();
            d.id = o.getLong("id");
            d.tanggal = o.getLong("tanggal");
            d.status = str(o, "status");
            d.nominal = o.getLong("nominal");
            days.add(d);
        }

        // Tabungan: tidak ada di file cadangan lama, jadi dianggap kosong
        final List<SavingEntry> sav = new ArrayList<>();
        JSONArray va = root.optJSONArray("savings");
        if (va != null) {
            for (int i = 0; i < va.length(); i++) {
                JSONObject o = va.getJSONObject(i);
                SavingEntry e = new SavingEntry();
                e.id = o.getLong("id");
                e.waktu = o.getLong("waktu");
                e.amount = o.getLong("amount");
                e.catatan = str(o, "catatan");
                sav.add(e);
            }
        }

        // Tujuan tabungan: tidak ada di file cadangan lama, jadi dianggap kosong
        final List<SavingGoal> goals = new ArrayList<>();
        JSONArray ga = root.optJSONArray("savingGoals");
        if (ga != null) {
            for (int i = 0; i < ga.length(); i++) {
                JSONObject o = ga.getJSONObject(i);
                SavingGoal g = new SavingGoal();
                g.id = o.getLong("id");
                g.nama = str(o, "nama");
                g.target = o.getLong("target");
                goals.add(g);
            }
        }

        // Tombol cepat: tidak ada di file cadangan lama, jadi dibuat dari bawaan
        final List<QuickTemplate> quick = new ArrayList<>();
        JSONArray qa = root.optJSONArray("quickTemplates");
        if (qa != null) {
            for (int i = 0; i < qa.length(); i++) {
                JSONObject o = qa.getJSONObject(i);
                QuickTemplate q = new QuickTemplate();
                q.id = o.getLong("id");
                q.categoryId = o.getLong("categoryId");
                q.label = str(o, "label");
                q.amount = o.getLong("amount");
                q.urutan = o.getInt("urutan");
                quick.add(q);
            }
        } else {
            quick.addAll(defaultTemplates(cats));
        }

        // Semua valid -> baru database diganti, dalam satu transaksi (gagal = batal semua)
        db.runInTransaction(() -> {
            db.quickTemplateDao().deleteAll();
            db.transactionDao().deleteAll();
            db.budgetDao().deleteAll();
            db.dayOverrideDao().deleteAll();
            db.semesterDao().deleteAll();
            db.categoryDao().deleteAll();
            db.savingsDao().deleteAll();
            db.savingsDao().deleteAllGoals();

            db.categoryDao().insertAll(cats);
            db.semesterDao().insertAll(sems);
            db.dayOverrideDao().insertAll(days);
            db.budgetDao().insertAll(buds);
            db.transactionDao().insertAll(trx);
            db.savingsDao().insertAll(sav);
            db.savingsDao().insertAllGoals(goals);
            db.quickTemplateDao().insertAll(quick);
        });

        return trx.size();
    }

    // ===== Pembantu =====

    // Tombol bawaan untuk file cadangan lama yang belum punya tombol cepat
    private static List<QuickTemplate> defaultTemplates(List<Category> cats) {
        String[][] d = {{"Rokok", "20000"}, {"Kopi", "5000"},
                {"Bensin", "10000"}, {"Makan", "10000"}};
        List<QuickTemplate> out = new ArrayList<>();
        for (int i = 0; i < d.length; i++) {
            for (Category c : cats) {
                if (d[i][0].equals(c.nama) && !c.isArchived) {
                    QuickTemplate q = new QuickTemplate();
                    q.categoryId = c.id;
                    q.label = d[i][0];
                    q.amount = Long.parseLong(d[i][1]);
                    q.urutan = i;
                    out.add(q);
                    break;
                }
            }
        }
        return out;
    }

    private static Object nul(String s) {
        return s == null ? JSONObject.NULL : s;
    }

    private static String str(JSONObject o, String key) {
        return o.isNull(key) ? null : o.optString(key, null);
    }
}