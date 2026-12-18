package com.example.moneynottam.ui.dialog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.databinding.DialogPartialSettlementBinding;
import com.example.moneynottam.utils.CurrencyUtils;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class PartialSettlementBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_TRANSACTION = "arg_transaction";
    private DialogPartialSettlementBinding binding;
    private TransactionViewModel viewModel;
    private Transaction transaction;

    public static PartialSettlementBottomSheet newInstance(Transaction transaction) {
        PartialSettlementBottomSheet sheet = new PartialSettlementBottomSheet();
        Bundle args = new Bundle();
        args.putSerializable(ARG_TRANSACTION, transaction);
        sheet.setArguments(args);
        return sheet;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            transaction = (Transaction) getArguments().getSerializable(ARG_TRANSACTION);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogPartialSettlementBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (transaction == null) {
            dismiss();
            return;
        }

        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        boolean isBorrowed = Transaction.TYPE_BORROWED.equals(transaction.getType());
        String friendName = (transaction.getBorrowerName() != null && !transaction.getBorrowerName().trim().isEmpty())
                ? transaction.getBorrowerName().trim()
                : "Friend";

        binding.tvSplitSheetTitle.setText(isBorrowed ? "💼 Return Held Money to " + friendName : "🤝 Repayment from " + friendName);
        binding.tvSplitSheetSubtitle.setText(transaction.getTitle() + " • " + transaction.getCategory());

        double total = transaction.getAmount();
        double returned = transaction.getReturnedAmount();
        double remaining = transaction.getRemainingAmount();

        binding.tvSplitTotal.setText(CurrencyUtils.formatRupee(total));
        binding.tvSplitReturned.setText(CurrencyUtils.formatRupee(returned));
        binding.tvSplitRemaining.setText(CurrencyUtils.formatRupee(remaining));
        binding.tvSplitRemaining.setTextColor(ContextCompat.getColor(
                requireContext(), isBorrowed ? R.color.lent_purple : R.color.lent_orange));

        String history = transaction.getPartialHistory();
        if (history != null && !history.trim().isEmpty()) {
            binding.layoutSplitHistory.setVisibility(View.VISIBLE);
            binding.tvSplitHistoryLog.setText(history.trim());
        } else {
            binding.layoutSplitHistory.setVisibility(View.GONE);
        }

        setupQuickButtons(remaining);
        setupActionButtons(friendName, isBorrowed, remaining);
    }

    private void setupQuickButtons(double remaining) {
        binding.btnSplit100.setOnClickListener(v -> fillSplitAmount(Math.min(100.0, remaining)));
        binding.btnSplit500.setOnClickListener(v -> fillSplitAmount(Math.min(500.0, remaining)));
        binding.btnSplitHalf.setOnClickListener(v -> fillSplitAmount(Math.round((remaining / 2.0) * 100.0) / 100.0));
        binding.btnSplitFull.setOnClickListener(v -> fillSplitAmount(remaining));
    }

    private void fillSplitAmount(double val) {
        String text = (val == (long) val) ? String.valueOf((long) val) : String.valueOf(val);
        binding.etSplitAmount.setText(text);
        binding.etSplitAmount.setSelection(text.length());
        binding.tilSplitAmount.setError(null);
    }

    private void setupActionButtons(String friendName, boolean isBorrowed, double remaining) {
        binding.btnRecordSplit.setOnClickListener(v -> {
            String amtStr = binding.etSplitAmount.getText() != null ? binding.etSplitAmount.getText().toString().trim() : "";
            String note = binding.etSplitNote.getText() != null ? binding.etSplitNote.getText().toString().trim() : "";

            if (amtStr.isEmpty()) {
                binding.tilSplitAmount.setError("Enter split amount");
                return;
            }

            double splitAmt;
            try {
                splitAmt = Double.parseDouble(amtStr);
                if (splitAmt <= 0) {
                    binding.tilSplitAmount.setError("Amount must be greater than 0");
                    return;
                }
                if (splitAmt > remaining + 0.01) {
                    binding.tilSplitAmount.setError("Cannot exceed remaining " + CurrencyUtils.formatRupee(remaining));
                    return;
                }
            } catch (NumberFormatException e) {
                binding.tilSplitAmount.setError("Invalid amount");
                return;
            }

            viewModel.recordPartialSettlement(transaction, splitAmt, note);
            double newRemaining = Math.max(0.0, remaining - splitAmt);
            if (newRemaining <= 0.01) {
                Toast.makeText(requireContext(),
                        (isBorrowed ? "Fully returned to " : "Full loan repaid by ") + friendName + "! ✅",
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(),
                        "Recorded " + CurrencyUtils.formatRupee(splitAmt) + " • Balance left: " + CurrencyUtils.formatRupee(newRemaining),
                        Toast.LENGTH_LONG).show();
            }
            dismiss();
        });

        binding.btnMarkFullReturned.setOnClickListener(v -> {
            viewModel.markLoanAsSettled(transaction);
            String msg = isBorrowed
                    ? "Returned " + CurrencyUtils.formatRupee(remaining) + " back to " + friendName + "! ✅"
                    : "Loan from " + friendName + " marked as Returned! " + CurrencyUtils.formatRupee(remaining) + " added back to balance.";
            Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            dismiss();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
