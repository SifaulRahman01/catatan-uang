package com.example.personalfinancialrecords.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface SemesterDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long upsert(Semester semester);

    @Query("SELECT * FROM semesters WHERE isActive = 1 LIMIT 1")
    LiveData<Semester> getActive();

    @Query("SELECT * FROM semesters WHERE isActive = 1 LIMIT 1")
    Semester getActiveSync();

    // ===== BARU di sesi cadangan =====
    @Query("SELECT * FROM semesters ORDER BY id")
    List<Semester> getAllSync();

    @Query("DELETE FROM semesters")
    void deleteAll();

    @Insert
    void insertAll(List<Semester> list);
}