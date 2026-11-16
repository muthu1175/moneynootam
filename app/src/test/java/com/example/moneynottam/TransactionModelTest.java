package com.example.moneynottam;

import com.example.moneynottam.data.model.Transaction;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests for the Transaction domain entity model.
 * Tests constants, getters, setters, and constructors for Expenses, Income, Savings, and Lent loans.
 */
public class TransactionModelTest {

    @Test
    public void testTransactionTypeConstants() {
        assertEquals("EXPENSE", Transaction.TYPE_EXPENSE);
        assertEquals("INCOME", Transaction.TYPE_INCOME);
        assertEquals("SAVING", Transaction.TYPE_SAVING);
        assertEquals("LENT", Transaction.TYPE_LENT);
        assertEquals("PENDING", Transaction.STATUS_PENDING);
        assertEquals("SETTLED", Transaction.STATUS_SETTLED);
    }

    @Test
    public void testDefaultConstructorAndSetters() {
        Transaction tx = new Transaction();
        tx.setId(101L);
        tx.setTitle("Coffee & Snacks");
        tx.setAmount(120.50);
        tx.setCategory("Food");
        tx.setType(Transaction.TYPE_EXPENSE);
        tx.setDate(1700000000000L);
        tx.setPaymentMode("UPI / GPay");
        tx.setNote("Met friend at café");

        assertEquals(101L, tx.getId());
        assertEquals("Coffee & Snacks", tx.getTitle());
        assertEquals(120.50, tx.getAmount(), 0.001);
        assertEquals("Food", tx.getCategory());
        assertEquals(Transaction.TYPE_EXPENSE, tx.getType());
        assertEquals(1700000000000L, tx.getDate());
        assertEquals("UPI / GPay", tx.getPaymentMode());
        assertEquals("Met friend at café", tx.getNote());
    }

    @Test
    public void testRegularTransactionParameterizedConstructor() {
        long now = System.currentTimeMillis();
        Transaction tx = new Transaction(
                "Monthly Salary",
                45000.0,
                "Salary",
                Transaction.TYPE_INCOME,
                now,
                "Bank Transfer",
                "Company credit"
        );

        assertEquals("Monthly Salary", tx.getTitle());
        assertEquals(45000.0, tx.getAmount(), 0.001);
        assertEquals("Salary", tx.getCategory());
        assertEquals(Transaction.TYPE_INCOME, tx.getType());
        assertEquals(now, tx.getDate());
        assertEquals("Bank Transfer", tx.getPaymentMode());
        assertEquals("Company credit", tx.getNote());
        assertNull("Non-lent transaction loan status should be null", tx.getLoanStatus());
    }

    @Test
    public void testLentTransactionAutoSetsStatusPending() {
        long now = System.currentTimeMillis();
        Transaction lentTx = new Transaction(
                "Loan to Rahul",
                2000.0,
                "Lent",
                Transaction.TYPE_LENT,
                now,
                "UPI",
                "Emergency need"
        );

        assertEquals(Transaction.TYPE_LENT, lentTx.getType());
        assertEquals(Transaction.STATUS_PENDING, lentTx.getLoanStatus());
    }

    @Test
    public void testLentTransactionFullConstructorAndSettlement() {
        long now = System.currentTimeMillis();
        long settledTime = now + 86400000L;

        Transaction tx = new Transaction(
                "Loan to Karthik",
                5000.0,
                "Lent",
                Transaction.TYPE_LENT,
                now,
                "Cash",
                "College fees help",
                "Karthik",
                Transaction.STATUS_PENDING,
                0L
        );

        assertEquals("Karthik", tx.getBorrowerName());
        assertEquals(Transaction.STATUS_PENDING, tx.getLoanStatus());
        assertEquals(0L, tx.getSettledDate());

        // Test marking as settled / returned
        tx.setLoanStatus(Transaction.STATUS_SETTLED);
        tx.setSettledDate(settledTime);

        assertEquals(Transaction.STATUS_SETTLED, tx.getLoanStatus());
        assertEquals(settledTime, tx.getSettledDate());
    }
}
