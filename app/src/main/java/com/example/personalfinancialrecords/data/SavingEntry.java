package com.example.personalfinancialrecords.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "savings")
public class SavingEntry {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long waktu;     // epoch ms
    public long amount;    // positif = menabung, negatif = mengambil
    public String catatan;
}