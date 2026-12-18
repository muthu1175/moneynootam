package com.example.moneynottam.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.example.moneynottam.data.model.CategorySpending;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.data.repository.TransactionRepository;
import java.util.List;

public class TransactionViewModel extends AndroidViewModel {

    private final TransactionRepository repository;
    private final LiveData<List<Transaction>> allTransactions;
    private final LiveData<List<Transaction>> recentTransactions;
    private final LiveData<Double> totalIncome;
    private final LiveData<Double> totalExpense;
    private final LiveData<Double> totalSavings;
    private final LiveData<Double> totalPendingLent;
    private final MediatorLiveData<Double> totalBalance = new MediatorLiveData<>();
    private final LiveData<List<CategorySpending>> categoryWiseExpenses;
    private final LiveData<List<CategorySpending>> categoryWiseSavings;

    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final LiveData<List<Transaction>> searchResults;

    public TransactionViewModel(@NonNull Application application) {
        super(application);
        repository = new TransactionRepository(application);
        allTransactions = repository.getAllTransactions();
        recentTransactions = repository.getRecentTransactions(5);
        totalIncome = repository.getTotalIncome();
        totalExpense = repository.getTotalExpense();
        totalSavings = repository.getTotalSavings();
        totalPendingLent = repository.getTotalPendingLent();
        categoryWiseExpenses = repository.getCategoryWiseExpenses();
        categoryWiseSavings = repository.getCategoryWiseSavings();

        // Calculate available balance = Income - Expense - Savings - PendingLent
        totalBalance.addSource(totalIncome, inc -> updateBalance(inc, totalExpense.getValue(), totalSavings.getValue(), totalPendingLent.getValue()));
        totalBalance.addSource(totalExpense, exp -> updateBalance(totalIncome.getValue(), exp, totalSavings.getValue(), totalPendingLent.getValue()));
        totalBalance.addSource(totalSavings, sav -> updateBalance(totalIncome.getValue(), totalExpense.getValue(), sav, totalPendingLent.getValue()));
        totalBalance.addSource(totalPendingLent, lent -> updateBalance(totalIncome.getValue(), totalExpense.getValue(), totalSavings.getValue(), lent));

        searchResults = Transformations.switchMap(searchQuery, query -> {
            if (query == null || query.trim().isEmpty()) {
                return allTransactions;
            }
            return repository.searchTransactions(query.trim());
        });
    }

    private void updateBalance(Double income, Double expense, Double savings, Double pendingLent) {
        double inc = income != null ? income : 0.0;
        double exp = expense != null ? expense : 0.0;
        double sav = savings != null ? savings : 0.0;
        double lent = pendingLent != null ? pendingLent : 0.0;
        totalBalance.setValue(inc - exp - sav - lent);
    }

    public void insert(Transaction transaction) {
        repository.insert(transaction);
    }

    public void update(Transaction transaction) {
        repository.update(transaction);
    }

    public void delete(Transaction transaction) {
        repository.delete(transaction);
    }

    public LiveData<List<Transaction>> getAllTransactions() {
        return allTransactions;
    }

    public LiveData<List<Transaction>> getRecentTransactions() {
        return recentTransactions;
    }

    public LiveData<Double> getTotalIncome() {
        return totalIncome;
    }

    public LiveData<Double> getTotalExpense() {
        return totalExpense;
    }

    public LiveData<Double> getTotalSavings() {
        return totalSavings;
    }

    public LiveData<Double> getTotalBalance() {
        return totalBalance;
    }

    public LiveData<List<CategorySpending>> getCategoryWiseExpenses() {
        return categoryWiseExpenses;
    }

    public LiveData<List<CategorySpending>> getCategoryWiseSavings() {
        return categoryWiseSavings;
    }

    public LiveData<List<CategorySpending>> getCategoryWiseExpensesBetweenDates(long start, long end) {
        return repository.getCategoryWiseExpensesBetweenDates(start, end);
    }

    public LiveData<List<CategorySpending>> getCategoryWiseSavingsBetweenDates(long start, long end) {
        return repository.getCategoryWiseSavingsBetweenDates(start, end);
    }

    public LiveData<Double> getIncomeBetweenDates(long start, long end) {
        return repository.getIncomeBetweenDates(start, end);
    }

    public LiveData<Double> getExpenseBetweenDates(long start, long end) {
        return repository.getExpenseBetweenDates(start, end);
    }

    public LiveData<Double> getSavingsBetweenDates(long start, long end) {
        return repository.getSavingsBetweenDates(start, end);
    }

    public void setSearchQuery(String query) {
        searchQuery.setValue(query);
    }

    public LiveData<List<Transaction>> getSearchResults() {
        return searchResults;
    }

    public LiveData<Double> getTotalPendingLent() {
        return totalPendingLent;
    }

    public LiveData<Double> getPendingLentBetweenDates(long start, long end) {
        return repository.getPendingLentBetweenDates(start, end);
    }

    public LiveData<List<Transaction>> getLentTransactions() {
        return repository.getLentTransactions();
    }

    public LiveData<Double> getTotalPendingBorrowed() {
        return repository.getTotalPendingBorrowed();
    }

    public LiveData<Double> getPendingBorrowedBetweenDates(long start, long end) {
        return repository.getPendingBorrowedBetweenDates(start, end);
    }

    public LiveData<List<Transaction>> getFriendTransactions() {
        return repository.getFriendTransactions();
    }

    public void markLoanAsSettled(Transaction transaction) {
        if (transaction != null) {
            String history = transaction.getPartialHistory() != null ? transaction.getPartialHistory() : "";
            double remaining = transaction.getRemainingAmount();
            if (remaining > 0) {
                String entry = "• " + com.example.moneynottam.utils.DateUtils.formatShortDate(System.currentTimeMillis())
                        + " — " + com.example.moneynottam.utils.CurrencyUtils.formatRupee(remaining) + " (Full Settled)";
                history = history.isEmpty() ? entry : history + "\n" + entry;
            }
            repository.updateLoanSettlement(transaction.getId(), Transaction.STATUS_SETTLED, System.currentTimeMillis(), transaction.getAmount(), history);
        }
    }

    public void markLoanAsPending(Transaction transaction) {
        if (transaction != null) {
            repository.updateLoanSettlement(transaction.getId(), Transaction.STATUS_PENDING, 0, 0.0, "");
        }
    }

    public void recordPartialSettlement(Transaction transaction, double splitAmount, String splitNote) {
        if (transaction == null || splitAmount <= 0) return;
        double newReturned = Math.min(transaction.getAmount(), transaction.getReturnedAmount() + splitAmount);
        boolean isNowSettled = (transaction.getAmount() - newReturned) <= 0.01;
        if (isNowSettled) {
            newReturned = transaction.getAmount();
        }
        String newStatus = isNowSettled ? Transaction.STATUS_SETTLED : Transaction.STATUS_PENDING;
        long settledDate = isNowSettled ? System.currentTimeMillis() : 0L;

        String entry = "• " + com.example.moneynottam.utils.DateUtils.formatShortDate(System.currentTimeMillis())
                + " — " + com.example.moneynottam.utils.CurrencyUtils.formatRupee(splitAmount)
                + (splitNote != null && !splitNote.trim().isEmpty() ? " (" + splitNote.trim() + ")" : "");
        String existingHistory = transaction.getPartialHistory() != null ? transaction.getPartialHistory().trim() : "";
        String updatedHistory = existingHistory.isEmpty() ? entry : existingHistory + "\n" + entry;

        repository.updateLoanSettlement(transaction.getId(), newStatus, settledDate, newReturned, updatedHistory);
    }

    public void getMonthlySummaryAsync(long start, long end, TransactionRepository.MonthlySummaryCallback callback) {
        repository.getMonthlySummaryAsync(start, end, callback);
    }

    public LiveData<List<Transaction>> getTransactionsBetweenDates(long start, long end) {
        return repository.getTransactionsBetweenDates(start, end);
    }

    public LiveData<List<Transaction>> getExpenseTransactionsByCategoryBetweenDates(String category, long start, long end) {
        return repository.getExpenseTransactionsByCategoryBetweenDates(category, start, end);
    }

    public LiveData<List<Transaction>> getExpenseTransactionsBetweenDates(long start, long end) {
        return repository.getExpenseTransactionsBetweenDates(start, end);
    }

    public LiveData<Double> getOpeningBalanceBeforeDate(long startDate) {
        return repository.getOpeningBalanceBeforeDate(startDate);
    }

    // AutoPay methods
    public LiveData<List<com.example.moneynottam.data.model.AutoPayRule>> getAllAutoPayRules() {
        return repository.getAllAutoPayRules();
    }

    public LiveData<Integer> getActiveAutoPayCount() {
        return repository.getActiveAutoPayCount();
    }

    public LiveData<Double> getTotalDailyAutoPayAmount() {
        return repository.getTotalDailyAutoPayAmount();
    }

    public void insertAutoPayRule(com.example.moneynottam.data.model.AutoPayRule rule) {
        repository.insertAutoPayRule(rule);
    }

    public void updateAutoPayRule(com.example.moneynottam.data.model.AutoPayRule rule) {
        repository.updateAutoPayRule(rule);
    }

    public void deleteAutoPayRule(com.example.moneynottam.data.model.AutoPayRule rule) {
        repository.deleteAutoPayRule(rule);
    }

    public void toggleAutoPayRule(com.example.moneynottam.data.model.AutoPayRule rule) {
        if (rule != null) {
            rule.setActive(!rule.isActive());
            repository.updateAutoPayRule(rule);
        }
    }

    public void triggerAutoPayCheck(com.example.moneynottam.utils.AutoPayEngine.ExecutionCallback callback) {
        repository.triggerAutoPayCheck(callback);
    }
}
