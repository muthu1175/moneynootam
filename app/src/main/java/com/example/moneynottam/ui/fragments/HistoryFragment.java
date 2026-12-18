package com.example.moneynottam.ui.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.databinding.FragmentHistoryBinding;
import com.example.moneynottam.ui.adapter.TransactionAdapter;
import com.example.moneynottam.ui.dialog.AddEditTransactionBottomSheet;
import com.example.moneynottam.ui.dialog.MonthlyAnalysisBottomSheet;
import com.example.moneynottam.utils.CurrencyUtils;
import com.example.moneynottam.utils.DateUtils;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import java.util.ArrayList;
import java.util.List;

public class HistoryFragment extends Fragment implements TransactionAdapter.OnTransactionClickListener {

    private FragmentHistoryBinding binding;
    private TransactionViewModel viewModel;
    private TransactionAdapter adapter;
    private List<Transaction> fullTransactionList = new ArrayList<>();
    private String currentFilterType = "ALL";

    private List<DateUtils.MonthItem> monthItems = new ArrayList<>();
    private int selectedMonthIndex = 1; // Default to "This Month"

    private LiveData<List<Transaction>> activeTransactionsLiveData;
    private double currentMonthIncome = 0.0;
    private double currentMonthExpense = 0.0;
    private double currentMonthSavings = 0.0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        monthItems = DateUtils.getPastMonthsList(24);
        selectedMonthIndex = monthItems.size() > 1 ? 1 : 0; // Default to This Month

        setupRecyclerView();
        setupSearchAndFilter();
        setupMonthSelector();
        loadSelectedMonthData();
    }

    private void setupRecyclerView() {
        adapter = new TransactionAdapter(this);
        binding.rvAllTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAllTransactions.setAdapter(adapter);
    }

    private void setupMonthSelector() {
        binding.btnSelectMonth.setOnClickListener(v -> {
            String[] displayOptions = new String[monthItems.size()];
            for (int i = 0; i < monthItems.size(); i++) {
                displayOptions[i] = monthItems.get(i).getDisplayName();
            }

            new AlertDialog.Builder(requireContext())
                    .setTitle("Select History Period / Month")
                    .setSingleChoiceItems(displayOptions, selectedMonthIndex, (dialog, which) -> {
                        selectedMonthIndex = which;
                        dialog.dismiss();
                        loadSelectedMonthData();
                    })
                    .show();
        });

        binding.btnOpenMonthAnalysis.setOnClickListener(v -> {
            DateUtils.MonthItem selectedMonth = monthItems.get(selectedMonthIndex);
            MonthlyAnalysisBottomSheet sheet = MonthlyAnalysisBottomSheet.newInstance(
                    selectedMonth.getKey(),
                    selectedMonth.getDisplayName(),
                    currentMonthIncome,
                    currentMonthExpense,
                    currentMonthSavings
            );
            sheet.show(getParentFragmentManager(), "MonthlyAnalysisSheet");
        });
    }

    private void loadSelectedMonthData() {
        if (selectedMonthIndex < 0 || selectedMonthIndex >= monthItems.size()) {
            selectedMonthIndex = 0;
        }

        DateUtils.MonthItem selectedMonth = monthItems.get(selectedMonthIndex);

        binding.tvSelectedMonthLabel.setText("Showing: " + selectedMonth.getDisplayName());
        binding.btnSelectMonth.setText(selectedMonth.isCurrentMonth() ? "🗓️ This Month ▾" : selectedMonth.getKey().equals("ALL") ? "🗓️ All Time ▾" : "🗓️ " + selectedMonth.getKey() + " ▾");
        binding.tvBannerMonthTitle.setText("🗓️ " + selectedMonth.getDisplayName() + " Summary");

        if (activeTransactionsLiveData != null) {
            activeTransactionsLiveData.removeObservers(getViewLifecycleOwner());
        }

        if ("ALL".equals(selectedMonth.getKey())) {
            activeTransactionsLiveData = viewModel.getAllTransactions();

            // All time stats
            viewModel.getIncomeBetweenDates(0, Long.MAX_VALUE).observe(getViewLifecycleOwner(), inc -> {
                currentMonthIncome = inc != null ? inc : 0.0;
                binding.tvBannerIncome.setText("+" + CurrencyUtils.formatRupeeCompact(currentMonthIncome));
                updateBannerNet();
            });

            viewModel.getExpenseBetweenDates(0, Long.MAX_VALUE).observe(getViewLifecycleOwner(), exp -> {
                currentMonthExpense = exp != null ? exp : 0.0;
                binding.tvBannerExpense.setText("-" + CurrencyUtils.formatRupeeCompact(currentMonthExpense));
                updateBannerNet();
            });

            viewModel.getSavingsBetweenDates(0, Long.MAX_VALUE).observe(getViewLifecycleOwner(), sav -> {
                currentMonthSavings = sav != null ? sav : 0.0;
                binding.tvBannerSavings.setText(CurrencyUtils.formatRupeeCompact(currentMonthSavings));
                updateBannerNet();
            });
        } else {
            long start = selectedMonth.getStartTimestamp();
            long end = selectedMonth.getEndTimestamp();

            activeTransactionsLiveData = viewModel.getTransactionsBetweenDates(start, end);

            viewModel.getMonthlySummaryAsync(start, end, (income, expense, savings, count) -> {
                currentMonthIncome = income;
                currentMonthExpense = expense;
                currentMonthSavings = savings;

                binding.tvBannerIncome.setText("+" + CurrencyUtils.formatRupeeCompact(currentMonthIncome));
                binding.tvBannerExpense.setText("-" + CurrencyUtils.formatRupeeCompact(currentMonthExpense));
                binding.tvBannerSavings.setText(CurrencyUtils.formatRupeeCompact(currentMonthSavings));
                updateBannerNet();
            });
        }

        activeTransactionsLiveData.observe(getViewLifecycleOwner(), transactions -> {
            fullTransactionList = transactions != null ? transactions : new ArrayList<>();
            applyFilter();
        });
    }

    private void updateBannerNet() {
        double net = currentMonthIncome - currentMonthExpense - currentMonthSavings;
        if (net >= 0) {
            binding.tvBannerNet.setText("+" + CurrencyUtils.formatRupeeCompact(net));
            binding.tvBannerNet.setTextColor(requireContext().getColor(R.color.income_green));
        } else {
            binding.tvBannerNet.setText(CurrencyUtils.formatRupeeCompact(net));
            binding.tvBannerNet.setTextColor(requireContext().getColor(R.color.expense_red));
        }
    }

    private void setupSearchAndFilter() {
        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s != null ? s.toString().trim() : "";
                binding.btnClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnClearSearch.setOnClickListener(v -> binding.etSearch.setText(""));

        binding.chipGroupHistoryFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                int id = checkedIds.get(0);
                if (id == R.id.chipFilterSaving) {
                    currentFilterType = Transaction.TYPE_SAVING;
                } else if (id == R.id.chipFilterExpense) {
                    currentFilterType = Transaction.TYPE_EXPENSE;
                } else if (id == R.id.chipFilterLent) {
                    currentFilterType = Transaction.TYPE_LENT;
                } else if (id == R.id.chipFilterBorrowed) {
                    currentFilterType = Transaction.TYPE_BORROWED;
                } else if (id == R.id.chipFilterIncome) {
                    currentFilterType = Transaction.TYPE_INCOME;
                } else {
                    currentFilterType = "ALL";
                }
                applyFilter();
            }
        });
    }

    private void applyFilter() {
        String searchQuery = binding.etSearch.getText() != null ? binding.etSearch.getText().toString().trim().toLowerCase() : "";
        List<Transaction> filteredList = new ArrayList<>();

        for (Transaction t : fullTransactionList) {
            boolean typeMatches = "ALL".equals(currentFilterType) || currentFilterType.equals(t.getType());
            if (!typeMatches) continue;

            if (searchQuery.isEmpty()) {
                filteredList.add(t);
            } else {
                String title = t.getTitle() != null ? t.getTitle().toLowerCase() : "";
                String note = t.getNote() != null ? t.getNote().toLowerCase() : "";
                String category = t.getCategory() != null ? t.getCategory().toLowerCase() : "";
                String borrower = t.getBorrowerName() != null ? t.getBorrowerName().toLowerCase() : "";

                if (title.contains(searchQuery) || note.contains(searchQuery) || category.contains(searchQuery) || borrower.contains(searchQuery)) {
                    filteredList.add(t);
                }
            }
        }

        if (Transaction.TYPE_BORROWED.equals(currentFilterType) || Transaction.TYPE_LENT.equals(currentFilterType)) {
            java.util.Collections.sort(filteredList, (a, b) -> {
                boolean aPending = Transaction.STATUS_PENDING.equals(a.getLoanStatus()) || a.getLoanStatus() == null;
                boolean bPending = Transaction.STATUS_PENDING.equals(b.getLoanStatus()) || b.getLoanStatus() == null;
                if (aPending != bPending) return aPending ? -1 : 1;
                return Long.compare(b.getDate(), a.getDate());
            });
        }

        if (filteredList.isEmpty()) {
            adapter.submitList(null);
            binding.rvAllTransactions.setVisibility(View.GONE);
            binding.layoutHistoryEmpty.setVisibility(View.VISIBLE);
        } else {
            adapter.submitList(filteredList);
            binding.rvAllTransactions.setVisibility(View.VISIBLE);
            binding.layoutHistoryEmpty.setVisibility(View.GONE);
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
            com.example.moneynottam.ui.dialog.PartialSettlementBottomSheet.newInstance(transaction)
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
    public void onResume() {
        super.onResume();
        if (binding != null && viewModel != null) {
            loadSelectedMonthData();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
