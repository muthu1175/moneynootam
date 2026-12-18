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

    private List<DateUtils.MonthItem> periodItems;
    private int selectedPeriodIndex = 1; // Default to "This Month"

    private androidx.lifecycle.LiveData<Double> currentIncomeLiveData;
    private androidx.lifecycle.LiveData<Double> currentSavingsLiveData;
    private androidx.lifecycle.LiveData<Double> currentExpenseLiveData;
    private androidx.lifecycle.LiveData<Double> currentPendingLentLiveData;
    private androidx.lifecycle.LiveData<Double> currentPendingBorrowedLiveData;
    private androidx.lifecycle.LiveData<Double> currentTotalBalanceLiveData;
    private androidx.lifecycle.LiveData<List<Transaction>> currentTransactionsLiveData;

    private double monthlyIncome = 0.0;
    private double monthlySavings = 0.0;
    private double monthlyExpense = 0.0;
    private double monthlyPendingLent = 0.0;
    private double totalPendingBorrowed = 0.0;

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

        periodItems = DateUtils.getPastMonthsList(24);
        if (periodItems.size() > 1) {
            selectedPeriodIndex = 1; // This Month
        } else {
            selectedPeriodIndex = 0;
        }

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
        setupFriendMoneyCard();
        viewModel.triggerAutoPayCheck(null);
    }

    private void setupFriendMoneyCard() {
        binding.cardFriendMoney.setOnClickListener(v -> {
            com.example.moneynottam.ui.dialog.FriendMoneyBottomSheet.newInstance()
                    .show(getParentFragmentManager(), "FriendMoneySheet");
        });

        viewModel.getFriendTransactions().observe(getViewLifecycleOwner(), list -> {
            if (binding == null) return;
            double pendingHeld = 0.0;
            double pendingLent = 0.0;
            int pendingCount = 0;
            if (list != null) {
                for (Transaction t : list) {
                    boolean isPending = Transaction.STATUS_PENDING.equals(t.getLoanStatus()) || t.getLoanStatus() == null;
                    if (!isPending) continue;
                    pendingCount++;
                    if (Transaction.TYPE_BORROWED.equals(t.getType())) {
                        pendingHeld += t.getRemainingAmount();
                    } else if (Transaction.TYPE_LENT.equals(t.getType())) {
                        pendingLent += t.getRemainingAmount();
                    }
                }
            }

            if (pendingCount > 0) {
                StringBuilder sb = new StringBuilder();
                if (pendingHeld > 0) sb.append("Hold: ").append(CurrencyUtils.formatRupeeCompact(pendingHeld));
                if (pendingLent > 0) {
                    if (sb.length() > 0) sb.append(" • ");
                    sb.append("Lent: ").append(CurrencyUtils.formatRupeeCompact(pendingLent));
                }
                sb.append(" • Tap to Split / Return ➔");
                binding.tvFriendMoneySubtitle.setText(sb.toString());
            } else {
                binding.tvFriendMoneySubtitle.setText("No pending holds/loans • Tap to add or view ➔");
            }
        });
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
            if (periodItems == null || periodItems.isEmpty()) {
                periodItems = DateUtils.getPastMonthsList(24);
            }
            String[] options = new String[periodItems.size()];
            for (int i = 0; i < periodItems.size(); i++) {
                options[i] = periodItems.get(i).getDisplayName();
            }
            new AlertDialog.Builder(requireContext())
                    .setTitle("Select Dashboard Period / Month")
                    .setSingleChoiceItems(options, selectedPeriodIndex, (dialog, which) -> {
                        selectedPeriodIndex = which;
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
        if (currentTotalBalanceLiveData != null) currentTotalBalanceLiveData.removeObservers(getViewLifecycleOwner());
        if (currentTransactionsLiveData != null) currentTransactionsLiveData.removeObservers(getViewLifecycleOwner());

        if (periodItems == null || periodItems.isEmpty()) {
            periodItems = DateUtils.getPastMonthsList(24);
        }
        if (selectedPeriodIndex < 0 || selectedPeriodIndex >= periodItems.size()) {
            selectedPeriodIndex = periodItems.size() > 1 ? 1 : 0;
        }
        DateUtils.MonthItem selectedPeriod = periodItems.get(selectedPeriodIndex);
        boolean isAllTime = "ALL".equals(selectedPeriod.getKey());

        currentPendingBorrowedLiveData = viewModel.getTotalPendingBorrowed();
        currentPendingBorrowedLiveData.observe(getViewLifecycleOwner(), borrowed -> {
            totalPendingBorrowed = borrowed != null ? borrowed : 0.0;
            updateBalanceSubLabel();
        });

        if (!isAllTime) {
            String badgeTitle = selectedPeriod.isCurrentMonth()
                    ? DateUtils.getCurrentMonthName()
                    : selectedPeriod.getDisplayName().replace(" (Last Month)", "");
            binding.tvActiveMonthBadge.setText("🗓️ " + badgeTitle);
            if (selectedPeriod.isCurrentMonth()) {
                binding.btnToggleRange.setText("This Month ▾");
            } else if (selectedPeriodIndex == 2) {
                binding.btnToggleRange.setText("Last Month ▾");
            } else {
                binding.btnToggleRange.setText(selectedPeriod.getKey() + " ▾");
            }

            long start = selectedPeriod.getStartTimestamp();
            long end = selectedPeriod.getEndTimestamp();

            currentIncomeLiveData = viewModel.getIncomeBetweenDates(start, end);
            currentSavingsLiveData = viewModel.getSavingsBetweenDates(start, end);
            currentExpenseLiveData = viewModel.getExpenseBetweenDates(start, end);
            currentPendingLentLiveData = viewModel.getPendingLentBetweenDates(start, end);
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
            updateBalanceSubLabel();

            currentTotalBalanceLiveData = viewModel.getTotalBalance();
            currentTotalBalanceLiveData.observe(getViewLifecycleOwner(), balance -> {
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
        double balance = monthlyIncome - monthlyExpense - monthlySavings - monthlyPendingLent;
        binding.tvTotalBalance.setText(CurrencyUtils.formatRupee(balance));
        updateBalanceSubLabel();
    }

    private void updateBalanceSubLabel() {
        if (binding == null) return;
        if (totalPendingBorrowed > 0) {
            binding.tvBalanceLabel.setText("💼 Holding " + CurrencyUtils.formatRupeeCompact(totalPendingBorrowed) + " safely for friends");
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