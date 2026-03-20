package com.example.savingstracker;

import java.io.Serializable;

public class SavingGoal implements Serializable {
    private String title;
    private double targetAmount;
    private double currentAmount;
    private String imageUri;

    public SavingGoal(String title, double targetAmount, String imageUri) {
        this.title = title;
        this.targetAmount = targetAmount;
        this.currentAmount = 0;
        this.imageUri = imageUri;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public double getTargetAmount() { return targetAmount; }
    public void setTargetAmount(double targetAmount) { this.targetAmount = targetAmount; }

    public double getCurrentAmount() { return currentAmount; }
    public void setCurrentAmount(double currentAmount) { this.currentAmount = currentAmount; }

    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }

    public void deposit(double amount) { this.currentAmount += amount; }
    public void withdraw(double amount) { this.currentAmount -= amount; }
}
