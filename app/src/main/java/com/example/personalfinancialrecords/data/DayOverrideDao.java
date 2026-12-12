package com.example.personalfinancialrecords.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DayOverrideDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long upsert(DayOverride o);

    @Query("DELETE FROM day_overrides WHERE tanggal = :tanggal")
    void deleteByDay(long tanggal);

    @Query("SELECT * FROM day_overrides")
    LiveData<List<DayOverride>> getAll();

    @Query("SELECT * FROM day_overrides")
    List<DayOverride> getAllSync();

    @Query("SELECT * FROM day_overrides WHERE tanggal = :tanggal LIMIT 1")
    DayOverride getByDaySync(long tanggal);

    // ===== BARU di sesi cadangan =====
    @Query("DELETE FROM day_overrides")
    void deleteAll();

    @Insert
    void insertAll(List<DayOverride> list);
}