package com.example.moneynottam.ui.dialog;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.databinding.DialogFriendMoneyBinding;
import com.example.moneynottam.ui.adapter.TransactionAdapter;
import com.example.moneynottam.utils.CurrencyUtils;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.ArrayList;
import java.util.List;

public class FriendMoneyBottomSheet extends BottomSheetDialogFragment
        implements TransactionAdapter.OnTransactionClickListener {

    private DialogFriendMoneyBinding binding;
    private TransactionViewModel viewModel;
    private TransactionAdapter adapter;
    private List<Transaction> allFriendList = new ArrayList<>();
    private int currentFilterId = R.id.chipFriendPending;

    public static FriendMoneyBottomSheet newInstance() {
        return new FriendMoneyBottomSheet();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(d -> {
            BottomSheetDialog sheetDialog = (BottomSheetDialog) d;
            FrameLayout bottomSheet = sheetDialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogFriendMoneyBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        adapter = new TransactionAdapter(this);
        binding.rvFriendTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFriendTransactions.setAdapter(adapter);

        binding.btnCloseFriendSheet.setOnClickListener(v -> dismiss());

        binding.btnAddFriendHold.setOnClickListener(v -> {
            AddEditTransactionBottomSheet.newInstanceForType(Transaction.TYPE_BORROWED)
                    .show(getParentFragmentManager(), "AddFriendHoldSheet");
        });

        binding.btnAddFriendLent.setOnClickListener(v -> {
            AddEditTransactionBottomSheet.newInstanceForType(Transaction.TYPE_LENT)
                    .show(getParentFragmentManager(), "AddFriendLentSheet");
        });

        binding.chipGroupFriendFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                currentFilterId = checkedIds.get(0);
                applyFilter();
            }
        });

        viewModel.getFriendTransactions().observe(getViewLifecycleOwner(), list -> {
            allFriendList = list != null ? list : new ArrayList<>();
            updateTotals();
            applyFilter();
        });
    }

    private void updateTotals() {
        double pendingHeld = 0.0;
        double pendingLent = 0.0;
        for (Transaction t : allFriendList) {
            boolean isPending = Transaction.STATUS_PENDING.equals(t.getLoanStatus()) || t.getLoanStatus() == null;
            if (!isPending) continue;
            if (Transaction.TYPE_BORROWED.equals(t.getType())) {
                pendingHeld += t.getRemainingAmount();
            } else if (Transaction.TYPE_LENT.equals(t.getType())) {
                pendingLent += t.getRemainingAmount();
            }
        }
        binding.tvTotalHeldSummary.setText(CurrencyUtils.formatRupee(pendingHeld));
        binding.tvTotalLentSummary.setText(CurrencyUtils.formatRupee(pendingLent));
    }

    private void applyFilter() {
        List<Transaction> filtered = new ArrayList<>();
        for (Transaction t : allFriendList) {
            boolean isSettled = Transaction.STATUS_SETTLED.equals(t.getLoanStatus());
            if (currentFilterId == R.id.chipFriendPending) {
                if (!isSettled) filtered.add(t);
            } else if (currentFilterId == R.id.chipFriendHold) {
                if (Transaction.TYPE_BORROWED.equals(t.getType()) && !isSettled) filtered.add(t);
            } else if (currentFilterId == R.id.chipFriendLent) {
                if (Transaction.TYPE_LENT.equals(t.getType()) && !isSettled) filtered.add(t);
            } else if (currentFilterId == R.id.chipFriendSettled) {
                if (isSettled) filtered.add(t);
            }
        }

        if (filtered.isEmpty()) {
            adapter.submitList(null);
            binding.rvFriendTransactions.setVisibility(View.GONE);
            binding.layoutFriendEmpty.setVisibility(View.VISIBLE);
        } else {
            adapter.submitList(filtered);
            binding.rvFriendTransactions.setVisibility(View.VISIBLE);
            binding.layoutFriendEmpty.setVisibility(View.GONE);
        }
    }

    @Override
    public void onTransactionClick(Transaction transaction) {
        AddEditTransactionBottomSheet.newInstance(transaction)
                .show(getParentFragmentManager(), "EditTransactionSheet");
    }

    @Override
    public void onTransactionLongClick(Transaction transaction) {
        onTransactionClick(transaction);
    }

    @Override
    public void onLoanStatusToggle(Transaction transaction) {
        if (Transaction.STATUS_PENDING.equals(transaction.getLoanStatus()) || transaction.getLoanStatus() == null) {
            PartialSettlementBottomSheet.newInstance(transaction)
                    .show(getParentFragmentManager(), "PartialSettlementSheet");
        } else {
            boolean isBorrowed = Transaction.TYPE_BORROWED.equals(transaction.getType());
            String history = transaction.getPartialHistory() != null && !transaction.getPartialHistory().trim().isEmpty()
                    ? "\n\nSplit History:\n" + transaction.getPartialHistory().trim()
                    : "";
            new AlertDialog.Builder(requireContext())
                    .setTitle(isBorrowed ? "Friend Hold Settled ✅" : "Loan Settled ✅")
                    .setMessage("This record is fully settled (" + CurrencyUtils.formatRupee(transaction.getAmount()) + ")." + history)
                    .setPositiveButton("Close", null)
                    .setNeutralButton("Re-open Pending", (d, w) -> {
                        viewModel.markLoanAsPending(transaction);
                        Toast.makeText(requireContext(), isBorrowed ? "Marked as Holding (To Return)." : "Loan marked as Pending.", Toast.LENGTH_SHORT).show();
                    })
                    .show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
