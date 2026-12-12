package com.example.personalfinancialrecords.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "categories")
public class Category {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String nama;
    public String tipe;
    public String warna;
    public boolean isDefault;
    public boolean isArchived;
}