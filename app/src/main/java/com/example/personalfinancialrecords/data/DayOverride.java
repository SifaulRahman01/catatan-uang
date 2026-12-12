package com.example.personalfinancialrecords.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "day_overrides",
        indices = {@Index(value = {"tanggal"}, unique = true)})
public class DayOverride {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long tanggal;    // epoch day (hari keuangan)
    public String status;   // "skip" = tidak kuliah, "extra" = kuliah
    public long nominal;    // -1 = pakai uang saku standar semester
}