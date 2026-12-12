package com.example.personalfinancialrecords.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "saving_goals")
public class SavingGoal {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String nama;
    public long target;
}