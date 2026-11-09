package com.example.moneynottam.ui.dialog;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.databinding.DialogMonthlyRecapBinding;
import com.example.moneynottam.utils.CurrencyUtils;
import java.util.Locale;

public class MonthlyRecapDialog extends DialogFragment {

    private static final String ARG_MONTH_NAME = "arg_month_name";
    private static final String ARG_INCOME = "arg_income";
    private static final String ARG_EXPENSE = "arg_expense";
    private static final String ARG_SAVINGS = "arg_savings";
    private static final String ARG_USER_NAME = "arg_user_name";

    private DialogMonthlyRecapBinding binding;

    public interface OnRecapActionListener {
        void onStartNewMonthClicked();
        void onAddSalaryClicked();
    }

    private OnRecapActionListener listener;

    public static MonthlyRecapDialog newInstance(String monthName, double income, double expense, double savings, String userName) {
        MonthlyRecapDialog dialog = new MonthlyRecapDialog();
        Bundle args = new Bundle();
        args.putString(ARG_MONTH_NAME, monthName);
        args.putDouble(ARG_INCOME, income);
        args.putDouble(ARG_EXPENSE, expense);
        args.putDouble(ARG_SAVINGS, savings);
        args.putString(ARG_USER_NAME, userName);
        dialog.setArguments(args);
        return dialog;
    }

    public void setOnRecapActionListener(OnRecapActionListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        if (dialog.getWindow() != null) {
            dialog.getWindow().requestFeature(Window.FEATURE_NO_TITLE);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogMonthlyRecapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        if (args == null) {
            dismiss();
            return;
        }

        String monthName = args.getString(ARG_MONTH_NAME, "Last Month");
        double income = args.getDouble(ARG_INCOME, 0.0);
        double expense = args.getDouble(ARG_EXPENSE, 0.0);
        double savings = args.getDouble(ARG_SAVINGS, 0.0);
        String userName = args.getString(ARG_USER_NAME, "there");

        binding.tvRecapGreeting.setText("Congrats, " + userName + "! 🎉");
        binding.tvRecapMonthSubtitle.setText("Here is your financial summary for " + monthName);

        binding.tvRecapIncome.setText("+" + CurrencyUtils.formatRupeeCompact(income));
        binding.tvRecapSavings.setText(CurrencyUtils.formatRupeeCompact(savings));
        binding.tvRecapExpense.setText("-" + CurrencyUtils.formatRupeeCompact(expense));

        double netSurplus = income - expense - savings;
        if (netSurplus >= 0) {
            binding.tvRecapNetBalance.setText("Net Surplus: +" + CurrencyUtils.formatRupee(netSurplus));
        } else {
            binding.tvRecapNetBalance.setText("Net Balance: " + CurrencyUtils.formatRupee(netSurplus));
        }

        // Calculate Savings Rate & Badge
        if (income > 0) {
            double rate = (savings / income) * 100.0;
            if (rate >= 30.0) {
                binding.tvRecapBadge.setText("🌟 Master Wealth Builder");
                binding.tvRecapSavingsRate.setText(String.format(Locale.getDefault(), "Outstanding! You saved %.1f%% of income into assets! 🏆", rate));
            } else if (rate >= 20.0) {
                binding.tvRecapBadge.setText("🏆 Super Saver Badge");
                binding.tvRecapSavingsRate.setText(String.format(Locale.getDefault(), "Great job! You saved %.1f%% meeting the 20%% wealth rule 🚀", rate));
            } else if (rate > 0.0) {
                binding.tvRecapBadge.setText("🌱 Growing Investor");
                binding.tvRecapSavingsRate.setText(String.format(Locale.getDefault(), "Good progress! You invested %.1f%% into your savings. Let's aim for 20%% this month.", rate));
            } else {
                binding.tvRecapBadge.setText("👍 Smart Budgeter");
                binding.tvRecapSavingsRate.setText("You tracked all your expenses diligently last month! Start investing in SIPs or Gold this month.");
            }
        } else if (savings > 0) {
            binding.tvRecapBadge.setText("💎 Dedicated Saver");
            binding.tvRecapSavingsRate.setText("You accumulated " + CurrencyUtils.formatRupee(savings) + " in wealth and investments!");
        } else {
            binding.tvRecapBadge.setText("🚀 Ready for a Fresh Month");
            binding.tvRecapSavingsRate.setText("New month, fresh budget! Let's start tracking and saving from Day 1.");
        }

        binding.btnStartNewMonth.setOnClickListener(v -> {
            dismiss();
            if (listener != null) {
                listener.onStartNewMonthClicked();
            }
        });

        binding.btnAddSalary.setOnClickListener(v -> {
            dismiss();
            if (listener != null) {
                listener.onAddSalaryClicked();
            } else {
                // Open Add transaction directly
                AddEditTransactionBottomSheet.newInstanceForType(Transaction.TYPE_INCOME)
                        .show(getParentFragmentManager(), "AddIncomeFromRecap");
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
