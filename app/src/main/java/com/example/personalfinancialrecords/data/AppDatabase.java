package com.example.personalfinancialrecords.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {Category.class, TransactionEntity.class, Semester.class,
                Budget.class, DayOverride.class, SavingEntry.class, SavingGoal.class,
                QuickTemplate.class},
        version = 6,
        exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract CategoryDao categoryDao();

    public abstract TransactionDao transactionDao();

    public abstract BudgetDao budgetDao();

    public abstract SemesterDao semesterDao();

    public abstract DayOverrideDao dayOverrideDao();

    public abstract SavingsDao savingsDao();

    public abstract QuickTemplateDao quickTemplateDao();

    private static volatile AppDatabase INSTANCE;
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    // Versi 1 -> 2: tabel budgets
    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `budgets` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`categoryId` INTEGER NOT NULL, " +
                    "`periode` TEXT, " +
                    "`batas` INTEGER NOT NULL, " +
                    "`isActive` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_categoryId` " +
                    "ON `budgets` (`categoryId`)");

            db.execSQL("INSERT INTO budgets (categoryId, periode, batas, isActive) " +
                    "SELECT id, 'daily', 20000, 1 FROM categories WHERE nama = 'Rokok'");
            db.execSQL("INSERT INTO budgets (categoryId, periode, batas, isActive) " +
                    "SELECT id, 'daily', 10000, 1 FROM categories WHERE nama = 'Kopi'");
        }
    };

    // Versi 2 -> 3: hari kuliah di semesters + tabel day_overrides
    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE `semesters` " +
                    "ADD COLUMN `kuliahMask` INTEGER NOT NULL DEFAULT 0");

            db.execSQL("CREATE TABLE IF NOT EXISTS `day_overrides` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`tanggal` INTEGER NOT NULL, " +
                    "`status` TEXT, " +
                    "`nominal` INTEGER NOT NULL)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_day_overrides_tanggal` " +
                    "ON `day_overrides` (`tanggal`)");
        }
    };

    // Versi 3 -> 4: tabel savings dan saving_goals
    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `savings` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`waktu` INTEGER NOT NULL, " +
                    "`amount` INTEGER NOT NULL, " +
                    "`catatan` TEXT)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `saving_goals` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`nama` TEXT, " +
                    "`target` INTEGER NOT NULL)");
        }
    };

    // Versi 4 -> 5: tabel quick_templates, diisi empat tombol bawaan lama
    static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `quick_templates` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`categoryId` INTEGER NOT NULL, " +
                    "`label` TEXT, " +
                    "`amount` INTEGER NOT NULL, " +
                    "`urutan` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_quick_templates_categoryId` " +
                    "ON `quick_templates` (`categoryId`)");

            db.execSQL("INSERT INTO quick_templates (categoryId, label, amount, urutan) " +
                    "SELECT id, 'Rokok', 20000, 0 FROM categories WHERE nama = 'Rokok'");
            db.execSQL("INSERT INTO quick_templates (categoryId, label, amount, urutan) " +
                    "SELECT id, 'Kopi', 5000, 1 FROM categories WHERE nama = 'Kopi'");
            db.execSQL("INSERT INTO quick_templates (categoryId, label, amount, urutan) " +
                    "SELECT id, 'Bensin', 10000, 2 FROM categories WHERE nama = 'Bensin'");
            db.execSQL("INSERT INTO quick_templates (categoryId, label, amount, urutan) " +
                    "SELECT id, 'Makan', 10000, 3 FROM categories WHERE nama = 'Makan'");
        }
    };

    // Versi 5 -> 6: kategori pemasukan bawaan (tidak ada perubahan struktur tabel)
    static final Migration MIGRATION_5_6 = new Migration(5, 6) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("INSERT INTO categories (nama, tipe, warna, isDefault, isArchived) " +
                    "VALUES ('Kerja sampingan', 'income', '#16A34A', 1, 0)");
            db.execSQL("INSERT INTO categories (nama, tipe, warna, isDefault, isArchived) " +
                    "VALUES ('Kiriman keluarga', 'income', '#0D9488', 1, 0)");
            db.execSQL("INSERT INTO categories (nama, tipe, warna, isDefault, isArchived) " +
                    "VALUES ('Pemasukan lain', 'income', '#65A30D', 1, 0)");
        }
    };

    public static AppDatabase get(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class, "catatan_uang.db")
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3,
                                    MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                            .addCallback(new Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    IO.execute(() -> seed(INSTANCE));
                                }
                            })
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    /** Kategori pemasukan bawaan. Dipakai saat instalasi baru dan saat memulihkan cadangan lama. */
    public static List<Category> defaultIncomeCategories() {
        String[][] data = {
                {"Kerja sampingan", "#16A34A"},
                {"Kiriman keluarga", "#0D9488"},
                {"Pemasukan lain", "#65A30D"}
        };
        List<Category> list = new ArrayList<>();
        for (String[] d : data) {
            Category c = new Category();
            c.nama = d[0];
            c.warna = d[1];
            c.tipe = "income";
            c.isDefault = true;
            list.add(c);
        }
        return list;
    }

    // Hanya jalan saat database dibuat pertama kali (instalasi baru)
    private static void seed(AppDatabase db) {
        String[][] data = {
                {"Rokok", "#E53935"}, {"Kopi", "#6D4C41"}, {"Bensin", "#FB8C00"},
                {"Makan", "#43A047"}, {"Jalan sama pacar", "#D81B60"},
                {"Belanja", "#8E24AA"}, {"Kebutuhan kuliah", "#1E88E5"},
                {"Lainnya", "#757575"}
        };
        List<Category> list = new ArrayList<>();
        for (String[] d : data) {
            Category c = new Category();
            c.nama = d[0];
            c.warna = d[1];
            c.tipe = "expense";
            c.isDefault = true;
            list.add(c);
        }
        db.categoryDao().insertAll(list);
        db.categoryDao().insertAll(defaultIncomeCategories());

        addDefaultBudget(db, "Rokok", 20000);
        addDefaultBudget(db, "Kopi", 10000);

        addDefaultTemplate(db, "Rokok", 20000, 0);
        addDefaultTemplate(db, "Kopi", 5000, 1);
        addDefaultTemplate(db, "Bensin", 10000, 2);
        addDefaultTemplate(db, "Makan", 10000, 3);
    }

    private static void addDefaultBudget(AppDatabase db, String categoryName, long batas) {
        Category c = db.categoryDao().findByName(categoryName);
        if (c == null) return;
        Budget b = new Budget();
        b.categoryId = c.id;
        b.periode = "daily";
        b.batas = batas;
        b.isActive = true;
        db.budgetDao().upsert(b);
    }

    private static void addDefaultTemplate(AppDatabase db, String categoryName,
                                           long amount, int urutan) {
        Category c = db.categoryDao().findByName(categoryName);
        if (c == null) return;
        QuickTemplate q = new QuickTemplate();
        q.categoryId = c.id;
        q.label = categoryName;
        q.amount = amount;
        q.urutan = urutan;
        db.quickTemplateDao().insert(q);
    }
}