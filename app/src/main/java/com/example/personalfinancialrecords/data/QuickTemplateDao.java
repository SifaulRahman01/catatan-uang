package com.example.personalfinancialrecords.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface QuickTemplateDao {

    @Insert
    long insert(QuickTemplate q);

    @Insert
    void insertAll(List<QuickTemplate> list);

    @Update
    void update(QuickTemplate q);

    @Delete
    void delete(QuickTemplate q);

    // Tombol milik kategori yang diarsipkan tidak ditampilkan
    @Query("SELECT q.id AS id, q.categoryId AS categoryId, q.label AS label, " +
            "q.amount AS amount, q.urutan AS urutan, c.nama AS categoryName " +
            "FROM quick_templates q INNER JOIN categories c ON q.categoryId = c.id " +
            "WHERE c.isArchived = 0 ORDER BY q.urutan, q.id")
    LiveData<List<QuickItem>> getItems();

    @Query("SELECT COALESCE(MAX(urutan), -1) FROM quick_templates")
    int maxUrutanSync();

    @Query("SELECT * FROM quick_templates ORDER BY id")
    List<QuickTemplate> getAllSync();

    @Query("DELETE FROM quick_templates")
    void deleteAll();

    // ===== BARU di sesi geser urutan =====
    @Query("UPDATE quick_templates SET urutan = :urutan WHERE id = :id")
    void setOrder(long id, int urutan);
}