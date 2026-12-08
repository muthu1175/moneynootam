package com.example.moneynottam.ui.dialog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.AutoPayRule;
import com.example.moneynottam.databinding.DialogAddAutopayBinding;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class AddEditAutoPayBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_RULE = "arg_rule";
    private DialogAddAutopayBinding binding;
    private TransactionViewModel viewModel;
    private AutoPayRule existingRule;

    private String selectedCategory = "Gold";
    private String selectedFrequency = AutoPayRule.FREQ_DAILY;
    private int selectedDeductionDay = 1;

    public static AddEditAutoPayBottomSheet newInstance(@Nullable AutoPayRule rule) {
        AddEditAutoPayBottomSheet sheet = new AddEditAutoPayBottomSheet();
        if (rule != null) {
            Bundle args = new Bundle();
            args.putSerializable(ARG_RULE, rule);
            sheet.setArguments(args);
        }
        return sheet;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            existingRule = (AutoPayRule) getArguments().getSerializable(ARG_RULE);
        }
    }

    @NonNull
    @Override
    public android.app.Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        com.google.android.material.bottomsheet.BottomSheetDialog dialog = 
                (com.google.android.material.bottomsheet.BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(d -> {
            com.google.android.material.bottomsheet.BottomSheetDialog sheetDialog = (com.google.android.material.bottomsheet.BottomSheetDialog) d;
            android.widget.FrameLayout bottomSheet = sheetDialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                com.google.android.material.bottomsheet.BottomSheetBehavior<View> behavior = com.google.android.material.bottomsheet.BottomSheetBehavior.from(bottomSheet);
                behavior.setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogAddAutopayBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        setupChips();
        setupMonthlyDayPicker();
        setupQuickAmounts();
        populateExistingData();
        setupListeners();
    }

    private void setupQuickAmounts() {
        binding.btnQuick10.setOnClickListener(v -> setQuickAmount("10"));
        binding.btnQuick20.setOnClickListener(v -> setQuickAmount("20"));
        binding.btnQuick50.setOnClickListener(v -> setQuickAmount("50"));
        binding.btnQuick100.setOnClickListener(v -> setQuickAmount("100"));
        binding.btnQuick500.setOnClickListener(v -> setQuickAmount("500"));
        binding.btnQuick1000.setOnClickListener(v -> setQuickAmount("1000"));

        binding.etAmount.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilAmount.setError(null);
            }
            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void setQuickAmount(String amount) {
        binding.etAmount.setText(amount);
        binding.etAmount.setSelection(amount.length());
        binding.tilAmount.setError(null);
    }

    private void setupChips() {
        binding.chipGroupCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int id = checkedIds.get(0);
                if (id == R.id.chipGold) {
                    selectedCategory = "Gold";
                    if (existingRule == null) binding.etTitle.setText("Daily Digital Gold");
                } else if (id == R.id.chipSilver) {
                    selectedCategory = "Silver";
                    if (existingRule == null) binding.etTitle.setText("Daily Digital Silver");
                } else if (id == R.id.chipSip) {
                    selectedCategory = "SIP";
                    if (existingRule == null) binding.etTitle.setText("Mutual Fund SIP");
                } else if (id == R.id.chipStocks) {
                    selectedCategory = "Stocks";
                    if (existingRule == null) binding.etTitle.setText("Daily Stock Accumulation");
                } else if (id == R.id.chipFd) {
                    selectedCategory = "Fixed Deposit";
                    if (existingRule == null) binding.etTitle.setText("Recurring Deposit (RD)");
                }
            }
        });

        binding.chipGroupFrequency.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int id = checkedIds.get(0);
                if (id == R.id.chipDaily) {
                    selectedFrequency = AutoPayRule.FREQ_DAILY;
                    binding.layoutMonthlyDay.setVisibility(View.GONE);
                } else if (id == R.id.chipMonthly) {
                    selectedFrequency = AutoPayRule.FREQ_MONTHLY;
                    binding.layoutMonthlyDay.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void setupMonthlyDayPicker() {
        binding.btnDay1.setOnClickListener(v -> setSelectedMonthlyDay(1));
        binding.btnDay5.setOnClickListener(v -> setSelectedMonthlyDay(5));
        binding.btnDay10.setOnClickListener(v -> setSelectedMonthlyDay(10));
        binding.btnDay15.setOnClickListener(v -> setSelectedMonthlyDay(15));
        binding.btnPickCustomDay.setOnClickListener(v -> showDayPickerDialog());
        updateMonthlyDayText();
    }

    private void setSelectedMonthlyDay(int day) {
        selectedDeductionDay = Math.max(1, Math.min(31, day));
        updateMonthlyDayText();
    }

    private void updateMonthlyDayText() {
        String ord = com.example.moneynottam.utils.AutoPayEngine.formatDayOrdinal(selectedDeductionDay);
        binding.btnPickCustomDay.setText("🗓️ Day: " + ord + " ▾");
        binding.tvMonthlyDayLabel.setText("Deduct on: " + ord + " of every month");
    }

    private void showDayPickerDialog() {
        String[] dayLabels = new String[31];
        for (int i = 0; i < 31; i++) {
            dayLabels[i] = com.example.moneynottam.utils.AutoPayEngine.formatDayOrdinal(i + 1) + " of every month";
        }
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Select Monthly Deduction Date")
                .setSingleChoiceItems(dayLabels, selectedDeductionDay - 1, (dialog, which) -> {
                    setSelectedMonthlyDay(which + 1);
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void populateExistingData() {
        if (existingRule != null) {
            binding.tvSheetTitle.setText("✏️ Edit AutoPay Rule");
            binding.etTitle.setText(existingRule.getTitle());
            double amt = existingRule.getAmount();
            binding.etAmount.setText(amt == (long) amt ? String.valueOf((long) amt) : String.valueOf(amt));
            binding.etNote.setText(existingRule.getNote());
            binding.btnSaveAutoPay.setText("Update AutoPay Rule");

            selectedCategory = existingRule.getCategory();
            selectedFrequency = existingRule.getFrequency();
            selectedDeductionDay = existingRule.getDeductionDay() >= 1 ? existingRule.getDeductionDay() : 1;
            updateMonthlyDayText();

            if ("Gold".equalsIgnoreCase(selectedCategory)) binding.chipGold.setChecked(true);
            else if ("Silver".equalsIgnoreCase(selectedCategory)) binding.chipSilver.setChecked(true);
            else if ("SIP".equalsIgnoreCase(selectedCategory)) binding.chipSip.setChecked(true);
            else if ("Stocks".equalsIgnoreCase(selectedCategory)) binding.chipStocks.setChecked(true);
            else if ("Fixed Deposit".equalsIgnoreCase(selectedCategory)) binding.chipFd.setChecked(true);

            if (AutoPayRule.FREQ_MONTHLY.equalsIgnoreCase(selectedFrequency)) {
                binding.chipMonthly.setChecked(true);
                binding.layoutMonthlyDay.setVisibility(View.VISIBLE);
            } else {
                binding.chipDaily.setChecked(true);
                binding.layoutMonthlyDay.setVisibility(View.GONE);
            }
        }
    }

    private void setupListeners() {
        binding.btnSaveAutoPay.setOnClickListener(v -> saveAutoPayRule());
    }

    private void saveAutoPayRule() {
        String title = binding.etTitle.getText() != null ? binding.etTitle.getText().toString().trim() : "";
        String amountStr = binding.etAmount.getText() != null ? binding.etAmount.getText().toString().trim() : "";
        String note = binding.etNote.getText() != null ? binding.etNote.getText().toString().trim() : "";

        if (title.isEmpty()) {
            title = (AutoPayRule.FREQ_MONTHLY.equalsIgnoreCase(selectedFrequency) ? "Monthly " : "Daily ")
                    + selectedCategory + " AutoPay";
        }

        if (amountStr.isEmpty()) {
            binding.tilAmount.setError("Please enter amount");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                binding.tilAmount.setError("Amount must be greater than 0");
                return;
            }
        } catch (NumberFormatException e) {
            binding.tilAmount.setError("Invalid amount");
            return;
        }

        if (existingRule != null) {
            existingRule.setTitle(title);
            existingRule.setAmount(amount);
            existingRule.setCategory(selectedCategory);
            existingRule.setFrequency(selectedFrequency);
            existingRule.setDeductionDay(selectedDeductionDay);
            existingRule.setNote(note);
            viewModel.updateAutoPayRule(existingRule);
            Toast.makeText(requireContext(), "AutoPay rule updated!", Toast.LENGTH_SHORT).show();
        } else {
            AutoPayRule newRule = new AutoPayRule(
                    title,
                    amount,
                    selectedCategory,
                    selectedFrequency,
                    System.currentTimeMillis(),
                    note,
                    selectedDeductionDay
            );
            viewModel.insertAutoPayRule(newRule);
            String msg = AutoPayRule.FREQ_MONTHLY.equalsIgnoreCase(selectedFrequency)
                    ? "⚡ Monthly AutoPay set for " + com.example.moneynottam.utils.AutoPayEngine.formatDayOrdinal(selectedDeductionDay) + " of every month!"
                    : "⚡ AutoPay started! Will automatically log " + selectedCategory + " savings daily.";
            Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
        }

        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
