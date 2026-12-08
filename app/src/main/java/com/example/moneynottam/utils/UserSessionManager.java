package com.example.moneynottam.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class UserSessionManager {

    private static final String PREF_NAME = "moneynottam_user_pref";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_CURRENT_USER_NAME = "current_user_name";
    private static final String KEY_CURRENT_USER_EMAIL = "current_user_email";
    private static final String KEY_LAST_RECAP_MONTH = "last_recap_month";
    private static final String KEY_LEGACY_DB_MIGRATED = "legacy_db_migrated";

    // Prefix for registered users
    private static final String PREFIX_PWD = "usr_pwd_";
    private static final String PREFIX_NAME = "usr_name_";

    public enum AuthResult {
        SUCCESS,
        NO_ACCOUNT,
        WRONG_PASSWORD
    }

    private final SharedPreferences pref;
    private final SharedPreferences.Editor editor;

    public UserSessionManager(Context context) {
        pref = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();

        // Seed a demo user if not already present
        if (!isEmailRegistered("demo@moneynottam.com")) {
            saveUserRecord("Demo User", "demo@moneynottam.com", "123456");
        }
    }

    public boolean isEmailRegistered(String email) {
        if (email == null) return false;
        String key = PREFIX_PWD + email.toLowerCase().trim();
        return pref.contains(key);
    }

    public void registerUser(String name, String email, String password) {
        String cleanEmail = email.toLowerCase().trim();
        saveUserRecord(name, cleanEmail, password);

        // Auto login newly registered user synchronously so DB switches immediately
        editor.putString(KEY_CURRENT_USER_NAME, name);
        editor.putString(KEY_CURRENT_USER_EMAIL, cleanEmail);
        editor.putBoolean("is_google_login", false);
        editor.remove("current_user_photo");
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.commit();
    }

    private void saveUserRecord(String name, String email, String password) {
        editor.putString(PREFIX_NAME + email, name);
        editor.putString(PREFIX_PWD + email, password);
        editor.commit();
    }

    public AuthResult validateCredentials(String email, String password) {
        String cleanEmail = email.toLowerCase().trim();
        if (!isEmailRegistered(cleanEmail)) {
            return AuthResult.NO_ACCOUNT;
        }

        String savedPassword = pref.getString(PREFIX_PWD + cleanEmail, "");
        if (savedPassword.equals(password)) {
            String savedName = pref.getString(PREFIX_NAME + cleanEmail, "User");
            editor.putString(KEY_CURRENT_USER_NAME, savedName);
            editor.putString(KEY_CURRENT_USER_EMAIL, cleanEmail);
            editor.putBoolean("is_google_login", false);
            editor.remove("current_user_photo");
            editor.putBoolean(KEY_IS_LOGGED_IN, true);
            editor.commit();
            return AuthResult.SUCCESS;
        } else {
            return AuthResult.WRONG_PASSWORD;
        }
    }

    public void loginWithGoogle(String name, String email, String photoUrl) {
        String cleanEmail = (email != null && !email.trim().isEmpty()) ? email.toLowerCase().trim() : "google.user@gmail.com";
        String cleanName = (name != null && !name.trim().isEmpty()) ? name.trim() : "Google User";
        editor.putString(KEY_CURRENT_USER_NAME, cleanName);
        editor.putString(KEY_CURRENT_USER_EMAIL, cleanEmail);
        editor.putBoolean("is_google_login", true);
        if (photoUrl != null) {
            editor.putString("current_user_photo", photoUrl);
        } else {
            editor.remove("current_user_photo");
        }
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.commit();
    }

    public boolean isGoogleAccount() {
        return pref.getBoolean("is_google_login", false);
    }

    public void loginGuest() {
        editor.putString(KEY_CURRENT_USER_NAME, "Guest User");
        editor.putString(KEY_CURRENT_USER_EMAIL, "guest@moneynottam.com");
        editor.putBoolean("is_google_login", false);
        editor.remove("current_user_photo");
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.commit();
    }

    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public String getUserName() {
        return pref.getString(KEY_CURRENT_USER_NAME, "User");
    }

    public String getUserEmail() {
        return pref.getString(KEY_CURRENT_USER_EMAIL, "user@moneynottam.com");
    }

    /**
     * Returns a filesystem- and Room-safe unique key for the current user's email.
     */
    public String getSanitizedUserKey() {
        return sanitizeUserKey(getUserEmail());
    }

    public static String getSanitizedUserKey(Context context) {
        SharedPreferences p = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String email = p.getString(KEY_CURRENT_USER_EMAIL, "user@moneynottam.com");
        return sanitizeUserKey(email);
    }

    public static String sanitizeUserKey(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "default_user";
        }
        String clean = email.toLowerCase(java.util.Locale.ROOT).trim();
        return clean.replaceAll("[^a-z0-9]", "_");
    }

    public String getLastRecapMonth() {
        return pref.getString(KEY_LAST_RECAP_MONTH + "_" + getSanitizedUserKey(), "");
    }

    public void setLastRecapMonth(String yearMonth) {
        editor.putString(KEY_LAST_RECAP_MONTH + "_" + getSanitizedUserKey(), yearMonth);
        editor.apply();
    }

    public boolean isRecapNeededForPreviousMonth() {
        String prevMonth = DateUtils.getPreviousMonthKey();
        String lastRecap = getLastRecapMonth();
        return !prevMonth.equals(lastRecap);
    }

    public boolean isLegacyDbMigrated() {
        return pref.getBoolean(KEY_LEGACY_DB_MIGRATED, false);
    }

    public void setLegacyDbMigrated(boolean migrated) {
        editor.putBoolean(KEY_LEGACY_DB_MIGRATED, migrated);
        editor.commit();
    }

    public void logout() {
        editor.putBoolean(KEY_IS_LOGGED_IN, false);
        editor.putBoolean("is_google_login", false);
        editor.remove("current_user_photo");
        editor.remove(KEY_CURRENT_USER_NAME);
        editor.remove(KEY_CURRENT_USER_EMAIL);
        editor.commit();
    }
}