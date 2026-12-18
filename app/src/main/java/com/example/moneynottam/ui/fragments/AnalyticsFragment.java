package com.example.moneynottam.ui.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.CategorySpending;
import com.example.moneynottam.databinding.FragmentAnalyticsBinding;
import com.example.moneynottam.ui.adapter.CategorySpendingAdapter;
import com.example.moneynottam.utils.CategoryHelper;
import com.example.moneynottam.utils.CurrencyUtils;
import com.example.moneynottam.utils.DateUtils;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsFragment extends Fragment {

    private FragmentAnalyticsBinding binding;
    private TransactionViewModel viewModel;
    private CategorySpendingAdapter spendingAdapter;

    private int selectedRangeId = R.id.chipThisMonth;
    private long currentRangeStart = DateUtils.getStartOfMonth();
    private long currentRangeEnd = DateUtils.getEndOfMonth();
    private String currentRangeLabel = DateUtils.getCurrentMonthName();
    private LiveData<List<CategorySpending>> currentExpenseCategoryLiveData;
    private LiveData<Double> currentIncomeLiveData;
    private LiveData<Double> currentSavingsLiveData;
    private LiveData<Double> currentExpenseLiveData;

    private double totalPeriodIncome = 0.0;
    private double totalPeriodSavings = 0.0;
    private double totalPeriodExpense = 0.0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAnalyticsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        setupCharts();
        setupRecyclerView();
        setupTimeFilter();
        loadAnalyticsData();
    }

    private void setupCharts() {
        // Setup PieChart
        PieChart pie = binding.pieChart;
        pie.setDrawHoleEnabled(true);
        pie.setHoleColor(Color.TRANSPARENT);
        pie.setHoleRadius(58f);
        pie.setTransparentCircleRadius(62f);
        pie.setDrawCenterText(true);
        pie.setCenterText("Expenses\nBreakdown");
        pie.setCenterTextSize(14f);
        pie.setCenterTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        pie.getDescription().setEnabled(false);
        pie.setUsePercentValues(true);
        pie.setEntryLabelColor(Color.TRANSPARENT); // Clean look, hide slice labels, use legend

        Legend l = pie.getLegend();
        l.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        l.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        l.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        l.setDrawInside(false);
        l.setWordWrapEnabled(true);
        l.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        l.setTextSize(11f);

        // Setup BarChart (3-pillar: Income, Savings, Expense)
        BarChart bar = binding.barChart;
        bar.getDescription().setEnabled(false);
        bar.setDrawGridBackground(false);
        bar.setDrawBarShadow(false);
        bar.getAxisRight().setEnabled(false);
        bar.getAxisLeft().setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        bar.getAxisLeft().setAxisMinimum(0f);
        bar.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        bar.getXAxis().setDrawGridLines(false);
        bar.getXAxis().setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        bar.getXAxis().setGranularity(1f);
        bar.getXAxis().setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Savings", "Expense"}));
        bar.getLegend().setEnabled(false);

        pie.setOnChartValueSelectedListener(new com.github.mikephil.charting.listener.OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(com.github.mikephil.charting.data.Entry e, com.github.mikephil.charting.highlight.Highlight h) {
                if (e instanceof PieEntry) {
                    String category = ((PieEntry) e).getLabel();
                    openExpenseDetailsSheet(category);
                    pie.highlightValues(null);
                }
            }

            @Override
            public void onNothingSelected() {}
        });

        bar.setOnChartValueSelectedListener(new com.github.mikephil.charting.listener.OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(com.github.mikephil.charting.data.Entry e, com.github.mikephil.charting.highlight.Highlight h) {
                if (Math.round(e.getX()) == 2 && totalPeriodExpense > 0) {
                    openExpenseDetailsSheet(com.example.moneynottam.ui.dialog.CategoryExpenseDetailsBottomSheet.ALL_EXPENSES);
                    bar.highlightValues(null);
                }
            }

            @Override
            public void onNothingSelected() {}
        });
    }

    private void setupRecyclerView() {
        spendingAdapter = new CategorySpendingAdapter();
        spendingAdapter.setOnCategoryClickListener(item -> openExpenseDetailsSheet(item.getCategory()));
        binding.rvCategorySpending.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCategorySpending.setAdapter(spendingAdapter);
    }

    private void openExpenseDetailsSheet(String category) {
        com.example.moneynottam.ui.dialog.CategoryExpenseDetailsBottomSheet
                .newInstance(category, currentRangeLabel, currentRangeStart, currentRangeEnd)
                .show(getParentFragmentManager(), "CategoryExpenseDetailsSheet");
    }

    private DateUtils.MonthItem customSelectedMonth = null;

    private void setupTimeFilter() {
        binding.chipGroupTimeRange.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                selectedRangeId = checkedIds.get(0);
                if (selectedRangeId == R.id.chipPickMonth) {
                    showMonthPicker();
                } else {
                    loadAnalyticsData();
                }
            }
        });
    }

    private void showMonthPicker() {
        List<DateUtils.MonthItem> months = DateUtils.getPastMonthsList(24);
        String[] displayNames = new String[months.size()];
        for (int i = 0; i < months.size(); i++) {
            displayNames[i] = months.get(i).getDisplayName();
        }

        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("Select Month for Analytics")
                .setItems(displayNames, (dialog, which) -> {
                    customSelectedMonth = months.get(which);
                    binding.chipPickMonth.setText("🗓️ " + customSelectedMonth.getKey());
                    loadAnalyticsData();
                })
                .setOnCancelListener(dialog -> {
                    if (customSelectedMonth == null) {
                        binding.chipThisMonth.setChecked(true);
                    }
                })
                .show();
    }

    private void loadAnalyticsData() {
        if (currentExpenseCategoryLiveData != null) {
            currentExpenseCategoryLiveData.removeObservers(getViewLifecycleOwner());
        }
        if (currentIncomeLiveData != null) {
            currentIncomeLiveData.removeObservers(getViewLifecycleOwner());
        }
        if (currentSavingsLiveData != null) {
            currentSavingsLiveData.removeObservers(getViewLifecycleOwner());
        }
        if (currentExpenseLiveData != null) {
            currentExpenseLiveData.removeObservers(getViewLifecycleOwner());
        }

        if (selectedRangeId == R.id.chipThisMonth) {
            currentRangeStart = DateUtils.getStartOfMonth();
            currentRangeEnd = DateUtils.getEndOfMonth();
            currentRangeLabel = DateUtils.getCurrentMonthName();
            currentExpenseCategoryLiveData = viewModel.getCategoryWiseExpensesBetweenDates(currentRangeStart, currentRangeEnd);
            currentIncomeLiveData = viewModel.getIncomeBetweenDates(currentRangeStart, currentRangeEnd);
            currentSavingsLiveData = viewModel.getSavingsBetweenDates(currentRangeStart, currentRangeEnd);
            currentExpenseLiveData = viewModel.getExpenseBetweenDates(currentRangeStart, currentRangeEnd);
        } else if (selectedRangeId == R.id.chipLastMonth) {
            currentRangeStart = DateUtils.getStartOfPreviousMonth();
            currentRangeEnd = DateUtils.getEndOfPreviousMonth();
            currentRangeLabel = DateUtils.getPreviousMonthName();
            currentExpenseCategoryLiveData = viewModel.getCategoryWiseExpensesBetweenDates(currentRangeStart, currentRangeEnd);
            currentIncomeLiveData = viewModel.getIncomeBetweenDates(currentRangeStart, currentRangeEnd);
            currentSavingsLiveData = viewModel.getSavingsBetweenDates(currentRangeStart, currentRangeEnd);
            currentExpenseLiveData = viewModel.getExpenseBetweenDates(currentRangeStart, currentRangeEnd);
        } else if (selectedRangeId == R.id.chipPickMonth && customSelectedMonth != null) {
            if ("ALL".equals(customSelectedMonth.getKey())) {
                currentRangeStart = 0L;
                currentRangeEnd = Long.MAX_VALUE;
                currentRangeLabel = "All Time";
                currentExpenseCategoryLiveData = viewModel.getCategoryWiseExpenses();
                currentIncomeLiveData = viewModel.getTotalIncome();
                currentSavingsLiveData = viewModel.getTotalSavings();
                currentExpenseLiveData = viewModel.getTotalExpense();
            } else {
                currentRangeStart = customSelectedMonth.getStartTimestamp();
                currentRangeEnd = customSelectedMonth.getEndTimestamp();
                currentRangeLabel = customSelectedMonth.getDisplayName();
                currentExpenseCategoryLiveData = viewModel.getCategoryWiseExpensesBetweenDates(currentRangeStart, currentRangeEnd);
                currentIncomeLiveData = viewModel.getIncomeBetweenDates(currentRangeStart, currentRangeEnd);
                currentSavingsLiveData = viewModel.getSavingsBetweenDates(currentRangeStart, currentRangeEnd);
                currentExpenseLiveData = viewModel.getExpenseBetweenDates(currentRangeStart, currentRangeEnd);
            }
        } else if (selectedRangeId == R.id.chipThisWeek) {
            currentRangeStart = DateUtils.getStartOfWeek();
            currentRangeEnd = DateUtils.getEndOfWeek();
            currentRangeLabel = "This Week";
            currentExpenseCategoryLiveData = viewModel.getCategoryWiseExpensesBetweenDates(currentRangeStart, currentRangeEnd);
            currentIncomeLiveData = viewModel.getIncomeBetweenDates(currentRangeStart, currentRangeEnd);
            currentSavingsLiveData = viewModel.getSavingsBetweenDates(currentRangeStart, currentRangeEnd);
            currentExpenseLiveData = viewModel.getExpenseBetweenDates(currentRangeStart, currentRangeEnd);
        } else {
            currentRangeStart = 0L;
            currentRangeEnd = Long.MAX_VALUE;
            currentRangeLabel = "All Time";
            currentExpenseCategoryLiveData = viewModel.getCategoryWiseExpenses();
            currentIncomeLiveData = viewModel.getTotalIncome();
            currentSavingsLiveData = viewModel.getTotalSavings();
            currentExpenseLiveData = viewModel.getTotalExpense();
        }

        currentIncomeLiveData.observe(getViewLifecycleOwner(), inc -> {
            totalPeriodIncome = inc != null ? inc : 0.0;
            updateBarChart();
            updateSavingsRate();
        });

        currentSavingsLiveData.observe(getViewLifecycleOwner(), sav -> {
            totalPeriodSavings = sav != null ? sav : 0.0;
            updateBarChart();
            updateSavingsRate();
        });

        currentExpenseLiveData.observe(getViewLifecycleOwner(), exp -> {
            totalPeriodExpense = exp != null ? exp : 0.0;
            updateBarChart();
        });

        currentExpenseCategoryLiveData.observe(getViewLifecycleOwner(), list -> {
            updatePieChart(list);
            spendingAdapter.setData(list, totalPeriodExpense);
        });
    }

    private void updateSavingsRate() {
        if (totalPeriodIncome > 0) {
            double rate = (totalPeriodSavings / totalPeriodIncome) * 100.0;
            binding.tvSavingsRateValue.setText(String.format(java.util.Locale.getDefault(), "%.1f%%", rate));
            if (rate >= 30.0) {
                binding.tvSavingsMessage.setText("🌟 Outstanding! You're saving >30% of your income into wealth & investments.");
            } else if (rate >= 20.0) {
                binding.tvSavingsMessage.setText("🚀 Great job! You hit the recommended 20% savings rule.");
            } else if (rate > 0.0) {
                binding.tvSavingsMessage.setText("💡 Good start! Aim to invest 20% or more of your salary into SIPs/Gold.");
            } else {
                binding.tvSavingsMessage.setText("🌱 Tip: Start putting a portion of your monthly income into SIPs or Gold to grow wealth.");
            }
        } else if (totalPeriodSavings > 0) {
            binding.tvSavingsRateValue.setText(CurrencyUtils.formatRupeeCompact(totalPeriodSavings));
            binding.tvSavingsMessage.setText("🏆 Wealth built in this period through savings and investments!");
        } else {
            binding.tvSavingsRateValue.setText("0.0%");
            binding.tvSavingsMessage.setText("🌱 Tip: Start putting a portion of your monthly income into SIPs or Gold to grow wealth.");
        }
    }

    private void updatePieChart(List<CategorySpending> list) {
        if (list == null || list.isEmpty() || totalPeriodExpense <= 0) {
            binding.pieChart.setVisibility(View.GONE);
            binding.tvEmptyPie.setVisibility(View.VISIBLE);
            return;
        }

        binding.pieChart.setVisibility(View.VISIBLE);
        binding.tvEmptyPie.setVisibility(View.GONE);

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        for (CategorySpending item : list) {
            entries.add(new PieEntry((float) item.getTotalAmount(), item.getCategory()));
            int colorRes = CategoryHelper.getCategoryColor(item.getCategory());
            colors.add(ContextCompat.getColor(requireContext(), colorRes));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setSliceSpace(3f);
        dataSet.setValueTextSize(11f);
        dataSet.setValueTextColor(Color.WHITE);

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new PercentFormatter(binding.pieChart));

        binding.pieChart.setData(data);
        binding.pieChart.animateY(700);
        binding.pieChart.invalidate();
    }

    private void updateBarChart() {
        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, (float) totalPeriodIncome));
        entries.add(new BarEntry(1, (float) totalPeriodSavings));
        entries.add(new BarEntry(2, (float) totalPeriodExpense));

        BarDataSet dataSet = new BarDataSet(entries, "Financial Summary");
        List<Integer> colors = new ArrayList<>();
        colors.add(ContextCompat.getColor(requireContext(), R.color.income_green));
        colors.add(ContextCompat.getColor(requireContext(), R.color.savings_blue));
        colors.add(ContextCompat.getColor(requireContext(), R.color.expense_red));
        dataSet.setColors(colors);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.5f);

        binding.barChart.setData(data);
        binding.barChart.animateY(700);
        binding.barChart.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && viewModel != null) {
            loadAnalyticsData();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
