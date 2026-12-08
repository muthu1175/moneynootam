package com.example.moneynottam.utils;

import android.content.Context;
import com.example.moneynottam.data.local.AppDatabase;
import com.example.moneynottam.data.local.AutoPayDao;
import com.example.moneynottam.data.local.TransactionDao;
import com.example.moneynottam.data.model.AutoPayRule;
import com.example.moneynottam.data.model.Transaction;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AutoPayEngine {

    public interface ExecutionCallback {
        void onComplete(int newTransactionsGenerated, double totalAmountDeducted);
    }

    public static void processAutoPayRulesAsync(Context context, ExecutionCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                AppDatabase db = AppDatabase.getDatabase(context);
                AutoPayDao autoPayDao = db.autoPayDao();
                TransactionDao transactionDao = db.transactionDao();

                List<AutoPayRule> activeRules = autoPayDao.getActiveRulesSync();
                if (activeRules == null || activeRules.isEmpty()) {
                    if (callback != null) callback.onComplete(0, 0.0);
                    return;
                }

                int totalCount = 0;
                double totalAmount = 0.0;
                long now = System.currentTimeMillis();
                SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

                for (AutoPayRule rule : activeRules) {
                    if (!rule.isActive() || rule.getAmount() <= 0) continue;

                    if (AutoPayRule.FREQ_DAILY.equalsIgnoreCase(rule.getFrequency())) {
                        Calendar cursor = Calendar.getInstance();
                        if (rule.getLastProcessedDate() > 0) {
                            cursor.setTimeInMillis(rule.getLastProcessedDate());
                            // Advance to the next day
                            cursor.add(Calendar.DAY_OF_YEAR, 1);
                        } else {
                            cursor.setTimeInMillis(rule.getStartDate() > 0 ? rule.getStartDate() : now);
                        }

                        // Normalize cursor to 09:00 AM on that day
                        cursor.set(Calendar.HOUR_OF_DAY, 9);
                        cursor.set(Calendar.MINUTE, 0);
                        cursor.set(Calendar.SECOND, 0);
                        cursor.set(Calendar.MILLISECOND, 0);

                        long lastSuccessfulDate = rule.getLastProcessedDate();

                        // Process all days up to current time (max 30 catch-up days to prevent runaway)
                        int dayCount = 0;
                        while (cursor.getTimeInMillis() <= now && dayCount < 31) {
                            long execTime = cursor.getTimeInMillis();
                            String formattedDay = dateFormat.format(cursor.getTime());

                            String title = rule.getTitle();
                            if (title == null || title.trim().isEmpty()) {
                                title = "Daily " + rule.getCategory() + " AutoPay";
                            }

                            String note = "⚡ AutoPay deduction for " + formattedDay;
                            if (rule.getNote() != null && !rule.getNote().trim().isEmpty()) {
                                note = rule.getNote().trim() + " (" + formattedDay + ")";
                            }

                            Transaction autoTx = new Transaction(
                                    title,
                                    rule.getAmount(),
                                    rule.getCategory(),
                                    Transaction.TYPE_SAVING,
                                    execTime,
                                    "AutoPay",
                                    note
                            );

                            transactionDao.insert(autoTx);
                            totalCount++;
                            totalAmount += rule.getAmount();

                            lastSuccessfulDate = execTime;
                            cursor.add(Calendar.DAY_OF_YEAR, 1);
                            dayCount++;
                        }

                        if (lastSuccessfulDate > rule.getLastProcessedDate()) {
                            rule.setLastProcessedDate(lastSuccessfulDate);
                            autoPayDao.update(rule);
                        }

                    } else if (AutoPayRule.FREQ_MONTHLY.equalsIgnoreCase(rule.getFrequency())) {
                        // Monthly rule processing based on user-selected deductionDay (1-31)
                        Calendar currentCal = Calendar.getInstance();
                        String currentMonthKey = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(currentCal.getTime());

                        String lastMonthKey = "";
                        if (rule.getLastProcessedDate() > 0) {
                            lastMonthKey = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(rule.getLastProcessedDate());
                        }

                        int targetDay = rule.getDeductionDay() >= 1 ? rule.getDeductionDay() : 1;
                        int maxDayInMonth = currentCal.getActualMaximum(Calendar.DAY_OF_MONTH);
                        int effectiveDay = Math.min(targetDay, maxDayInMonth);
                        int todayDay = currentCal.get(Calendar.DAY_OF_MONTH);

                        // If newly created this month after the chosen day, wait for next month's date
                        boolean createdAfterDayThisMonth = false;
                        if (rule.getLastProcessedDate() == 0 && rule.getStartDate() > 0) {
                            Calendar startCal = Calendar.getInstance();
                            startCal.setTimeInMillis(rule.getStartDate());
                            String startMonthKey = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(startCal.getTime());
                            if (currentMonthKey.equals(startMonthKey) && startCal.get(Calendar.DAY_OF_MONTH) > effectiveDay) {
                                createdAfterDayThisMonth = true;
                            }
                        }

                        if (!currentMonthKey.equals(lastMonthKey) && todayDay >= effectiveDay && !createdAfterDayThisMonth) {
                            // First execution for this month on/after scheduled deductionDay
                            long execTime = now;
                            String formattedDay = dateFormat.format(now);
                            String title = rule.getTitle();
                            if (title == null || title.trim().isEmpty()) {
                                title = "Monthly " + rule.getCategory() + " SIP";
                            }

                            String note = "⚡ Monthly AutoPay (" + formatDayOrdinal(targetDay) + ") for " + formattedDay;
                            if (rule.getNote() != null && !rule.getNote().trim().isEmpty()) {
                                note = rule.getNote().trim() + " (" + formattedDay + ")";
                            }

                            Transaction autoTx = new Transaction(
                                    title,
                                    rule.getAmount(),
                                    rule.getCategory(),
                                    Transaction.TYPE_SAVING,
                                    execTime,
                                    "AutoPay",
                                    note
                            );

                            transactionDao.insert(autoTx);
                            totalCount++;
                            totalAmount += rule.getAmount();

                            rule.setLastProcessedDate(execTime);
                            autoPayDao.update(rule);
                        }
                    }
                }

                if (callback != null) {
                    callback.onComplete(totalCount, totalAmount);
                }

            } catch (Exception e) {
                e.printStackTrace();
                if (callback != null) {
                    callback.onComplete(0, 0.0);
                }
            }
        });
    }

    public static String formatDayOrdinal(int day) {
        int safeDay = Math.max(1, Math.min(31, day));
        if (safeDay >= 11 && safeDay <= 13) {
            return safeDay + "th";
        }
        switch (safeDay % 10) {
            case 1: return safeDay + "st";
            case 2: return safeDay + "nd";
            case 3: return safeDay + "rd";
            default: return safeDay + "th";
        }
    }
}
