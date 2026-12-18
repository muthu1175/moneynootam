package com.example.moneynottam.ui.dialog;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.databinding.BottomSheetAddEditTransactionBinding;
import com.example.moneynottam.utils.CategoryHelper;
import com.example.moneynottam.utils.DateUtils;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import java.util.Calendar;
import java.util.List;

public class AddEditTransactionBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_TRANSACTION = "arg_transaction";
    private static final String ARG_INITIAL_TYPE = "arg_initial_type";

    private BottomSheetAddEditTransactionBinding binding;
    private TransactionViewModel viewModel;
    private Transaction existingTransaction;

    private String selectedType = Transaction.TYPE_EXPENSE;
    private String selectedCategory = "";
    private String selectedPaymentMode = "UPI / GPay";
    private String selectedLoanStatus = Transaction.STATUS_PENDING;
    private final Calendar selectedCalendar = Calendar.getInstance();

    public static AddEditTransactionBottomSheet newInstance() {
        return new AddEditTransactionBottomSheet();
    }

    public static AddEditTransactionBottomSheet newInstance(Transaction transaction) {
        AddEditTransactionBottomSheet sheet = new AddEditTransactionBottomSheet();
        if (transaction != null) {
            Bundle args = new Bundle();
            args.putSerializable(ARG_TRANSACTION, transaction);
            sheet.setArguments(args);
        }
        return sheet;
    }

    public static AddEditTransactionBottomSheet newInstanceForType(String initialType) {
        AddEditTransactionBottomSheet sheet = new AddEditTransactionBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_INITIAL_TYPE, initialType);
        sheet.setArguments(args);
        return sheet;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            existingTransaction = (Transaction) getArguments().getSerializable(ARG_TRANSACTION);
            String initType = getArguments().getString(ARG_INITIAL_TYPE);
            if (initType != null) {
                selectedType = initType;
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetAddEditTransactionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        setupTypeToggle();
        setupLoanStatusGroup();
        setupPaymentGroup();
        setupDatePicker();
        setupSaveButton();

        if (existingTransaction != null) {
            populateExistingData();
        } else {
            if (Transaction.TYPE_BORROWED.equals(selectedType)) {
                binding.toggleType.check(R.id.btnBorrowed);
                configureFriendDetailsUi(true);
            } else if (Transaction.TYPE_LENT.equals(selectedType)) {
                binding.toggleType.check(R.id.btnLent);
                configureFriendDetailsUi(false);
            } else if (Transaction.TYPE_INCOME.equals(selectedType)) {
                binding.toggleType.check(R.id.btnIncome);
            } else if (Transaction.TYPE_SAVING.equals(selectedType)) {
                binding.toggleType.check(R.id.btnSaving);
            } else {
                selectedType = Transaction.TYPE_EXPENSE;
                binding.toggleType.check(R.id.btnExpense);
            }
            updateCategoryChips();
            updateDateButtonText();
        }
    }

    private void setupTypeToggle() {
        binding.toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnExpense) {
                    selectedType = Transaction.TYPE_EXPENSE;
                    binding.layoutLentDetails.setVisibility(View.GONE);
                } else if (checkedId == R.id.btnSaving) {
                    selectedType = Transaction.TYPE_SAVING;
                    binding.layoutLentDetails.setVisibility(View.GONE);
                } else if (checkedId == R.id.btnLent) {
                    selectedType = Transaction.TYPE_LENT;
                    configureFriendDetailsUi(false);
                } else if (checkedId == R.id.btnBorrowed) {
                    selectedType = Transaction.TYPE_BORROWED;
                    configureFriendDetailsUi(true);
                } else if (checkedId == R.id.btnIncome) {
                    selectedType = Transaction.TYPE_INCOME;
                    binding.layoutLentDetails.setVisibility(View.GONE);
                }
                updateCategoryChips();
            }
        });
    }

    private void configureFriendDetailsUi(boolean isBorrowedHold) {
        binding.layoutLentDetails.setVisibility(View.VISIBLE);
        if (isBorrowedHold) {
            binding.tilBorrowerName.setHint("Friend's Name (Who kept money with you?)");
            binding.tvLoanStatusLabel.setText("Return Status (Give Back Later):");
            binding.chipLoanPending.setText("⏳ Holding (To Return)");
            binding.chipLoanSettled.setText("✅ Returned to Friend");
        } else {
            binding.tilBorrowerName.setHint(getString(R.string.borrower_name_hint));
            binding.tvLoanStatusLabel.setText("Loan Repayment Status:");
            binding.chipLoanPending.setText(getString(R.string.status_pending));
            binding.chipLoanSettled.setText(getString(R.string.status_settled));
        }
    }

    private void setupLoanStatusGroup() {
        binding.chipGroupLoanStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int id = checkedIds.get(0);
                if (id == R.id.chipLoanSettled) {
                    selectedLoanStatus = Transaction.STATUS_SETTLED;
                } else {
                    selectedLoanStatus = Transaction.STATUS_PENDING;
                }
            }
        });
    }

    private void updateCategoryChips() {
        binding.chipGroupCategory.removeAllViews();
        List<CategoryHelper.CategoryItem> categories;
        if (Transaction.TYPE_INCOME.equals(selectedType)) {
            categories = CategoryHelper.getIncomeCategories();
        } else if (Transaction.TYPE_SAVING.equals(selectedType)) {
            categories = CategoryHelper.getSavingsCategories();
        } else if (Transaction.TYPE_LENT.equals(selectedType)) {
            categories = CategoryHelper.getLentCategories();
        } else if (Transaction.TYPE_BORROWED.equals(selectedType)) {
            categories = CategoryHelper.getBorrowedCategories();
        } else {
            categories = CategoryHelper.getExpenseCategories();
        }

        boolean foundExisting = false;
        for (int i = 0; i < categories.size(); i++) {
            CategoryHelper.CategoryItem item = categories.get(i);
            Chip chip = new Chip(requireContext());
            chip.setText(item.name);
            chip.setCheckable(true);
            chip.setChipIconResource(item.iconRes);
            chip.setChipIconTint(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), item.colorRes)));

            if (selectedCategory.equals(item.name)) {
                chip.setChecked(true);
                foundExisting = true;
            } else if (!foundExisting && i == 0 && (selectedCategory.isEmpty() || existingTransaction == null)) {
                chip.setChecked(true);
                selectedCategory = item.name;
            }

            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedCategory = item.name;
                }
            });

            binding.chipGroupCategory.addView(chip);
        }
    }

    private void setupPaymentGroup() {
        binding.chipGroupPayment.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int id = checkedIds.get(0);
                if (id == R.id.chipUPI) {
                    selectedPaymentMode = "UPI / GPay";
                } else if (id == R.id.chipCash) {
                    selectedPaymentMode = "Cash";
                } else if (id == R.id.chipCard) {
                    selectedPaymentMode = "Credit / Debit Card";
                } else if (id == R.id.chipBank) {
                    selectedPaymentMode = "Bank Transfer";
                }
            }
        });
    }

    private void setupDatePicker() {
        binding.btnPickDateTime.setOnClickListener(v -> {
            int year = selectedCalendar.get(Calendar.YEAR);
            int month = selectedCalendar.get(Calendar.MONTH);
            int day = selectedCalendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePicker = new DatePickerDialog(requireContext(), (view, y, m, d) -> {
                selectedCalendar.set(Calendar.YEAR, y);
                selectedCalendar.set(Calendar.MONTH, m);
                selectedCalendar.set(Calendar.DAY_OF_MONTH, d);

                // Open TimePicker after DatePicker
                int hour = selectedCalendar.get(Calendar.HOUR_OF_DAY);
                int minute = selectedCalendar.get(Calendar.MINUTE);

                TimePickerDialog timePicker = new TimePickerDialog(requireContext(), (tView, h, min) -> {
                    selectedCalendar.set(Calendar.HOUR_OF_DAY, h);
                    selectedCalendar.set(Calendar.MINUTE, min);
                    updateDateButtonText();
                }, hour, minute, false);
                timePicker.show();

            }, year, month, day);
            datePicker.show();
        });
    }

    private void updateDateButtonText() {
        binding.btnPickDateTime.setText("Date: " + DateUtils.formatDate(selectedCalendar.getTimeInMillis()));
    }

    private void populateExistingData() {
        binding.tvSheetTitle.setText(R.string.edit_transaction);
        binding.btnSave.setText(R.string.update);
        binding.btnDelete.setVisibility(View.VISIBLE);

        binding.etTitle.setText(existingTransaction.getTitle());
        binding.etAmount.setText(String.valueOf(existingTransaction.getAmount()));
        if (existingTransaction.getNote() != null) {
            binding.etNote.setText(existingTransaction.getNote());
        }

        selectedType = existingTransaction.getType();
        if (Transaction.TYPE_INCOME.equals(selectedType)) {
            binding.toggleType.check(R.id.btnIncome);
            binding.layoutLentDetails.setVisibility(View.GONE);
        } else if (Transaction.TYPE_SAVING.equals(selectedType)) {
            binding.toggleType.check(R.id.btnSaving);
            binding.layoutLentDetails.setVisibility(View.GONE);
        } else if (Transaction.TYPE_LENT.equals(selectedType) || Transaction.TYPE_BORROWED.equals(selectedType)) {
            if (Transaction.TYPE_BORROWED.equals(selectedType)) {
                binding.toggleType.check(R.id.btnBorrowed);
                configureFriendDetailsUi(true);
            } else {
                binding.toggleType.check(R.id.btnLent);
                configureFriendDetailsUi(false);
            }
            if (existingTransaction.getBorrowerName() != null) {
                binding.etBorrowerName.setText(existingTransaction.getBorrowerName());
            }
            if (Transaction.STATUS_SETTLED.equals(existingTransaction.getLoanStatus())) {
                selectedLoanStatus = Transaction.STATUS_SETTLED;
                binding.chipGroupLoanStatus.check(R.id.chipLoanSettled);
                binding.btnRecordSplitFromEdit.setVisibility(View.GONE);
            } else {
                selectedLoanStatus = Transaction.STATUS_PENDING;
                binding.chipGroupLoanStatus.check(R.id.chipLoanPending);
                binding.btnRecordSplitFromEdit.setVisibility(View.VISIBLE);
                double rem = existingTransaction.getRemainingAmount();
                binding.btnRecordSplitFromEdit.setText("💸 Split Return (Left: " + com.example.moneynottam.utils.CurrencyUtils.formatRupee(rem) + ")");
                binding.btnRecordSplitFromEdit.setOnClickListener(v -> {
                    dismiss();
                    PartialSettlementBottomSheet.newInstance(existingTransaction)
                            .show(getParentFragmentManager(), "PartialSettlementSheet");
                });
            }
        } else {
            binding.toggleType.check(R.id.btnExpense);
            binding.layoutLentDetails.setVisibility(View.GONE);
        }

        selectedCategory = existingTransaction.getCategory();
        updateCategoryChips();

        selectedPaymentMode = existingTransaction.getPaymentMode();
        if ("Cash".equalsIgnoreCase(selectedPaymentMode)) {
            binding.chipGroupPayment.check(R.id.chipCash);
        } else if ("Credit / Debit Card".equalsIgnoreCase(selectedPaymentMode)) {
            binding.chipGroupPayment.check(R.id.chipCard);
        } else if ("Bank Transfer".equalsIgnoreCase(selectedPaymentMode)) {
            binding.chipGroupPayment.check(R.id.chipBank);
        } else {
            binding.chipGroupPayment.check(R.id.chipUPI);
        }

        selectedCalendar.setTimeInMillis(existingTransaction.getDate());
        updateDateButtonText();

        binding.btnDelete.setOnClickListener(v -> showDeleteConfirmation());
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.delete)
                .setMessage(R.string.delete_confirm_msg)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    viewModel.delete(existingTransaction);
                    Toast.makeText(requireContext(), "Transaction deleted", Toast.LENGTH_SHORT).show();
                    dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void setupSaveButton() {
        binding.btnSave.setOnClickListener(v -> {
            String title = binding.etTitle.getText() != null ? binding.etTitle.getText().toString().trim() : "";
            String amountStr = binding.etAmount.getText() != null ? binding.etAmount.getText().toString().trim() : "";
            String note = binding.etNote.getText() != null ? binding.etNote.getText().toString().trim() : "";
            String borrowerName = binding.etBorrowerName.getText() != null ? binding.etBorrowerName.getText().toString().trim() : "";
            
            int checkedLoanId = binding.chipGroupLoanStatus.getCheckedChipId();
            String loanStatus = (checkedLoanId == R.id.chipLoanSettled || Transaction.STATUS_SETTLED.equals(selectedLoanStatus))
                    ? Transaction.STATUS_SETTLED
                    : Transaction.STATUS_PENDING;

            if (title.isEmpty()) {
                if (Transaction.TYPE_LENT.equals(selectedType) && !borrowerName.isEmpty()) {
                    title = "Loan to " + borrowerName;
                } else if (Transaction.TYPE_BORROWED.equals(selectedType) && !borrowerName.isEmpty()) {
                    title = "Held for " + borrowerName;
                } else {
                    binding.tilTitle.setError("Please enter a title");
                    return;
                }
            } else {
                binding.tilTitle.setError(null);
            }

            if (amountStr.isEmpty()) {
                binding.etAmount.setError("Please enter an amount");
                return;
            }

            double amount;
            try {
                amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    binding.etAmount.setError("Amount must be greater than 0");
                    return;
                }
            } catch (NumberFormatException e) {
                binding.etAmount.setError("Invalid amount");
                return;
            }

            if (selectedCategory.isEmpty()) {
                Toast.makeText(requireContext(), "Please select a category", Toast.LENGTH_SHORT).show();
                return;
            }

            long settledDate = Transaction.STATUS_SETTLED.equals(loanStatus) ? System.currentTimeMillis() : 0;

            if (existingTransaction != null) {
                existingTransaction.setTitle(title);
                existingTransaction.setAmount(amount);
                existingTransaction.setType(selectedType);
                existingTransaction.setCategory(selectedCategory);
                existingTransaction.setPaymentMode(selectedPaymentMode);
                existingTransaction.setDate(selectedCalendar.getTimeInMillis());
                existingTransaction.setNote(note);
                if (Transaction.TYPE_LENT.equals(selectedType) || Transaction.TYPE_BORROWED.equals(selectedType)) {
                    existingTransaction.setBorrowerName(borrowerName);
                    existingTransaction.setLoanStatus(loanStatus);
                    existingTransaction.setSettledDate(settledDate);
                    if (Transaction.STATUS_SETTLED.equals(loanStatus)) {
                        existingTransaction.setReturnedAmount(amount);
                    }
                } else {
                    existingTransaction.setBorrowerName(null);
                    existingTransaction.setLoanStatus(null);
                }
                viewModel.update(existingTransaction);
                Toast.makeText(requireContext(), "Transaction updated", Toast.LENGTH_SHORT).show();
            } else {
                Transaction newTransaction;
                if (Transaction.TYPE_LENT.equals(selectedType) || Transaction.TYPE_BORROWED.equals(selectedType)) {
                    newTransaction = new Transaction(
                            title,
                            amount,
                            selectedCategory,
                            selectedType,
                            selectedCalendar.getTimeInMillis(),
                            selectedPaymentMode,
                            note,
                            borrowerName,
                            loanStatus,
                            settledDate
                    );
                } else {
                    newTransaction = new Transaction(
                            title,
                            amount,
                            selectedCategory,
                            selectedType,
                            selectedCalendar.getTimeInMillis(),
                            selectedPaymentMode,
                            note
                    );
                }
                viewModel.insert(newTransaction);
                Toast.makeText(requireContext(), "Transaction saved", Toast.LENGTH_SHORT).show();
            }

            dismiss();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
