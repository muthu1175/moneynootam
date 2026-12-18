package com.example.moneynottam.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;
import java.io.Serializable;

@Entity(tableName = "transactions")
public class Transaction implements Serializable {

    public static final String TYPE_EXPENSE = "EXPENSE";
    public static final String TYPE_INCOME = "INCOME";
    public static final String TYPE_SAVING = "SAVING";
    public static final String TYPE_LENT = "LENT";
    public static final String TYPE_BORROWED = "BORROWED"; // Money held safely for a friend (to return later)

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_SETTLED = "SETTLED";

    @PrimaryKey(autoGenerate = true)
    private long id;
    private String title;
    private double amount;
    private String category;
    private String type; // EXPENSE, INCOME, SAVING, or LENT
    private long date; // timestamp in milliseconds
    private String paymentMode;
    private String note;
    private String borrowerName; // Name of the friend / person
    private String loanStatus;   // PENDING or SETTLED (for TYPE_LENT / TYPE_BORROWED)
    private long settledDate;    // timestamp when loan was returned
    private double returnedAmount; // partial/split amount returned so far
    private String partialHistory; // timestamped log of partial split returns

    public Transaction() {
    }

    @Ignore
    public Transaction(String title, double amount, String category, String type, long date, String paymentMode, String note) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.type = type;
        this.date = date;
        this.paymentMode = paymentMode;
        this.note = note;
        if (TYPE_LENT.equals(type) || TYPE_BORROWED.equals(type)) {
            this.loanStatus = STATUS_PENDING;
        }
    }

    @Ignore
    public Transaction(String title, double amount, String category, String type, long date, String paymentMode, String note, String borrowerName, String loanStatus, long settledDate) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.type = type;
        this.date = date;
        this.paymentMode = paymentMode;
        this.note = note;
        this.borrowerName = borrowerName;
        this.loanStatus = loanStatus;
        this.settledDate = settledDate;
        this.returnedAmount = STATUS_SETTLED.equals(loanStatus) ? amount : 0.0;
        this.partialHistory = "";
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

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = paymentMode;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getBorrowerName() {
        return borrowerName;
    }

    public void setBorrowerName(String borrowerName) {
        this.borrowerName = borrowerName;
    }

    public String getLoanStatus() {
        return loanStatus;
    }

    public void setLoanStatus(String loanStatus) {
        this.loanStatus = loanStatus;
    }

    public long getSettledDate() {
        return settledDate;
    }

    public void setSettledDate(long settledDate) {
        this.settledDate = settledDate;
    }

    public double getReturnedAmount() {
        return returnedAmount;
    }

    public void setReturnedAmount(double returnedAmount) {
        this.returnedAmount = Math.max(0.0, returnedAmount);
    }

    public String getPartialHistory() {
        return partialHistory;
    }

    public void setPartialHistory(String partialHistory) {
        this.partialHistory = partialHistory;
    }

    public double getRemainingAmount() {
        if (STATUS_SETTLED.equals(loanStatus)) {
            return 0.0;
        }
        return Math.max(0.0, amount - returnedAmount);
    }
}
