package com.example.personalfinancialrecords.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface SavingsDao {

    // ----- Catatan tabungan -----
    @Insert
    long insert(SavingEntry e);

    @Delete
    void delete(SavingEntry e);

    @Query("SELECT * FROM savings ORDER BY waktu DESC, id DESC")
    LiveData<List<SavingEntry>> getAll();

    @Query("SELECT COALESCE(SUM(amount), 0) FROM savings")
    LiveData<Long> getTotal();

    @Query("SELECT COALESCE(SUM(amount), 0) FROM savings")
    long getTotalSync();

    @Query("SELECT * FROM savings ORDER BY id")
    List<SavingEntry> getAllSync();

    @Query("DELETE FROM savings")
    void deleteAll();

    @Insert
    void insertAll(List<SavingEntry> list);

    // ----- Tujuan tabungan (satu saja) -----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long upsertGoal(SavingGoal g);

    @Query("SELECT * FROM saving_goals ORDER BY id LIMIT 1")
    LiveData<SavingGoal> getGoal();

    @Query("SELECT * FROM saving_goals ORDER BY id")
    List<SavingGoal> getAllGoalsSync();

    @Query("DELETE FROM saving_goals")
    void deleteAllGoals();

    @Insert
    void insertAllGoals(List<SavingGoal> list);
}