package com.example.moneynottam;

import com.example.moneynottam.utils.DateUtils;
import org.junit.Test;
import java.util.Calendar;
import java.util.List;
import static org.junit.Assert.*;

/**
 * Unit tests for DateUtils time calculations, month ranges, and date formatting.
 */
public class DateUtilsTest {

    @Test
    public void testFormatShortDate() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.OCTOBER, 15, 10, 30, 0);
        String formatted = DateUtils.formatShortDate(cal.getTimeInMillis());
        assertNotNull(formatted);
        assertTrue(formatted.contains("15"));
        assertTrue(formatted.contains("Oct") || formatted.contains("10"));
        assertTrue(formatted.contains("2026"));
    }

    @Test
    public void testFormatMonthYear() {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.NOVEMBER, 1, 0, 0, 0);
        String formatted = DateUtils.formatMonthYear(cal.getTimeInMillis());
        assertNotNull(formatted);
        assertTrue(formatted.contains("2026"));
    }

    @Test
    public void testMonthKeyFormat() {
        String currentKey = DateUtils.getCurrentMonthKey();
        assertNotNull(currentKey);
        // Format must match yyyy-MM (e.g., 2026-11)
        assertTrue("Current month key must match yyyy-MM pattern: " + currentKey,
                currentKey.matches("\\d{4}-\\d{2}"));

        String prevKey = DateUtils.getPreviousMonthKey();
        assertNotNull(prevKey);
        assertTrue("Previous month key must match yyyy-MM pattern: " + prevKey,
                prevKey.matches("\\d{4}-\\d{2}"));
        assertNotEquals("Previous month key must not equal current month key", currentKey, prevKey);
    }

    @Test
    public void testMonthNamesNotNull() {
        String currentName = DateUtils.getCurrentMonthName();
        String prevName = DateUtils.getPreviousMonthName();

        assertNotNull(currentName);
        assertNotNull(prevName);
        assertFalse(currentName.trim().isEmpty());
        assertFalse(prevName.trim().isEmpty());
        assertNotEquals(currentName, prevName);
    }

    @Test
    public void testStartAndEndOfMonthRange() {
        long start = DateUtils.getStartOfMonth();
        long end = DateUtils.getEndOfMonth();

        assertTrue("End of month must be strictly greater than start of month", end > start);

        Calendar startCal = Calendar.getInstance();
        startCal.setTimeInMillis(start);
        assertEquals("Start of month must be day 1", 1, startCal.get(Calendar.DAY_OF_MONTH));
        assertEquals("Start of month hour must be 0", 0, startCal.get(Calendar.HOUR_OF_DAY));
        assertEquals("Start of month minute must be 0", 0, startCal.get(Calendar.MINUTE));

        Calendar endCal = Calendar.getInstance();
        endCal.setTimeInMillis(end);
        assertEquals("End of month hour must be 23", 23, endCal.get(Calendar.HOUR_OF_DAY));
        assertEquals("End of month minute must be 59", 59, endCal.get(Calendar.MINUTE));
    }

    @Test
    public void testStartAndEndOfPreviousMonthRange() {
        long prevStart = DateUtils.getStartOfPreviousMonth();
        long prevEnd = DateUtils.getEndOfPreviousMonth();
        long currStart = DateUtils.getStartOfMonth();

        assertTrue("End of previous month must be greater than start of previous month", prevEnd > prevStart);
        assertTrue("Start of current month must be greater than end of previous month", currStart > prevEnd);
    }

    @Test
    public void testStartAndEndOfWeekRange() {
        long startWeek = DateUtils.getStartOfWeek();
        long endWeek = DateUtils.getEndOfWeek();

        assertTrue("End of week must be greater than start of week", endWeek > startWeek);
    }

    @Test
    public void testPastMonthsList() {
        int count = 6;
        List<DateUtils.MonthItem> list = DateUtils.getPastMonthsList(count);

        assertNotNull(list);
        // Total items = 1 (for "ALL") + count
        assertEquals("List should contain 1 'ALL' item plus " + count + " month items",
                count + 1, list.size());

        // First item should be the ALL filter
        assertEquals("ALL", list.get(0).getKey());
        assertEquals(0, list.get(0).getStartTimestamp());
        assertEquals(Long.MAX_VALUE, list.get(0).getEndTimestamp());
        assertFalse(list.get(0).isCurrentMonth());

        // Second item should be the current month
        assertTrue("Second item must be marked as current month", list.get(1).isCurrentMonth());
        assertTrue("Current month title should contain (This Month)", list.get(1).getDisplayName().contains("(This Month)"));

        // Third item should be last month
        assertFalse("Third item is not current month", list.get(2).isCurrentMonth());
        assertTrue("Last month title should contain (Last Month)", list.get(2).getDisplayName().contains("(Last Month)"));
    }
}
