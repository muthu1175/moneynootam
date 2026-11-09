package com.example.moneynottam.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import androidx.core.content.FileProvider;
import com.example.moneynottam.data.local.AppDatabase;
import com.example.moneynottam.data.local.AutoPayDao;
import com.example.moneynottam.data.local.TransactionDao;
import com.example.moneynottam.data.model.AutoPayRule;
import com.example.moneynottam.data.model.Transaction;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BackupRestoreManager {

    public interface RestoreCallback {
        void onSuccess(int transactionsRestored, int autoPayRulesRestored);
        void onError(String message);
    }

    public static String createBackupJsonSync(Context context) {
        try {
            AppDatabase db = AppDatabase.getDatabase(context);
            TransactionDao txDao = db.transactionDao();
            AutoPayDao apDao = db.autoPayDao();

            List<Transaction> transactions = txDao.getAllTransactionsSync();
            List<AutoPayRule> autoPayRules = apDao.getActiveRulesSync();

            JSONObject backupObj = new JSONObject();
            backupObj.put("app", "MoneyNootam");
            backupObj.put("version", 3);
            backupObj.put("exportTime", System.currentTimeMillis());
            backupObj.put("formattedDate", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));

            // User Info
            UserSessionManager session = new UserSessionManager(context);
            backupObj.put("userName", session.getUserName());
            backupObj.put("userEmail", session.getUserEmail());

            // Transactions Array
            JSONArray txArray = new JSONArray();
            if (transactions != null) {
                for (Transaction t : transactions) {
                    JSONObject tObj = new JSONObject();
                    tObj.put("id", t.getId());
                    tObj.put("title", t.getTitle());
                    tObj.put("amount", t.getAmount());
                    tObj.put("category", t.getCategory());
                    tObj.put("type", t.getType());
                    tObj.put("date", t.getDate());
                    tObj.put("paymentMode", t.getPaymentMode());
                    tObj.put("note", t.getNote());
                    tObj.put("borrowerName", t.getBorrowerName());
                    tObj.put("loanStatus", t.getLoanStatus());
                    tObj.put("settledDate", t.getSettledDate());
                    txArray.put(tObj);
                }
            }
            backupObj.put("transactions", txArray);

            // AutoPay Array
            JSONArray apArray = new JSONArray();
            if (autoPayRules != null) {
                for (AutoPayRule r : autoPayRules) {
                    JSONObject rObj = new JSONObject();
                    rObj.put("id", r.getId());
                    rObj.put("title", r.getTitle());
                    rObj.put("amount", r.getAmount());
                    rObj.put("category", r.getCategory());
                    rObj.put("type", r.getType());
                    rObj.put("frequency", r.getFrequency());
                    rObj.put("active", r.isActive());
                    rObj.put("startDate", r.getStartDate());
                    rObj.put("lastProcessedDate", r.getLastProcessedDate());
                    rObj.put("note", r.getNote());
                    apArray.put(rObj);
                }
            }
            backupObj.put("autopay_rules", apArray);

            return backupObj.toString(2);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void autoRestoreIfEmptyAsync(Context context) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                AppDatabase db = AppDatabase.getDatabase(context);
                int count = db.transactionDao().getTotalTransactionCountSync();
                if (count == 0 && hasLocalSnapshot(context)) {
                    restoreLocalSnapshot(context, null);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    public static void autoSaveLocalSnapshot(Context context) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                String json = createBackupJsonSync(context);
                if (json != null) {
                    File backupDir = new File(context.getExternalFilesDir(null), "backups");
                    if (!backupDir.exists()) backupDir.mkdirs();
                    File snapshotFile = new File(backupDir, "moneynootam_auto_backup.json");
                    try (FileOutputStream fos = new FileOutputStream(snapshotFile)) {
                        fos.write(json.getBytes(StandardCharsets.UTF_8));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    public static boolean hasLocalSnapshot(Context context) {
        File backupDir = new File(context.getExternalFilesDir(null), "backups");
        File snapshotFile = new File(backupDir, "moneynootam_auto_backup.json");
        return snapshotFile.exists() && snapshotFile.length() > 20;
    }

    public static void restoreLocalSnapshot(Context context, RestoreCallback callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                File backupDir = new File(context.getExternalFilesDir(null), "backups");
                File snapshotFile = new File(backupDir, "moneynootam_auto_backup.json");
                if (!snapshotFile.exists()) {
                    if (callback != null) callback.onError("No auto backup snapshot found.");
                    return;
                }

                FileInputStream fis = new FileInputStream(snapshotFile);
                byte[] data = new byte[(int) snapshotFile.length()];
                fis.read(data);
                fis.close();

                String json = new String(data, StandardCharsets.UTF_8);
                restoreBackupFromJsonSync(context, json, callback);
            } catch (Exception e) {
                e.printStackTrace();
                if (callback != null) callback.onError(e.getMessage());
            }
        });
    }

    public static void restoreBackupFromJsonSync(Context context, String jsonString, RestoreCallback callback) {
        try {
            JSONObject backupObj = new JSONObject(jsonString);
            AppDatabase db = AppDatabase.getDatabase(context);
            TransactionDao txDao = db.transactionDao();
            AutoPayDao apDao = db.autoPayDao();

            int txCount = 0;
            if (backupObj.has("transactions")) {
                JSONArray txArray = backupObj.getJSONArray("transactions");
                for (int i = 0; i < txArray.length(); i++) {
                    JSONObject tObj = txArray.getJSONObject(i);
                    Transaction t = new Transaction();
                    t.setTitle(tObj.optString("title"));
                    t.setAmount(tObj.optDouble("amount"));
                    t.setCategory(tObj.optString("category"));
                    t.setType(tObj.optString("type", Transaction.TYPE_EXPENSE));
                    t.setDate(tObj.optLong("date", System.currentTimeMillis()));
                    t.setPaymentMode(tObj.optString("paymentMode", "Cash"));
                    t.setNote(tObj.optString("note", ""));
                    t.setBorrowerName(tObj.optString("borrowerName", ""));
                    t.setLoanStatus(tObj.optString("loanStatus", ""));
                    t.setSettledDate(tObj.optLong("settledDate", 0));
                    txDao.insert(t);
                    txCount++;
                }
            }

            int apCount = 0;
            if (backupObj.has("autopay_rules")) {
                JSONArray apArray = backupObj.getJSONArray("autopay_rules");
                for (int i = 0; i < apArray.length(); i++) {
                    JSONObject rObj = apArray.getJSONObject(i);
                    AutoPayRule r = new AutoPayRule();
                    r.setTitle(rObj.optString("title"));
                    r.setAmount(rObj.optDouble("amount"));
                    r.setCategory(rObj.optString("category", "Gold"));
                    r.setType(rObj.optString("type", Transaction.TYPE_SAVING));
                    r.setFrequency(rObj.optString("frequency", AutoPayRule.FREQ_DAILY));
                    r.setActive(rObj.optBoolean("active", true));
                    r.setStartDate(rObj.optLong("startDate", System.currentTimeMillis()));
                    r.setLastProcessedDate(rObj.optLong("lastProcessedDate", 0));
                    r.setNote(rObj.optString("note", ""));
                    apDao.insert(r);
                    apCount++;
                }
            }

            if (callback != null) {
                callback.onSuccess(txCount, apCount);
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (callback != null) {
                callback.onError("Invalid backup format: " + e.getMessage());
            }
        }
    }
}
