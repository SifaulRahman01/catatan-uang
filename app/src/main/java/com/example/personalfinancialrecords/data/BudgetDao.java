package com.example.personalfinancialrecords.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface BudgetDao {

    String ITEMS_QUERY =
            "SELECT c.id AS categoryId, c.nama AS categoryName, c.warna AS categoryColor, " +
                    "COALESCE(b.periode, '') AS periode, COALESCE(b.batas, 0) AS batas " +
                    "FROM categories c LEFT JOIN budgets b " +
                    "ON b.categoryId = c.id AND b.isActive = 1 " +
                    "WHERE c.isArchived = 0 AND c.tipe = 'expense' ORDER BY c.id";

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long upsert(Budget budget);

    @Query("DELETE FROM budgets WHERE categoryId = :categoryId")
    void deleteByCategory(long categoryId);

    @Query(ITEMS_QUERY)
    LiveData<List<BudgetItem>> getBudgetItems();

    @Query(ITEMS_QUERY)
    List<BudgetItem> getBudgetItemsSync();

    // ===== BARU di sesi cadangan =====
    @Query("SELECT * FROM budgets ORDER BY id")
    List<Budget> getAllSync();

    @Query("DELETE FROM budgets")
    void deleteAll();

    @Insert
    void insertAll(List<Budget> list);
}