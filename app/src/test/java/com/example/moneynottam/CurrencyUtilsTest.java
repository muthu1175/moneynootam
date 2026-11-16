package com.example.moneynottam;

import com.example.moneynottam.utils.CurrencyUtils;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests for CurrencyUtils formatting functions.
 * Tests standard Indian Rupee formatting and compact currency representations (k, L, Cr).
 */
public class CurrencyUtilsTest {

    @Test
    public void testFormatRupee_standardPositiveAmount() {
        String result = CurrencyUtils.formatRupee(1500.0);
        assertNotNull(result);
        assertTrue("Formatted rupee string should contain currency symbol or Rs",
                result.contains("₹") || result.contains("Rs"));
        assertTrue("Formatted rupee string should contain 1,500", result.contains("1,500"));
    }

    @Test
    public void testFormatRupee_zeroAmount() {
        String result = CurrencyUtils.formatRupee(0.0);
        assertNotNull(result);
        assertTrue("Formatted zero rupee should contain 0.00", result.contains("0.00"));
    }

    @Test
    public void testFormatRupee_decimalPrecision() {
        String result = CurrencyUtils.formatRupee(99.50);
        assertNotNull(result);
        assertTrue("Formatted rupee should display two decimal places", result.contains("99.50"));
    }

    @Test
    public void testFormatRupeeCompact_belowThousand() {
        // Less than 1000 should fall back to regular formatRupee
        String result = CurrencyUtils.formatRupeeCompact(750.0);
        assertNotNull(result);
        assertTrue(result.contains("750"));
        assertFalse(result.contains("k"));
        assertFalse(result.contains("L"));
        assertFalse(result.contains("Cr"));
    }

    @Test
    public void testFormatRupeeCompact_thousands() {
        // 1,000 to 99,999 formatted with 'k'
        String result = CurrencyUtils.formatRupeeCompact(1500.0);
        assertEquals("₹1.5 k", result);

        String resultHighK = CurrencyUtils.formatRupeeCompact(25400.0);
        assertEquals("₹25.4 k", resultHighK);
    }

    @Test
    public void testFormatRupeeCompact_lakhs() {
        // 1,00,000 to 99,99,999 formatted with 'L'
        String result = CurrencyUtils.formatRupeeCompact(250000.0);
        assertEquals("₹2.50 L", result);

        String resultHighL = CurrencyUtils.formatRupeeCompact(1575000.0);
        assertEquals("₹15.75 L", resultHighL);
    }

    @Test
    public void testFormatRupeeCompact_crores() {
        // 1,00,00,000 and above formatted with 'Cr'
        String result = CurrencyUtils.formatRupeeCompact(10000000.0);
        assertEquals("₹1.00 Cr", result);

        String resultHighCr = CurrencyUtils.formatRupeeCompact(35000000.0);
        assertEquals("₹3.50 Cr", resultHighCr);
    }
}
