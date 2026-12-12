package com.example.personalfinancialrecords.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "transactions",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "categoryId",
                onDelete = ForeignKey.RESTRICT),
        indices = {@Index("categoryId"), @Index("waktu")})
public class TransactionEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long amount;
    public String tipe;
    public long categoryId;
    public long waktu;
    public String catatan;
    public boolean isTreated;
    public long createdAt;
    public long updatedAt;
}