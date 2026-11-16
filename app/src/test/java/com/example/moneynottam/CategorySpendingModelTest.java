package com.example.moneynottam;

import com.example.moneynottam.data.model.CategorySpending;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests for CategorySpending aggregate entity used in Analytics and Donut Charts.
 */
public class CategorySpendingModelTest {

    @Test
    public void testCategorySpendingCreationAndGetters() {
        CategorySpending spending = new CategorySpending("Food & Dining", 4500.75, 12);

        assertEquals("Food & Dining", spending.getCategory());
        assertEquals(4500.75, spending.getTotalAmount(), 0.001);
        assertEquals(12, spending.getTransactionCount());
    }

    @Test
    public void testCategorySpendingSetters() {
        CategorySpending spending = new CategorySpending("Travel", 1200.0, 3);

        spending.setCategory("Transportation");
        spending.setTotalAmount(1850.50);
        spending.setTransactionCount(5);

        assertEquals("Transportation", spending.getCategory());
        assertEquals(1850.50, spending.getTotalAmount(), 0.001);
        assertEquals(5, spending.getTransactionCount());
    }
}
