package com.example.moneynottam.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.example.moneynottam.data.model.CategorySpending;
import com.example.moneynottam.data.model.Transaction;
import java.util.List;

@Dao
public interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Transaction transaction);

    @Update
    void update(Transaction transaction);

    @Delete
    void delete(Transaction transaction);

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    LiveData<List<Transaction>> getAllTransactions();

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    List<Transaction> getAllTransactionsSync();

    @Query("SELECT COUNT(id) FROM transactions")
    int getTotalTransactionCountSync();

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC LIMIT :limit")
    LiveData<List<Transaction>> getRecentTransactions(int limit);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'INCOME'")
    LiveData<Double> getTotalIncome();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'EXPENSE'")
    LiveData<Double> getTotalExpense();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'SAVING'")
    LiveData<Double> getTotalSavings();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'INCOME' AND date >= :startDate AND date <= :endDate")
    LiveData<Double> getIncomeBetweenDates(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'EXPENSE' AND date >= :startDate AND date <= :endDate")
    LiveData<Double> getExpenseBetweenDates(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'SAVING' AND date >= :startDate AND date <= :endDate")
    LiveData<Double> getSavingsBetweenDates(long startDate, long endDate);

    @Query("SELECT category, SUM(amount) as totalAmount, COUNT(id) as transactionCount FROM transactions WHERE type = 'EXPENSE' GROUP BY category ORDER BY totalAmount DESC")
    LiveData<List<CategorySpending>> getCategoryWiseExpenses();

    @Query("SELECT category, SUM(amount) as totalAmount, COUNT(id) as transactionCount FROM transactions WHERE type = 'EXPENSE' AND date >= :startDate AND date <= :endDate GROUP BY category ORDER BY totalAmount DESC")
    LiveData<List<CategorySpending>> getCategoryWiseExpensesBetweenDates(long startDate, long endDate);

    @Query("SELECT category, SUM(amount) as totalAmount, COUNT(id) as transactionCount FROM transactions WHERE type = 'SAVING' GROUP BY category ORDER BY totalAmount DESC")
    LiveData<List<CategorySpending>> getCategoryWiseSavings();

    @Query("SELECT category, SUM(amount) as totalAmount, COUNT(id) as transactionCount FROM transactions WHERE type = 'SAVING' AND date >= :startDate AND date <= :endDate GROUP BY category ORDER BY totalAmount DESC")
    LiveData<List<CategorySpending>> getCategoryWiseSavingsBetweenDates(long startDate, long endDate);

    @Query("SELECT * FROM transactions WHERE title LIKE '%' || :searchQuery || '%' OR note LIKE '%' || :searchQuery || '%' OR category LIKE '%' || :searchQuery || '%' ORDER BY date DESC")
    LiveData<List<Transaction>> searchTransactions(String searchQuery);

    @Query("SELECT * FROM transactions WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC")
    LiveData<List<Transaction>> getTransactionsBetweenDates(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'INCOME' AND date >= :startDate AND date <= :endDate")
    double getIncomeBetweenDatesSync(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'EXPENSE' AND date >= :startDate AND date <= :endDate")
    double getExpenseBetweenDatesSync(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'SAVING' AND date >= :startDate AND date <= :endDate")
    double getSavingsBetweenDatesSync(long startDate, long endDate);

    @Query("SELECT COUNT(id) FROM transactions WHERE date >= :startDate AND date <= :endDate")
    int getTransactionCountBetweenDatesSync(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'LENT' AND (loanStatus = 'PENDING' OR loanStatus IS NULL)")
    LiveData<Double> getTotalPendingLent();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'LENT' AND (loanStatus = 'PENDING' OR loanStatus IS NULL) AND date >= :startDate AND date <= :endDate")
    LiveData<Double> getPendingLentBetweenDates(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'LENT' AND (loanStatus = 'PENDING' OR loanStatus IS NULL)")
    double getTotalPendingLentSync();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'LENT' AND (loanStatus = 'PENDING' OR loanStatus IS NULL) AND date >= :startDate AND date <= :endDate")
    double getPendingLentBetweenDatesSync(long startDate, long endDate);

    @Query("SELECT " +
           "(SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'INCOME' AND date < :startDate) - " +
           "(SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'EXPENSE' AND date < :startDate) - " +
           "(SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'SAVING' AND date < :startDate) - " +
           "(SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'LENT' AND (loanStatus = 'PENDING' OR loanStatus IS NULL) AND date < :startDate)")
    LiveData<Double> getOpeningBalanceBeforeDate(long startDate);

    @Query("SELECT " +
           "(SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'INCOME' AND date < :startDate) - " +
           "(SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'EXPENSE' AND date < :startDate) - " +
           "(SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'SAVING' AND date < :startDate) - " +
           "(SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'LENT' AND (loanStatus = 'PENDING' OR loanStatus IS NULL) AND date < :startDate)")
    double getOpeningBalanceBeforeDateSync(long startDate);

    @Query("UPDATE transactions SET loanStatus = :loanStatus, settledDate = :settledDate WHERE id = :id")
    void updateLoanStatus(long id, String loanStatus, long settledDate);

    @Query("SELECT * FROM transactions WHERE type = 'LENT' ORDER BY date DESC")
    LiveData<List<Transaction>> getLentTransactions();

    @Query("SELECT * FROM transactions WHERE type = 'LENT' ORDER BY date DESC")
    List<Transaction> getLentTransactionsSync();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'BORROWED' AND (loanStatus = 'PENDING' OR loanStatus IS NULL)")
    LiveData<Double> getTotalPendingBorrowed();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'BORROWED' AND (loanStatus = 'PENDING' OR loanStatus IS NULL) AND date >= :startDate AND date <= :endDate")
    LiveData<Double> getPendingBorrowedBetweenDates(long startDate, long endDate);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE type = 'BORROWED' AND (loanStatus = 'PENDING' OR loanStatus IS NULL)")
    double getTotalPendingBorrowedSync();

    @Query("SELECT * FROM transactions WHERE type = 'BORROWED' ORDER BY date DESC")
    List<Transaction> getBorrowedTransactionsSync();
}
