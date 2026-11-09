package com.example.moneynottam.utils;

import java.text.NumberFormat;
import java.util.Locale;

public class CurrencyUtils {

    public static String formatRupee(double amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        String formatted = formatter.format(amount);
        // Clean up any extra default symbols if needed, ensuring clean ₹ formatting
        if (!formatted.startsWith("₹") && !formatted.startsWith("Rs.")) {
            return "₹" + String.format(Locale.getDefault(), "%,.2f", amount);
        }
        return formatted;
    }

    public static String formatRupeeCompact(double amount) {
        if (amount >= 10000000) {
            return String.format(Locale.getDefault(), "₹%.2f Cr", amount / 10000000.0);
        } else if (amount >= 100000) {
            return String.format(Locale.getDefault(), "₹%.2f L", amount / 100000.0);
        } else if (amount >= 1000) {
            return String.format(Locale.getDefault(), "₹%.1f k", amount / 1000.0);
        }
        return formatRupee(amount);
    }
}
