package com.example.moneynottam.ui.dialog;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.moneynottam.databinding.DialogMonthlyAnalysisBinding;
import com.example.moneynottam.utils.CurrencyUtils;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.Locale;

public class MonthlyAnalysisBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_MONTH_KEY = "arg_month_key";
    private static final String ARG_MONTH_TITLE = "arg_month_title";
    private static final String ARG_INCOME = "arg_income";
    private static final String ARG_EXPENSE = "arg_expense";
    private static final String ARG_SAVINGS = "arg_savings";

    private DialogMonthlyAnalysisBinding binding;
    private SharedPreferences notesPrefs;

    public static MonthlyAnalysisBottomSheet newInstance(String monthKey, String monthTitle, double income, double expense, double savings) {
        MonthlyAnalysisBottomSheet sheet = new MonthlyAnalysisBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_MONTH_KEY, monthKey);
        args.putString(ARG_MONTH_TITLE, monthTitle);
        args.putDouble(ARG_INCOME, income);
        args.putDouble(ARG_EXPENSE, expense);
        args.putDouble(ARG_SAVINGS, savings);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogMonthlyAnalysisBinding.inflate(inflater, container, false);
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

        String monthKey = args.getString(ARG_MONTH_KEY, "ALL");
        String monthTitle = args.getString(ARG_MONTH_TITLE, "Monthly Analysis");
        double income = args.getDouble(ARG_INCOME, 0.0);
        double expense = args.getDouble(ARG_EXPENSE, 0.0);
        double savings = args.getDouble(ARG_SAVINGS, 0.0);

        String userKey = com.example.moneynottam.utils.UserSessionManager.getSanitizedUserKey(requireContext());
        notesPrefs = requireContext().getSharedPreferences("moneynottam_month_notes_" + userKey, Context.MODE_PRIVATE);

        binding.tvAnalysisMonthTitle.setText("🗓️ " + monthTitle);
        binding.tvAnalysisIncome.setText("+" + CurrencyUtils.formatRupeeCompact(income));
        binding.tvAnalysisExpense.setText("-" + CurrencyUtils.formatRupeeCompact(expense));
        binding.tvAnalysisSavings.setText(CurrencyUtils.formatRupeeCompact(savings));

        double netSurplus = income - expense - savings;
        if (netSurplus >= 0) {
            binding.tvAnalysisNetSurplus.setText("+" + CurrencyUtils.formatRupee(netSurplus));
        } else {
            binding.tvAnalysisNetSurplus.setText(CurrencyUtils.formatRupee(netSurplus));
        }

        // Financial Insights Calculation
        if (income > 0) {
            double rate = (savings / income) * 100.0;
            if (rate >= 30.0) {
                binding.tvAnalysisBadge.setText(String.format(Locale.getDefault(), "🌟 Master Wealth Builder (Savings Rate: %.1f%%)", rate));
                binding.tvAnalysisInsight.setText(String.format(Locale.getDefault(), "Outstanding performance! You allocated %.1f%% of your total income directly into savings & wealth investments.", rate));
            } else if (rate >= 20.0) {
                binding.tvAnalysisBadge.setText(String.format(Locale.getDefault(), "🏆 Super Saver (Savings Rate: %.1f%%)", rate));
                binding.tvAnalysisInsight.setText(String.format(Locale.getDefault(), "Great financial discipline! You met the 20%% golden wealth rule by saving %.1f%% of income.", rate));
            } else if (rate > 0.0) {
                binding.tvAnalysisBadge.setText(String.format(Locale.getDefault(), "🌱 Growing Investor (Savings Rate: %.1f%%)", rate));
                binding.tvAnalysisInsight.setText(String.format(Locale.getDefault(), "Good start! You invested %.1f%% into assets. Keep building momentum with daily AutoPay.", rate));
            } else {
                binding.tvAnalysisBadge.setText("📊 Expense Focused Month");
                binding.tvAnalysisInsight.setText("You tracked all transactions diligently. Consider activating daily Gold or SIP AutoPay to boost wealth.");
            }
        } else if (savings > 0) {
            binding.tvAnalysisBadge.setText("💎 Wealth Builder");
            binding.tvAnalysisInsight.setText("You accumulated " + CurrencyUtils.formatRupee(savings) + " in investments and savings.");
        } else {
            binding.tvAnalysisBadge.setText("📋 Monthly Financial Snapshot");
            binding.tvAnalysisInsight.setText("Keep tracking your daily expenses and income to maintain a healthy budget balance.");
        }

        // Load saved notes for this month
        String notePrefKey = "note_" + monthKey;
        String savedNote = notesPrefs.getString(notePrefKey, "");
        if (!savedNote.isEmpty()) {
            binding.etMonthNotes.setText(savedNote);
        }

        binding.btnSaveMonthNotes.setOnClickListener(v -> {
            String noteText = binding.etMonthNotes.getText() != null ? binding.etMonthNotes.getText().toString().trim() : "";
            notesPrefs.edit().putString(notePrefKey, noteText).apply();
            Toast.makeText(requireContext(), "Month notes saved for " + monthTitle + " 📝", Toast.LENGTH_SHORT).show();
            dismiss();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
