package com.example.moneynottam.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;
import java.io.Serializable;

@Entity(tableName = "autopay_rules")
public class AutoPayRule implements Serializable {

    public static final String FREQ_DAILY = "DAILY";
    public static final String FREQ_MONTHLY = "MONTHLY";
    public static final String FREQ_WEEKLY = "WEEKLY";

    @PrimaryKey(autoGenerate = true)
    private long id;
    private String title;          // e.g. "Daily Digital Gold", "Daily Silver SIP", "Monthly MF SIP"
    private double amount;         // e.g. 50.0, 20.0
    private String category;       // e.g. "Gold", "Silver", "SIP", "Investment"
    private String type;           // SAVING (or EXPENSE)
    private String frequency;      // DAILY, MONTHLY, WEEKLY
    private boolean active;        // true if auto deduction is enabled
    private long startDate;        // rule creation / start timestamp
    private long lastProcessedDate;// timestamp of when the deduction was last processed
    private String note;
    private int deductionDay = 1;  // Day of month (1-31) for MONTHLY AutoPay

    public AutoPayRule() {
        this.active = true;
        this.type = Transaction.TYPE_SAVING;
        this.frequency = FREQ_DAILY;
        this.deductionDay = 1;
    }

    @Ignore
    public AutoPayRule(String title, double amount, String category, String frequency, long startDate, String note) {
        this(title, amount, category, frequency, startDate, note, 1);
    }

    @Ignore
    public AutoPayRule(String title, double amount, String category, String frequency, long startDate, String note, int deductionDay) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.type = Transaction.TYPE_SAVING;
        this.frequency = frequency;
        this.active = true;
        this.startDate = startDate;
        this.lastProcessedDate = 0;
        this.note = note;
        this.deductionDay = (deductionDay >= 1 && deductionDay <= 31) ? deductionDay : 1;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public long getStartDate() {
        return startDate;
    }

    public void setStartDate(long startDate) {
        this.startDate = startDate;
    }

    public long getLastProcessedDate() {
        return lastProcessedDate;
    }

    public void setLastProcessedDate(long lastProcessedDate) {
        this.lastProcessedDate = lastProcessedDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public int getDeductionDay() {
        return deductionDay;
    }

    public void setDeductionDay(int deductionDay) {
        this.deductionDay = (deductionDay >= 1 && deductionDay <= 31) ? deductionDay : 1;
    }
}
