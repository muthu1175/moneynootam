package com.example.moneynottam.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.moneynottam.MainActivity;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.databinding.FragmentHomeBinding;
import com.example.moneynottam.ui.adapter.TransactionAdapter;
import com.example.moneynottam.ui.auth.LoginActivity;
import com.example.moneynottam.ui.dialog.AddEditTransactionBottomSheet;
import com.example.moneynottam.ui.dialog.MonthlyRecapDialog;
import com.example.moneynottam.utils.CurrencyUtils;
import com.example.moneynottam.utils.DateUtils;
import com.example.moneynottam.utils.UserSessionManager;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import java.util.List;

public class HomeFragment extends Fragment implements TransactionAdapter.OnTransactionClickListener {

    private FragmentHomeBinding binding;
    private TransactionViewModel viewModel;
    private TransactionAdapter adapter;
    private UserSessionManager sessionManager;

    private boolean isThisMonthOnly = true;

    private androidx.lifecycle.LiveData<Double> currentIncomeLiveData;
    private androidx.lifecycle.LiveData<Double> currentSavingsLiveData;
    private androidx.lifecycle.LiveData<Double> currentExpenseLiveData;
    private androidx.lifecycle.LiveData<Double> currentPendingLentLiveData;
    private androidx.lifecycle.LiveData<Double> currentPendingBorrowedLiveData;
    private androidx.lifecycle.LiveData<Double> currentOpeningBalanceLiveData;
    private androidx.lifecycle.LiveData<List<Transaction>> currentTransactionsLiveData;

    private double monthlyIncome = 0.0;
    private double monthlySavings = 0.0;
    private double monthlyExpense = 0.0;
    private double monthlyPendingLent = 0.0;
    private double totalPendingBorrowed = 0.0;
    private double openingCarryoverBalance = 0.0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);
        sessionManager = new UserSessionManager(requireContext());

        binding.tvUserGreeting.setText("Hello, " + sessionManager.getUserName() + " 👋");

        setupRecyclerView();
        observePeriodData();
        setupLogout();
        setupPeriodToggle();
        checkMonthlyRecap();

        binding.btnBackupRestore.setOnClickListener(v -> {
            com.example.moneynottam.ui.dialog.BackupRestoreBottomSheet.newInstance()
                    .show(getParentFragmentManager(), "BackupRestoreSheet");
        });

        binding.tvSeeAll.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_history);
            }
        });

        binding.cardAskAI.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_chat);
            }
        });

        setupAutoPayCard();
        viewModel.triggerAutoPayCheck(null);
    }

    private void setupAutoPayCard() {
        binding.cardAutoPay.setOnClickListener(v -> {
            com.example.moneynottam.ui.dialog.AutoPayBottomSheet.newInstance()
                    .show(getParentFragmentManager(), "AutoPaySheet");
        });

        viewModel.getAllAutoPayRules().observe(getViewLifecycleOwner(), rules -> {
            if (rules != null && !rules.isEmpty()) {
                int activeCount = 0;
                for (com.example.moneynottam.data.model.AutoPayRule r : rules) {
                    if (r.isActive()) activeCount++;
                }
                if (activeCount > 0) {
                    binding.tvAutoPayCardSubtitle.setText(activeCount + " Active Rule" + (activeCount > 1 ? "s" : "") + " • Automating wealth ➔");
                } else {
                    binding.tvAutoPayCardSubtitle.setText("AutoPay paused • Tap to resume or add new ➔");
                }
            } else {
                binding.tvAutoPayCardSubtitle.setText("Daily automated investments & balance tracking ➔");
            }
        });
    }

    private void checkMonthlyRecap() {
        if (sessionManager.isRecapNeededForPreviousMonth()) {
            long start = DateUtils.getStartOfPreviousMonth();
            long end = DateUtils.getEndOfPreviousMonth();
            String prevMonthName = DateUtils.getPreviousMonthName();
            String prevMonthKey = DateUtils.getPreviousMonthKey();

            viewModel.getMonthlySummaryAsync(start, end, (income, expense, savings, count) -> {
                if (count > 0 || income > 0 || expense > 0 || savings > 0) {
                    MonthlyRecapDialog dialog = MonthlyRecapDialog.newInstance(
                            prevMonthName, income, expense, savings, sessionManager.getUserName()
                    );
                    dialog.show(getParentFragmentManager(), "MonthlyRecapDialog");
                }
                sessionManager.setLastRecapMonth(prevMonthKey);
            });
        }
    }

    private void setupPeriodToggle() {
        binding.btnToggleRange.setOnClickListener(v -> {
            CharSequence[] options = {"This Month (" + DateUtils.getCurrentMonthName() + ")", "All Time"};
            new AlertDialog.Builder(requireContext())
                    .setTitle("Select Dashboard View")
                    .setSingleChoiceItems(options, isThisMonthOnly ? 0 : 1, (dialog, which) -> {
                        isThisMonthOnly = (which == 0);
                        dialog.dismiss();
                        observePeriodData();
                    })
                    .show();
        });
    }

    private void setupLogout() {
        binding.btnProfileLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to sign out?")
                    .setPositiveButton("Logout", (dialog, which) -> {
                        sessionManager.logout();
                        Toast.makeText(requireContext(), "Signed out successfully", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(requireActivity(), LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        requireActivity().finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void setupRecyclerView() {
        adapter = new TransactionAdapter(this);
        binding.rvRecentTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentTransactions.setAdapter(adapter);
    }

    private void observePeriodData() {
        if (currentIncomeLiveData != null) currentIncomeLiveData.removeObservers(getViewLifecycleOwner());
        if (currentSavingsLiveData != null) currentSavingsLiveData.removeObservers(getViewLifecycleOwner());
        if (currentExpenseLiveData != null) currentExpenseLiveData.removeObservers(getViewLifecycleOwner());
        if (currentPendingLentLiveData != null) currentPendingLentLiveData.removeObservers(getViewLifecycleOwner());
        if (currentPendingBorrowedLiveData != null) currentPendingBorrowedLiveData.removeObservers(getViewLifecycleOwner());
        if (currentOpeningBalanceLiveData != null) currentOpeningBalanceLiveData.removeObservers(getViewLifecycleOwner());
        if (currentTransactionsLiveData != null) currentTransactionsLiveData.removeObservers(getViewLifecycleOwner());

        currentPendingBorrowedLiveData = viewModel.getTotalPendingBorrowed();
        currentPendingBorrowedLiveData.observe(getViewLifecycleOwner(), borrowed -> {
            totalPendingBorrowed = borrowed != null ? borrowed : 0.0;
            updateBalanceSubLabel();
        });

        if (isThisMonthOnly) {
            binding.tvActiveMonthBadge.setText("🗓️ " + DateUtils.getCurrentMonthName());
            binding.btnToggleRange.setText("This Month ▾");

            long start = DateUtils.getStartOfMonth();
            long end = DateUtils.getEndOfMonth();

            currentIncomeLiveData = viewModel.getIncomeBetweenDates(start, end);
            currentSavingsLiveData = viewModel.getSavingsBetweenDates(start, end);
            currentExpenseLiveData = viewModel.getExpenseBetweenDates(start, end);
            currentPendingLentLiveData = viewModel.getPendingLentBetweenDates(start, end);
            currentOpeningBalanceLiveData = viewModel.getOpeningBalanceBeforeDate(start);
            currentTransactionsLiveData = viewModel.getTransactionsBetweenDates(start, end);

            currentIncomeLiveData.observe(getViewLifecycleOwner(), inc -> {
                monthlyIncome = inc != null ? inc : 0.0;
                binding.tvTotalIncome.setText("+" + CurrencyUtils.formatRupeeCompact(monthlyIncome));
                updateCalculatedBalance();
            });

            currentSavingsLiveData.observe(getViewLifecycleOwner(), sav -> {
                monthlySavings = sav != null ? sav : 0.0;
                binding.tvTotalSavings.setText(CurrencyUtils.formatRupeeCompact(monthlySavings));
                updateCalculatedBalance();
            });

            currentExpenseLiveData.observe(getViewLifecycleOwner(), exp -> {
                monthlyExpense = exp != null ? exp : 0.0;
                binding.tvTotalExpense.setText("-" + CurrencyUtils.formatRupeeCompact(monthlyExpense));
                updateCalculatedBalance();
            });

            currentPendingLentLiveData.observe(getViewLifecycleOwner(), lent -> {
                monthlyPendingLent = lent != null ? lent : 0.0;
                updateCalculatedBalance();
            });

            currentOpeningBalanceLiveData.observe(getViewLifecycleOwner(), carryover -> {
                openingCarryoverBalance = carryover != null ? carryover : 0.0;
                updateCalculatedBalance();
            });

            currentTransactionsLiveData.observe(getViewLifecycleOwner(), transactions -> {
                if (transactions != null && !transactions.isEmpty()) {
                    adapter.submitList(transactions);
                    binding.rvRecentTransactions.setVisibility(View.VISIBLE);
                    binding.layoutEmptyState.setVisibility(View.GONE);
                } else {
                    adapter.submitList(null);
                    binding.rvRecentTransactions.setVisibility(View.GONE);
                    binding.layoutEmptyState.setVisibility(View.VISIBLE);
                }
            });
        } else {
            binding.tvActiveMonthBadge.setText("🗓️ All Time Summary");
            binding.btnToggleRange.setText("All Time ▾");
            binding.tvBalanceLabel.setText(R.string.available_balance);

            androidx.lifecycle.LiveData<Double> balLive = viewModel.getTotalBalance();
            balLive.observe(getViewLifecycleOwner(), balance -> {
                if (balance != null) {
                    binding.tvTotalBalance.setText(CurrencyUtils.formatRupee(balance));
                } else {
                    binding.tvTotalBalance.setText("₹0.00");
                }
            });

            currentIncomeLiveData = viewModel.getTotalIncome();
            currentIncomeLiveData.observe(getViewLifecycleOwner(), income -> {
                if (income != null) {
                    binding.tvTotalIncome.setText("+" + CurrencyUtils.formatRupeeCompact(income));
                } else {
                    binding.tvTotalIncome.setText("+₹0");
                }
            });

            currentSavingsLiveData = viewModel.getTotalSavings();
            currentSavingsLiveData.observe(getViewLifecycleOwner(), savings -> {
                if (savings != null) {
                    binding.tvTotalSavings.setText(CurrencyUtils.formatRupeeCompact(savings));
                } else {
                    binding.tvTotalSavings.setText("₹0");
                }
            });

            currentExpenseLiveData = viewModel.getTotalExpense();
            currentExpenseLiveData.observe(getViewLifecycleOwner(), expense -> {
                if (expense != null) {
                    binding.tvTotalExpense.setText("-" + CurrencyUtils.formatRupeeCompact(expense));
                } else {
                    binding.tvTotalExpense.setText("-₹0");
                }
            });

            currentTransactionsLiveData = viewModel.getRecentTransactions();
            currentTransactionsLiveData.observe(getViewLifecycleOwner(), transactions -> {
                if (transactions != null && !transactions.isEmpty()) {
                    adapter.submitList(transactions);
                    binding.rvRecentTransactions.setVisibility(View.VISIBLE);
                    binding.layoutEmptyState.setVisibility(View.GONE);
                } else {
                    adapter.submitList(null);
                    binding.rvRecentTransactions.setVisibility(View.GONE);
                    binding.layoutEmptyState.setVisibility(View.VISIBLE);
                }
            });
        }
    }

    private void updateCalculatedBalance() {
        double balance = openingCarryoverBalance + monthlyIncome - monthlyExpense - monthlySavings - monthlyPendingLent;
        binding.tvTotalBalance.setText(CurrencyUtils.formatRupee(balance));
        updateBalanceSubLabel();
    }

    private void updateBalanceSubLabel() {
        if (binding == null) return;
        if (isThisMonthOnly && openingCarryoverBalance > 0 && totalPendingBorrowed > 0) {
            binding.tvBalanceLabel.setText("Incl. " + CurrencyUtils.formatRupeeCompact(openingCarryoverBalance)
                    + " carryover • 💼 Holding " + CurrencyUtils.formatRupeeCompact(totalPendingBorrowed) + " for friends");
        } else if (totalPendingBorrowed > 0) {
            binding.tvBalanceLabel.setText("💼 Holding " + CurrencyUtils.formatRupeeCompact(totalPendingBorrowed) + " safely for friends");
        } else if (isThisMonthOnly && openingCarryoverBalance > 0) {
            binding.tvBalanceLabel.setText("Available to Spend (incl. " + CurrencyUtils.formatRupeeCompact(openingCarryoverBalance) + " from last month)");
        } else {
            binding.tvBalanceLabel.setText(R.string.available_balance);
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
        String friendName = (transaction.getBorrowerName() != null && !transaction.getBorrowerName().trim().isEmpty())
                ? transaction.getBorrowerName().trim()
                : "Friend";
        boolean isBorrowed = Transaction.TYPE_BORROWED.equals(transaction.getType());

        if (Transaction.STATUS_PENDING.equals(transaction.getLoanStatus())) {
            viewModel.markLoanAsSettled(transaction);
            if (isBorrowed) {
                Toast.makeText(requireContext(), "Returned " + CurrencyUtils.formatRupee(transaction.getAmount()) + " back to " + friendName + "! ✅", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Loan from " + friendName + " marked as Returned! " + CurrencyUtils.formatRupee(transaction.getAmount()) + " added back to balance.", Toast.LENGTH_SHORT).show();
            }
        } else {
            viewModel.markLoanAsPending(transaction);
            Toast.makeText(requireContext(), isBorrowed ? "Marked as Holding (To Return)." : "Loan marked as Pending.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            if (sessionManager != null) {
                binding.tvUserGreeting.setText("Hello, " + sessionManager.getUserName() + " 👋");
            }
            if (viewModel != null) {
                viewModel.triggerAutoPayCheck(null);
            }
            observePeriodData();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}