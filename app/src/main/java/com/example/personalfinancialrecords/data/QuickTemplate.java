package com.example.personalfinancialrecords.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "quick_templates",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index("categoryId")})
public class QuickTemplate {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long categoryId;
    public String label;    // tulisan di tombol
    public long amount;     // rupiah
    public int urutan;      // urutan tampil, kecil di depan
}