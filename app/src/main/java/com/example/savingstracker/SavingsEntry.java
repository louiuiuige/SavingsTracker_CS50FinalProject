package com.example.savingstracker;

import java.util.Date;

public class SavingsEntry {
    double amount;
    String source;
    Date date;
    boolean isWithdrawal;
    String goalTitle; // New field to track which goal this belongs to

    public SavingsEntry(double amount, String source, Date date, boolean isWithdrawal, String goalTitle) {
        this.amount = amount;
        this.source = source;
        this.date = date;
        this.isWithdrawal = isWithdrawal;
        this.goalTitle = goalTitle;
    }
}
