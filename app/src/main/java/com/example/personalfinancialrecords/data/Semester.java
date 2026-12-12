package com.example.personalfinancialrecords.data;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "semesters")
public class Semester {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String nama;
    public long tanggalMulai;      // epoch day
    public long tanggalSelesai;    // epoch day
    public long allowancePerDay;
    public long kipTotal;
    public boolean isActive;

    // Hari kuliah sebagai bit: Senin = bit 0, Selasa = bit 1, ... Minggu = bit 6
    @ColumnInfo(defaultValue = "0")
    public int kuliahMask;
}