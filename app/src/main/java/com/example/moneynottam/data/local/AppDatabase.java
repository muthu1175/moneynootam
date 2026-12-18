package com.example.moneynottam.data.local;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.utils.BackupRestoreManager;
import com.example.moneynottam.utils.UserSessionManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Transaction.class, com.example.moneynottam.data.model.AutoPayRule.class}, version = 5, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract TransactionDao transactionDao();
    public abstract AutoPayDao autoPayDao();

    private static final Map<String, AppDatabase> INSTANCES = new HashMap<>();
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public static final androidx.room.migration.Migration MIGRATION_1_2 = new androidx.room.migration.Migration(1, 2) {
        @Override
        public void migrate(@androidx.annotation.NonNull androidx.sqlite.db.SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE transactions ADD COLUMN borrowerName TEXT");
            database.execSQL("ALTER TABLE transactions ADD COLUMN loanStatus TEXT");
            database.execSQL("ALTER TABLE transactions ADD COLUMN settledDate INTEGER NOT NULL DEFAULT 0");
        }
    };

    public static final androidx.room.migration.Migration MIGRATION_2_3 = new androidx.room.migration.Migration(2, 3) {
        @Override
        public void migrate(@androidx.annotation.NonNull androidx.sqlite.db.SupportSQLiteDatabase database) {
            database.execSQL("CREATE TABLE IF NOT EXISTS `autopay_rules` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT, " +
                    "`amount` REAL NOT NULL, " +
                    "`category` TEXT, " +
                    "`type` TEXT, " +
                    "`frequency` TEXT, " +
                    "`active` INTEGER NOT NULL, " +
                    "`startDate` INTEGER NOT NULL, " +
                    "`lastProcessedDate` INTEGER NOT NULL, " +
                    "`note` TEXT)");
        }
    };

    public static final androidx.room.migration.Migration MIGRATION_3_4 = new androidx.room.migration.Migration(3, 4) {
        @Override
        public void migrate(@androidx.annotation.NonNull androidx.sqlite.db.SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE autopay_rules ADD COLUMN deductionDay INTEGER NOT NULL DEFAULT 1");
        }
    };

    public static final androidx.room.migration.Migration MIGRATION_4_5 = new androidx.room.migration.Migration(4, 5) {
        @Override
        public void migrate(@androidx.annotation.NonNull androidx.sqlite.db.SupportSQLiteDatabase database) {
            database.execSQL("ALTER TABLE transactions ADD COLUMN returnedAmount REAL NOT NULL DEFAULT 0.0");
            database.execSQL("ALTER TABLE transactions ADD COLUMN partialHistory TEXT");
            database.execSQL("UPDATE transactions SET returnedAmount = amount WHERE loanStatus = 'SETTLED'");
        }
    };

    public static AppDatabase getDatabase(final Context context) {
        Context appContext = context.getApplicationContext();
        String userKey = UserSessionManager.getSanitizedUserKey(appContext);
        return getDatabaseForUser(appContext, userKey);
    }

    public static AppDatabase getDatabaseForUser(final Context context, final String userKey) {
        Context appContext = context.getApplicationContext();
        String safeKey = (userKey == null || userKey.trim().isEmpty()) ? "default_user" : userKey;
        synchronized (AppDatabase.class) {
            AppDatabase db = INSTANCES.get(safeKey);
            if (db == null) {
                migrateLegacyDatabaseIfEligible(appContext, safeKey);
                String dbName = "moneynottam_db_" + safeKey;
                db = Room.databaseBuilder(appContext, AppDatabase.class, dbName)
                        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                        .fallbackToDestructiveMigration()
                        .build();
                INSTANCES.put(safeKey, db);
            }
            return db;
        }
    }

    private static void migrateLegacyDatabaseIfEligible(Context appContext, String targetUserKey) {
        try {
            UserSessionManager session = new UserSessionManager(appContext);
            if (session.isLegacyDbMigrated()) {
                return;
            }

            File legacyDb = appContext.getDatabasePath("moneynottam_db");
            if (legacyDb == null || !legacyDb.exists()) {
                session.setLegacyDbMigrated(true);
                return;
            }

            // Identify if the current user actually owns the legacy single database
            String currentEmail = session.getUserEmail();
            String snapshotOwnerEmail = BackupRestoreManager.getLegacySnapshotOwnerEmail(appContext);
            boolean shouldMigrate = false;

            if (snapshotOwnerEmail != null && !snapshotOwnerEmail.isEmpty()) {
                if (UserSessionManager.sanitizeUserKey(snapshotOwnerEmail).equals(targetUserKey)) {
                    shouldMigrate = true;
                }
            } else if (session.isLoggedIn() && currentEmail != null && !currentEmail.isEmpty()) {
                shouldMigrate = true;
            }

            if (!shouldMigrate) {
                return;
            }

            String targetDbName = "moneynottam_db_" + targetUserKey;
            File targetDb = appContext.getDatabasePath(targetDbName);
            if (!targetDb.exists()) {
                copyOrMoveFile(legacyDb, targetDb);
                copyOrMoveFile(new File(legacyDb.getPath() + "-wal"), new File(targetDb.getPath() + "-wal"));
                copyOrMoveFile(new File(legacyDb.getPath() + "-shm"), new File(targetDb.getPath() + "-shm"));
                copyOrMoveFile(new File(legacyDb.getPath() + "-journal"), new File(targetDb.getPath() + "-journal"));
            }
            session.setLegacyDbMigrated(true);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void copyOrMoveFile(File src, File dst) {
        if (src == null || !src.exists()) return;
        try {
            if (src.renameTo(dst)) {
                return;
            }
            try (FileInputStream in = new FileInputStream(src);
                 FileOutputStream out = new FileOutputStream(dst)) {
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
            }
            src.delete();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
