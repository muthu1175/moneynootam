package com.example.moneynottam.ui.dialog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.moneynottam.data.model.AutoPayRule;
import com.example.moneynottam.databinding.DialogAutopayManagerBinding;
import com.example.moneynottam.ui.adapter.AutoPayAdapter;
import com.example.moneynottam.utils.CurrencyUtils;
import com.example.moneynottam.viewmodel.TransactionViewModel;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class AutoPayBottomSheet extends BottomSheetDialogFragment implements AutoPayAdapter.OnAutoPayRuleClickListener {

    private DialogAutopayManagerBinding binding;
    private TransactionViewModel viewModel;
    private AutoPayAdapter adapter;

    public static AutoPayBottomSheet newInstance() {
        return new AutoPayBottomSheet();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogAutopayManagerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        setupRecyclerView();
        observeData();
        setupListeners();
    }

    private void setupRecyclerView() {
        adapter = new AutoPayAdapter(this);
        binding.rvAutoPayRules.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvAutoPayRules.setAdapter(adapter);
    }

    private void observeData() {
        viewModel.getAllAutoPayRules().observe(getViewLifecycleOwner(), rules -> {
            if (rules != null && !rules.isEmpty()) {
                adapter.submitList(rules);
                binding.rvAutoPayRules.setVisibility(View.VISIBLE);
                binding.layoutEmptyAutoPay.setVisibility(View.GONE);
            } else {
                adapter.submitList(null);
                binding.rvAutoPayRules.setVisibility(View.GONE);
                binding.layoutEmptyAutoPay.setVisibility(View.VISIBLE);
            }
        });

        viewModel.getTotalDailyAutoPayAmount().observe(getViewLifecycleOwner(), totalDaily -> {
            if (totalDaily != null && totalDaily > 0) {
                binding.tvTotalDailySummary.setText(CurrencyUtils.formatRupee(totalDaily) + " / day");
            } else {
                binding.tvTotalDailySummary.setText("₹0 / day");
            }
        });
    }

    private void setupListeners() {
        binding.btnClose.setOnClickListener(v -> dismiss());

        binding.btnAddAutoPay.setOnClickListener(v -> {
            AddEditAutoPayBottomSheet addSheet = AddEditAutoPayBottomSheet.newInstance(null);
            addSheet.show(getParentFragmentManager(), "AddAutoPaySheet");
        });
    }

    @Override
    public void onToggleActive(AutoPayRule rule) {
        viewModel.toggleAutoPayRule(rule);
        String msg = !rule.isActive()
                ? "AutoPay for " + rule.getTitle() + " resumed."
                : "AutoPay for " + rule.getTitle() + " paused.";
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDeleteRule(AutoPayRule rule) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete AutoPay Rule")
                .setMessage("Are you sure you want to delete '" + rule.getTitle() + "'? Past recorded transactions will not be deleted.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    viewModel.deleteAutoPayRule(rule);
                    Toast.makeText(requireContext(), "Rule deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onEditRule(AutoPayRule rule) {
        AddEditAutoPayBottomSheet editSheet = AddEditAutoPayBottomSheet.newInstance(rule);
        editSheet.show(getParentFragmentManager(), "EditAutoPaySheet");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
