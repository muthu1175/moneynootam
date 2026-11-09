package com.example.moneynottam.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class UserSessionManager {

    private static final String PREF_NAME = "moneynottam_user_pref";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_CURRENT_USER_NAME = "current_user_name";
    private static final String KEY_CURRENT_USER_EMAIL = "current_user_email";
    private static final String KEY_LAST_RECAP_MONTH = "last_recap_month";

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

        // Auto login newly registered user
        editor.putString(KEY_CURRENT_USER_NAME, name);
        editor.putString(KEY_CURRENT_USER_EMAIL, cleanEmail);
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.apply();
    }

    private void saveUserRecord(String name, String email, String password) {
        editor.putString(PREFIX_NAME + email, name);
        editor.putString(PREFIX_PWD + email, password);
        editor.apply();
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
            editor.putBoolean(KEY_IS_LOGGED_IN, true);
            editor.apply();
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
        }
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.apply();
    }

    public boolean isGoogleAccount() {
        return pref.getBoolean("is_google_login", false);
    }

    public void loginGuest() {
        editor.putString(KEY_CURRENT_USER_NAME, "Guest User");
        editor.putString(KEY_CURRENT_USER_EMAIL, "guest@moneynottam.com");
        editor.putBoolean("is_google_login", false);
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.apply();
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

    public String getLastRecapMonth() {
        return pref.getString(KEY_LAST_RECAP_MONTH, "");
    }

    public void setLastRecapMonth(String yearMonth) {
        editor.putString(KEY_LAST_RECAP_MONTH, yearMonth);
        editor.apply();
    }

    public boolean isRecapNeededForPreviousMonth() {
        String prevMonth = DateUtils.getPreviousMonthKey();
        String lastRecap = getLastRecapMonth();
        return !prevMonth.equals(lastRecap);
    }

    public void logout() {
        editor.putBoolean(KEY_IS_LOGGED_IN, false);
        editor.apply();
    }
}