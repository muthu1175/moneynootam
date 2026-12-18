package com.example.moneynottam.ui.dialog;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.databinding.DialogCategoryExpenseDetailsBinding;
import com.example.moneynottam.ui.adapter.TransactionAdapter;
import com.example.moneynottam.utils.CategoryHelper;
import com.example.moneynottam.utils.CurrencyUtils;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.List;

public class CategoryExpenseDetailsBottomSheet extends BottomSheetDialogFragment
        implements TransactionAdapter.OnTransactionClickListener {

    private static final String ARG_CATEGORY = "arg_category";
    private static final String ARG_PERIOD_LABEL = "arg_period_label";
    private static final String ARG_START_TS = "arg_start_ts";
    private static final String ARG_END_TS = "arg_end_ts";

    public static final String ALL_EXPENSES = "ALL_EXPENSES";

    private DialogCategoryExpenseDetailsBinding binding;
    private TransactionViewModel viewModel;
    private TransactionAdapter adapter;

    public static CategoryExpenseDetailsBottomSheet newInstance(String category, String periodLabel, long startTs, long endTs) {
        CategoryExpenseDetailsBottomSheet sheet = new CategoryExpenseDetailsBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY, category != null ? category : ALL_EXPENSES);
        args.putString(ARG_PERIOD_LABEL, periodLabel != null ? periodLabel : "Selected Period");
        args.putLong(ARG_START_TS, startTs);
        args.putLong(ARG_END_TS, endTs);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogCategoryExpenseDetailsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        Bundle args = getArguments();
        if (args == null) {
            dismiss();
            return;
        }

        String category = args.getString(ARG_CATEGORY, ALL_EXPENSES);
        String periodLabel = args.getString(ARG_PERIOD_LABEL, "Selected Period");
        long startTs = args.getLong(ARG_START_TS, 0L);
        long endTs = args.getLong(ARG_END_TS, Long.MAX_VALUE);

        boolean isAll = ALL_EXPENSES.equals(category);
        binding.tvDetailTitle.setText(isAll ? "All Expenses Breakdown" : category);

        int iconRes = isAll ? R.drawable.ic_expense_arrow : CategoryHelper.getCategoryIcon(category);
        int colorRes = isAll ? R.color.expense_red : CategoryHelper.getCategoryColor(category);
        int color = ContextCompat.getColor(requireContext(), colorRes);
        binding.ivDetailCategoryIcon.setImageResource(iconRes);
        binding.ivDetailCategoryIcon.setImageTintList(ColorStateList.valueOf(color));

        adapter = new TransactionAdapter(this);
        binding.rvCategoryExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCategoryExpenses.setAdapter(adapter);

        LiveData<List<Transaction>> liveData = isAll
                ? viewModel.getExpenseTransactionsBetweenDates(startTs, endTs)
                : viewModel.getExpenseTransactionsByCategoryBetweenDates(category, startTs, endTs);

        liveData.observe(getViewLifecycleOwner(), list -> {
            if (list == null || list.isEmpty()) {
                adapter.submitList(null);
                binding.rvCategoryExpenses.setVisibility(View.GONE);
                binding.tvDetailEmpty.setVisibility(View.VISIBLE);
                binding.tvDetailTotal.setText("-₹0.00");
                binding.tvDetailSubtitle.setText(periodLabel + " • 0 expenses");
            } else {
                double sum = 0.0;
                for (Transaction t : list) {
                    sum += t.getAmount();
                }
                binding.tvDetailTotal.setText("-" + CurrencyUtils.formatRupee(sum));
                binding.tvDetailSubtitle.setText(periodLabel + " • " + list.size() + " expense" + (list.size() > 1 ? "s" : ""));
                binding.rvCategoryExpenses.setVisibility(View.VISIBLE);
                binding.tvDetailEmpty.setVisibility(View.GONE);
                adapter.submitList(list);
            }
        });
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
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
