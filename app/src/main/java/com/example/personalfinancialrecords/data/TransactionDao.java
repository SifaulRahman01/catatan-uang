package com.example.personalfinancialrecords.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface TransactionDao {

    @Insert
    long insert(TransactionEntity t);

    @Update
    void update(TransactionEntity t);

    @Delete
    void delete(TransactionEntity t);

    @Query("SELECT * FROM transactions WHERE waktu >= :start AND waktu < :end ORDER BY waktu DESC")
    LiveData<List<TransactionEntity>> getBetween(long start, long end);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE tipe = 'expense' AND isTreated = 0 " +
            "AND categoryId = :categoryId AND waktu >= :start AND waktu < :end")
    LiveData<Long> sumByCategory(long categoryId, long start, long end);

    @Query("SELECT t.id AS id, t.amount AS amount, t.tipe AS tipe, t.waktu AS waktu, " +
            "t.catatan AS catatan, t.isTreated AS isTreated, " +
            "c.nama AS categoryName, c.warna AS categoryColor " +
            "FROM transactions t INNER JOIN categories c ON t.categoryId = c.id " +
            "ORDER BY t.waktu DESC")
    LiveData<List<TransactionItem>> getAllWithCategory();

    @Query("SELECT t.id AS id, t.amount AS amount, t.tipe AS tipe, t.waktu AS waktu, " +
            "t.catatan AS catatan, t.isTreated AS isTreated, " +
            "c.nama AS categoryName, c.warna AS categoryColor " +
            "FROM transactions t INNER JOIN categories c ON t.categoryId = c.id " +
            "ORDER BY t.waktu DESC LIMIT 5")
    LiveData<List<TransactionItem>> getRecentWithCategory();

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE tipe = 'expense' AND isTreated = 0 " +
            "AND waktu >= :start AND waktu < :end")
    LiveData<Long> sumExpenseBetween(long start, long end);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM transactions t " +
            "INNER JOIN categories c ON t.categoryId = c.id " +
            "WHERE c.nama = :nama AND t.tipe = 'expense' AND t.isTreated = 0 " +
            "AND t.waktu >= :start AND t.waktu < :end")
    LiveData<Long> sumByCategoryName(String nama, long start, long end);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE tipe = 'expense' AND isTreated = 0 " +
            "AND categoryId = :categoryId AND waktu >= :start AND waktu < :end")
    long sumByCategorySync(long categoryId, long start, long end);

    @Query("SELECT * FROM transactions " +
            "WHERE tipe = 'expense' AND isTreated = 0 AND waktu >= :start AND waktu < :end")
    List<TransactionEntity> getExpensesSync(long start, long end);

    @Query("SELECT * FROM transactions ORDER BY id")
    List<TransactionEntity> getAllSync();

    @Query("DELETE FROM transactions")
    void deleteAll();

    @Insert
    void insertAll(List<TransactionEntity> list);

    // ===== BARU di sesi ubah/hapus =====
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    TransactionEntity getByIdSync(long id);

    // ===== BARU di sesi pemasukan =====
    // Semua pemasukan dalam rentang waktu, hanya dari background thread
    @Query("SELECT * FROM transactions " +
            "WHERE tipe = 'income' AND waktu >= :start AND waktu < :end")
    List<TransactionEntity> getIncomesSync(long start, long end);
}