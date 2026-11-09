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
                        // Monthly rule processing
                        Calendar currentCal = Calendar.getInstance();
                        String currentMonthKey = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(currentCal.getTime());

                        String lastMonthKey = "";
                        if (rule.getLastProcessedDate() > 0) {
                            lastMonthKey = new SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(rule.getLastProcessedDate());
                        }

                        if (!currentMonthKey.equals(lastMonthKey)) {
                            // First execution for this month
                            long execTime = now;
                            String formattedDay = dateFormat.format(now);
                            String title = rule.getTitle();
                            if (title == null || title.trim().isEmpty()) {
                                title = "Monthly " + rule.getCategory() + " SIP";
                            }

                            Transaction autoTx = new Transaction(
                                    title,
                                    rule.getAmount(),
                                    rule.getCategory(),
                                    Transaction.TYPE_SAVING,
                                    execTime,
                                    "AutoPay",
                                    "⚡ Monthly SIP AutoPay for " + formattedDay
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
}
