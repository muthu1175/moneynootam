package com.example.moneynottam.data.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.moneynottam.data.local.AppDatabase;
import com.example.moneynottam.data.local.TransactionDao;
import com.example.moneynottam.data.model.CategorySpending;
import com.example.moneynottam.data.model.Transaction;
import java.util.List;

public class TransactionRepository {

    private final TransactionDao transactionDao;
    private final com.example.moneynottam.data.local.AutoPayDao autoPayDao;
    private final android.content.Context applicationContext;

    public TransactionRepository(Application application) {
        this.applicationContext = application.getApplicationContext();
        AppDatabase db = AppDatabase.getDatabase(application);
        transactionDao = db.transactionDao();
        autoPayDao = db.autoPayDao();
    }

    public void insert(Transaction transaction) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            transactionDao.insert(transaction);
            com.example.moneynottam.utils.BackupRestoreManager.autoSaveLocalSnapshot(applicationContext);
        });
    }

    public void update(Transaction transaction) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            transactionDao.update(transaction);
            com.example.moneynottam.utils.BackupRestoreManager.autoSaveLocalSnapshot(applicationContext);
        });
    }

    public void delete(Transaction transaction) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            transactionDao.delete(transaction);
            com.example.moneynottam.utils.BackupRestoreManager.autoSaveLocalSnapshot(applicationContext);
        });
    }

    public LiveData<List<Transaction>> getAllTransactions() {
        return transactionDao.getAllTransactions();
    }

    public LiveData<List<Transaction>> getRecentTransactions(int limit) {
        return transactionDao.getRecentTransactions(limit);
    }

    public LiveData<Double> getTotalIncome() {
        return transactionDao.getTotalIncome();
    }

    public LiveData<Double> getTotalExpense() {
        return transactionDao.getTotalExpense();
    }

    public LiveData<Double> getTotalSavings() {
        return transactionDao.getTotalSavings();
    }

    public LiveData<Double> getIncomeBetweenDates(long startDate, long endDate) {
        return transactionDao.getIncomeBetweenDates(startDate, endDate);
    }

    public LiveData<Double> getExpenseBetweenDates(long startDate, long endDate) {
        return transactionDao.getExpenseBetweenDates(startDate, endDate);
    }

    public LiveData<Double> getSavingsBetweenDates(long startDate, long endDate) {
        return transactionDao.getSavingsBetweenDates(startDate, endDate);
    }

    public LiveData<List<CategorySpending>> getCategoryWiseExpenses() {
        return transactionDao.getCategoryWiseExpenses();
    }

    public LiveData<List<CategorySpending>> getCategoryWiseExpensesBetweenDates(long startDate, long endDate) {
        return transactionDao.getCategoryWiseExpensesBetweenDates(startDate, endDate);
    }

    public LiveData<List<CategorySpending>> getCategoryWiseSavings() {
        return transactionDao.getCategoryWiseSavings();
    }

    public LiveData<List<CategorySpending>> getCategoryWiseSavingsBetweenDates(long startDate, long endDate) {
        return transactionDao.getCategoryWiseSavingsBetweenDates(startDate, endDate);
    }

    public LiveData<List<Transaction>> searchTransactions(String query) {
        return transactionDao.searchTransactions(query);
    }

    public LiveData<List<Transaction>> getTransactionsBetweenDates(long startDate, long endDate) {
        return transactionDao.getTransactionsBetweenDates(startDate, endDate);
    }

    public LiveData<List<Transaction>> getExpenseTransactionsByCategoryBetweenDates(String category, long startDate, long endDate) {
        return transactionDao.getExpenseTransactionsByCategoryBetweenDates(category, startDate, endDate);
    }

    public LiveData<List<Transaction>> getExpenseTransactionsBetweenDates(long startDate, long endDate) {
        return transactionDao.getExpenseTransactionsBetweenDates(startDate, endDate);
    }

    public interface MonthlySummaryCallback {
        void onSummaryLoaded(double income, double expense, double savings, int transactionCount);
    }

    public void getMonthlySummaryAsync(long startDate, long endDate, MonthlySummaryCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            double income = transactionDao.getIncomeBetweenDatesSync(startDate, endDate);
            double expense = transactionDao.getExpenseBetweenDatesSync(startDate, endDate);
            double savings = transactionDao.getSavingsBetweenDatesSync(startDate, endDate);
            int count = transactionDao.getTransactionCountBetweenDatesSync(startDate, endDate);
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                if (callback != null) {
                    callback.onSummaryLoaded(income, expense, savings, count);
                }
            });
        });
    }

    public LiveData<Double> getTotalPendingLent() {
        return transactionDao.getTotalPendingLent();
    }

    public LiveData<Double> getPendingLentBetweenDates(long startDate, long endDate) {
        return transactionDao.getPendingLentBetweenDates(startDate, endDate);
    }

    public LiveData<List<Transaction>> getLentTransactions() {
        return transactionDao.getLentTransactions();
    }

    public LiveData<Double> getTotalPendingBorrowed() {
        return transactionDao.getTotalPendingBorrowed();
    }

    public LiveData<Double> getPendingBorrowedBetweenDates(long startDate, long endDate) {
        return transactionDao.getPendingBorrowedBetweenDates(startDate, endDate);
    }

    public LiveData<List<Transaction>> getFriendTransactions() {
        return transactionDao.getFriendTransactions();
    }

    public LiveData<Double> getOpeningBalanceBeforeDate(long startDate) {
        return transactionDao.getOpeningBalanceBeforeDate(startDate);
    }

    public void updateLoanSettlement(long id, String status, long settledDate, double returnedAmount, String partialHistory) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            transactionDao.updateLoanSettlement(id, status, settledDate, returnedAmount, partialHistory);
            com.example.moneynottam.utils.BackupRestoreManager.autoSaveLocalSnapshot(applicationContext);
        });
    }

    // AutoPay methods
    public LiveData<List<com.example.moneynottam.data.model.AutoPayRule>> getAllAutoPayRules() {
        return autoPayDao.getAllRules();
    }

    public LiveData<Integer> getActiveAutoPayCount() {
        return autoPayDao.getActiveRulesCount();
    }

    public LiveData<Double> getTotalDailyAutoPayAmount() {
        return autoPayDao.getTotalDailyAutoPayAmount();
    }

    public void insertAutoPayRule(com.example.moneynottam.data.model.AutoPayRule rule) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            autoPayDao.insert(rule);
            com.example.moneynottam.utils.BackupRestoreManager.autoSaveLocalSnapshot(applicationContext);
            com.example.moneynottam.utils.AutoPayEngine.processAutoPayRulesAsync(applicationContext, null);
        });
    }

    public void updateAutoPayRule(com.example.moneynottam.data.model.AutoPayRule rule) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            autoPayDao.update(rule);
            com.example.moneynottam.utils.BackupRestoreManager.autoSaveLocalSnapshot(applicationContext);
            if (rule.isActive()) {
                com.example.moneynottam.utils.AutoPayEngine.processAutoPayRulesAsync(applicationContext, null);
            }
        });
    }

    public void deleteAutoPayRule(com.example.moneynottam.data.model.AutoPayRule rule) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            autoPayDao.delete(rule);
            com.example.moneynottam.utils.BackupRestoreManager.autoSaveLocalSnapshot(applicationContext);
        });
    }

    public void triggerAutoPayCheck(com.example.moneynottam.utils.AutoPayEngine.ExecutionCallback callback) {
        com.example.moneynottam.utils.AutoPayEngine.processAutoPayRulesAsync(applicationContext, callback);
    }
}
