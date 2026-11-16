package com.example.moneynottam;

import com.example.moneynottam.data.model.AutoPayRule;
import com.example.moneynottam.data.model.Transaction;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests for AutoPayRule domain entity model.
 * Tests default frequency, active flag toggling, and rule creation.
 */
public class AutoPayRuleModelTest {

    @Test
    public void testAutoPayFrequencyConstants() {
        assertEquals("DAILY", AutoPayRule.FREQ_DAILY);
        assertEquals("MONTHLY", AutoPayRule.FREQ_MONTHLY);
        assertEquals("WEEKLY", AutoPayRule.FREQ_WEEKLY);
    }

    @Test
    public void testDefaultConstructorDefaults() {
        AutoPayRule rule = new AutoPayRule();
        assertTrue("AutoPayRule should be active by default", rule.isActive());
        assertEquals("Default type should be SAVING", Transaction.TYPE_SAVING, rule.getType());
        assertEquals("Default frequency should be DAILY", AutoPayRule.FREQ_DAILY, rule.getFrequency());
    }

    @Test
    public void testParameterizedConstructor() {
        long start = System.currentTimeMillis();
        AutoPayRule rule = new AutoPayRule(
                "Daily Digital Gold",
                50.0,
                "Gold",
                AutoPayRule.FREQ_DAILY,
                start,
                "Auto saving rule"
        );

        assertEquals("Daily Digital Gold", rule.getTitle());
        assertEquals(50.0, rule.getAmount(), 0.001);
        assertEquals("Gold", rule.getCategory());
        assertEquals(AutoPayRule.FREQ_DAILY, rule.getFrequency());
        assertEquals(Transaction.TYPE_SAVING, rule.getType());
        assertTrue(rule.isActive());
        assertEquals(start, rule.getStartDate());
        assertEquals(0L, rule.getLastProcessedDate());
        assertEquals("Auto saving rule", rule.getNote());
    }

    @Test
    public void testToggleActiveStateAndSetters() {
        AutoPayRule rule = new AutoPayRule();
        rule.setId(205L);
        rule.setTitle("Monthly Mutual Fund SIP");
        rule.setAmount(1000.0);
        rule.setCategory("Investment");
        rule.setFrequency(AutoPayRule.FREQ_MONTHLY);
        rule.setLastProcessedDate(1705000000000L);

        // Toggle active status off
        rule.setActive(false);
        assertFalse(rule.isActive());

        // Toggle back on
        rule.setActive(true);
        assertTrue(rule.isActive());

        assertEquals(205L, rule.getId());
        assertEquals("Monthly Mutual Fund SIP", rule.getTitle());
        assertEquals(1000.0, rule.getAmount(), 0.001);
        assertEquals("Investment", rule.getCategory());
        assertEquals(AutoPayRule.FREQ_MONTHLY, rule.getFrequency());
        assertEquals(1705000000000L, rule.getLastProcessedDate());
    }
}
