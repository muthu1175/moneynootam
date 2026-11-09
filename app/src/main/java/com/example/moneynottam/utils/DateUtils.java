package com.example.moneynottam.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("hh:mm a", Locale.getDefault());
    private static final SimpleDateFormat MONTH_YEAR_FORMAT = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());

    public static String formatDate(long timestamp) {
        Calendar today = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(timestamp);

        if (today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)) {
            return "Today, " + TIME_FORMAT.format(new Date(timestamp));
        }

        today.add(Calendar.DAY_OF_YEAR, -1);
        if (today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)) {
            return "Yesterday, " + TIME_FORMAT.format(new Date(timestamp));
        }

        return DATE_FORMAT.format(new Date(timestamp)) + " • " + TIME_FORMAT.format(new Date(timestamp));
    }

    public static String formatShortDate(long timestamp) {
        return DATE_FORMAT.format(new Date(timestamp));
    }

    public static String formatMonthYear(long timestamp) {
        return MONTH_YEAR_FORMAT.format(new Date(timestamp));
    }

    public static String getCurrentMonthKey() {
        return new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(new Date());
    }

    public static String getPreviousMonthKey() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, -1);
        return new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(cal.getTime());
    }

    public static String getCurrentMonthName() {
        return new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(new Date());
    }

    public static String getPreviousMonthName() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, -1);
        return new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.getTime());
    }

    public static long getStartOfPreviousMonth() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, -1);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static long getEndOfPreviousMonth() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, -1);
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }

    public static long getStartOfMonth() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static long getEndOfMonth() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH));
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }

    public static long getStartOfWeek() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static long getEndOfWeek() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
        cal.add(Calendar.DAY_OF_WEEK, 6);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }

    public static class MonthItem {
        private final String key;
        private final String displayName;
        private final long startTimestamp;
        private final long endTimestamp;
        private final boolean isCurrentMonth;

        public MonthItem(String key, String displayName, long startTimestamp, long endTimestamp, boolean isCurrentMonth) {
            this.key = key;
            this.displayName = displayName;
            this.startTimestamp = startTimestamp;
            this.endTimestamp = endTimestamp;
            this.isCurrentMonth = isCurrentMonth;
        }

        public String getKey() { return key; }
        public String getDisplayName() { return displayName; }
        public long getStartTimestamp() { return startTimestamp; }
        public long getEndTimestamp() { return endTimestamp; }
        public boolean isCurrentMonth() { return isCurrentMonth; }
    }

    public static java.util.List<MonthItem> getPastMonthsList(int monthsCount) {
        java.util.List<MonthItem> list = new java.util.ArrayList<>();
        list.add(new MonthItem("ALL", "All Time History", 0, Long.MAX_VALUE, false));

        Calendar cal = Calendar.getInstance();
        for (int i = 0; i < monthsCount; i++) {
            Calendar mCal = (Calendar) cal.clone();
            mCal.add(Calendar.MONTH, -i);

            mCal.set(Calendar.DAY_OF_MONTH, 1);
            mCal.set(Calendar.HOUR_OF_DAY, 0);
            mCal.set(Calendar.MINUTE, 0);
            mCal.set(Calendar.SECOND, 0);
            mCal.set(Calendar.MILLISECOND, 0);
            long start = mCal.getTimeInMillis();

            mCal.set(Calendar.DAY_OF_MONTH, mCal.getActualMaximum(Calendar.DAY_OF_MONTH));
            mCal.set(Calendar.HOUR_OF_DAY, 23);
            mCal.set(Calendar.MINUTE, 59);
            mCal.set(Calendar.SECOND, 59);
            mCal.set(Calendar.MILLISECOND, 999);
            long end = mCal.getTimeInMillis();

            String key = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(mCal.getTime());
            String monthName = new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(mCal.getTime());
            String title = (i == 0) ? monthName + " (This Month)" : (i == 1) ? monthName + " (Last Month)" : monthName;

            list.add(new MonthItem(key, title, start, end, i == 0));
        }
        return list;
    }
}
