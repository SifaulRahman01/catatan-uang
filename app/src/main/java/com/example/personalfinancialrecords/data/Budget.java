package com.example.personalfinancialrecords.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "budgets",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index(value = {"categoryId"}, unique = true)})
public class Budget {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long categoryId;
    public String periode;   // "daily", "weekly", "monthly"
    public long batas;       // rupiah
    public boolean isActive;
}