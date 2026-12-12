package com.example.personalfinancialrecords.data;

public class BudgetItem {
    public long categoryId;
    public String categoryName;
    public String categoryColor;
    public String periode;   // kosong "" kalau belum punya batas
    public long batas;       // 0 kalau belum punya batas
}