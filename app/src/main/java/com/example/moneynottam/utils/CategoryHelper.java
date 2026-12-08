package com.example.moneynottam.utils;

import com.example.moneynottam.R;
import java.util.ArrayList;
import java.util.List;

public class CategoryHelper {

    public static class CategoryItem {
        public String name;
        public int iconRes;
        public int colorRes;

        public CategoryItem(String name, int iconRes, int colorRes) {
            this.name = name;
            this.iconRes = iconRes;
            this.colorRes = colorRes;
        }
    }

    public static List<CategoryItem> getExpenseCategories() {
        List<CategoryItem> list = new ArrayList<>();
        list.add(new CategoryItem("Food & Dining", R.drawable.ic_food, R.color.cat_food));
        list.add(new CategoryItem("Transportation", R.drawable.ic_transport, R.color.cat_transport));
        list.add(new CategoryItem("Shopping", R.drawable.ic_shopping, R.color.cat_shopping));
        list.add(new CategoryItem("Bills & Utilities", R.drawable.ic_bills, R.color.cat_bills));
        list.add(new CategoryItem("Entertainment", R.drawable.ic_entertainment, R.color.cat_entertainment));
        list.add(new CategoryItem("Healthcare", R.drawable.ic_health, R.color.cat_health));
        list.add(new CategoryItem("Education", R.drawable.ic_education, R.color.cat_education));
        list.add(new CategoryItem("Other Expense", R.drawable.ic_other, R.color.cat_other));
        return list;
    }

    public static List<CategoryItem> getSavingsCategories() {
        List<CategoryItem> list = new ArrayList<>();
        list.add(new CategoryItem("SIP & Mutual Funds", R.drawable.ic_sip, R.color.cat_sip));
        list.add(new CategoryItem("Gold & Silver", R.drawable.ic_gold, R.color.gold_amber));
        list.add(new CategoryItem("Stocks & Equities", R.drawable.ic_investment, R.color.cat_stocks));
        list.add(new CategoryItem("Fixed Deposit (FD) / RD", R.drawable.ic_wallet, R.color.cat_fd));
        list.add(new CategoryItem("PPF / Gov Schemes", R.drawable.ic_bills, R.color.cat_fd));
        list.add(new CategoryItem("Emergency Fund", R.drawable.ic_savings, R.color.savings_blue));
        list.add(new CategoryItem("Other Savings", R.drawable.ic_savings, R.color.savings_blue));
        return list;
    }

    public static List<CategoryItem> getIncomeCategories() {
        List<CategoryItem> list = new ArrayList<>();
        list.add(new CategoryItem("Salary", R.drawable.ic_salary, R.color.cat_salary));
        list.add(new CategoryItem("Pocket Money", R.drawable.ic_wallet, R.color.income_green));
        list.add(new CategoryItem("Freelance / Side Project", R.drawable.ic_wallet, R.color.cat_transport));
        list.add(new CategoryItem("Investment Returns", R.drawable.ic_sip, R.color.income_green));
        list.add(new CategoryItem("Gifts / Bonus", R.drawable.ic_shopping, R.color.cat_shopping));
        list.add(new CategoryItem("Other Income", R.drawable.ic_other, R.color.income_green));
        return list;
    }

    public static List<CategoryItem> getLentCategories() {
        List<CategoryItem> list = new ArrayList<>();
        list.add(new CategoryItem("Friends & Family", R.drawable.ic_handshake, R.color.lent_orange));
        list.add(new CategoryItem("Emergency Help", R.drawable.ic_health, R.color.warning_amber));
        list.add(new CategoryItem("Group Bill Split", R.drawable.ic_shopping, R.color.cat_transport));
        list.add(new CategoryItem("Office Colleague", R.drawable.ic_person, R.color.lent_purple));
        list.add(new CategoryItem("Other Loan Given", R.drawable.ic_handshake, R.color.lent_orange));
        return list;
    }

    public static List<CategoryItem> getBorrowedCategories() {
        List<CategoryItem> list = new ArrayList<>();
        list.add(new CategoryItem("Safe Keep (Hold)", R.drawable.ic_wallet, R.color.lent_purple));
        list.add(new CategoryItem("Group Trip Pool", R.drawable.ic_transport, R.color.savings_cyan));
        list.add(new CategoryItem("Shared Event / Fest", R.drawable.ic_shopping, R.color.cat_shopping));
        list.add(new CategoryItem("Emergency Borrow", R.drawable.ic_handshake, R.color.lent_purple));
        list.add(new CategoryItem("Other Friend Deposit", R.drawable.ic_person, R.color.lent_purple));
        return list;
    }

    public static int getCategoryIcon(String categoryName) {
        if (categoryName == null) return R.drawable.ic_other;
        switch (categoryName) {
            case "Food & Dining": return R.drawable.ic_food;
            case "Transportation": return R.drawable.ic_transport;
            case "Shopping": return R.drawable.ic_shopping;
            case "Bills & Utilities": return R.drawable.ic_bills;
            case "Entertainment": return R.drawable.ic_entertainment;
            case "Healthcare": return R.drawable.ic_health;
            case "Education": return R.drawable.ic_education;
            case "Salary": return R.drawable.ic_salary;
            case "SIP & Mutual Funds": return R.drawable.ic_sip;
            case "Gold & Silver": return R.drawable.ic_gold;
            case "Stocks & Equities":
            case "Investment":
            case "Investments Return":
            case "Investment Returns": return R.drawable.ic_investment;
            case "Fixed Deposit (FD) / RD":
            case "Pocket Money":
            case "Freelance / Side Project": return R.drawable.ic_wallet;
            case "PPF / Gov Schemes": return R.drawable.ic_bills;
            case "Emergency Fund":
            case "Other Savings": return R.drawable.ic_savings;
            case "Friends & Family":
            case "Other Loan Given": return R.drawable.ic_handshake;
            case "Office Colleague": return R.drawable.ic_person;
            case "Other Friend Deposit": return R.drawable.ic_person;
            case "Safe Keep (Hold)": return R.drawable.ic_wallet;
            case "Group Trip Pool": return R.drawable.ic_transport;
            case "Shared Event / Fest": return R.drawable.ic_shopping;
            case "Emergency Borrow": return R.drawable.ic_handshake;
            case "Group Bill Split": return R.drawable.ic_shopping;
            default: return R.drawable.ic_other;
        }
    }

    public static int getCategoryColor(String categoryName) {
        if (categoryName == null) return R.color.cat_other;
        switch (categoryName) {
            case "Food & Dining": return R.color.cat_food;
            case "Transportation": return R.color.cat_transport;
            case "Shopping": return R.color.cat_shopping;
            case "Bills & Utilities": return R.color.cat_bills;
            case "Entertainment": return R.color.cat_entertainment;
            case "Healthcare": return R.color.cat_health;
            case "Education": return R.color.cat_education;
            case "Salary": return R.color.cat_salary;
            case "Pocket Money": return R.color.income_green;
            case "SIP & Mutual Funds": return R.color.cat_sip;
            case "Gold & Silver": return R.color.gold_amber;
            case "Stocks & Equities": return R.color.cat_stocks;
            case "Fixed Deposit (FD) / RD":
            case "PPF / Gov Schemes": return R.color.cat_fd;
            case "Emergency Fund":
            case "Other Savings": return R.color.savings_blue;
            case "Friends & Family":
            case "Other Loan Given": return R.color.lent_orange;
            case "Emergency Help": return R.color.warning_amber;
            case "Office Colleague":
            case "Safe Keep (Hold)":
            case "Emergency Borrow":
            case "Other Friend Deposit": return R.color.lent_purple;
            case "Group Trip Pool": return R.color.savings_cyan;
            case "Shared Event / Fest": return R.color.cat_shopping;
            case "Group Bill Split": return R.color.cat_transport;
            default: return R.color.cat_other;
        }
    }
}