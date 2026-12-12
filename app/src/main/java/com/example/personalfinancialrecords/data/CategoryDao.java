package com.example.personalfinancialrecords.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface CategoryDao {

    @Insert
    long insert(Category category);

    @Insert
    void insertAll(List<Category> categories);

    @Update
    void update(Category category);

    @Query("SELECT * FROM categories WHERE isArchived = 0 ORDER BY id")
    LiveData<List<Category>> getActive();

    @Query("SELECT * FROM categories ORDER BY isArchived, id")
    LiveData<List<Category>> getAllLive();

    @Query("SELECT COUNT(*) FROM categories")
    int count();

    @Query("SELECT * FROM categories WHERE nama = :nama LIMIT 1")
    Category findByName(String nama);

    @Query("SELECT * FROM categories ORDER BY id")
    List<Category> getAllSync();

    @Query("DELETE FROM categories")
    void deleteAll();

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    Category getByIdSync(long id);

    @Query("SELECT COUNT(*) FROM categories WHERE nama = :nama COLLATE NOCASE AND id != :exceptId")
    int countByNameExcept(String nama, long exceptId);

    @Query("SELECT COUNT(*) FROM categories WHERE isArchived = 0")
    int countActive();

    @Query("UPDATE categories SET isArchived = :archived WHERE id = :id")
    void setArchived(long id, boolean archived);

    // ===== BARU di sesi pemasukan =====

    // Kategori aktif menurut jenisnya: "expense" atau "income"
    @Query("SELECT * FROM categories WHERE isArchived = 0 AND tipe = :tipe ORDER BY id")
    LiveData<List<Category>> getActiveByType(String tipe);

    @Query("SELECT COUNT(*) FROM categories WHERE isArchived = 0 AND tipe = :tipe")
    int countActiveByType(String tipe);
}