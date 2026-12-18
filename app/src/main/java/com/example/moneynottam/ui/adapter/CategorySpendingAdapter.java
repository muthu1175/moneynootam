package com.example.moneynottam.ui.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.moneynottam.data.model.CategorySpending;
import com.example.moneynottam.databinding.ItemCategorySpendingBinding;
import com.example.moneynottam.utils.CategoryHelper;
import com.example.moneynottam.utils.CurrencyUtils;
import java.util.ArrayList;
import java.util.List;

public class CategorySpendingAdapter extends RecyclerView.Adapter<CategorySpendingAdapter.ViewHolder> {

    public interface OnCategoryClickListener {
        void onCategoryClick(CategorySpending item);
    }

    private final List<CategorySpending> items = new ArrayList<>();
    private double totalExpense = 0.0;
    private OnCategoryClickListener listener;

    public void setOnCategoryClickListener(OnCategoryClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<CategorySpending> newItems, double totalExpense) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        this.totalExpense = totalExpense > 0 ? totalExpense : 1.0; // avoid division by zero
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategorySpendingBinding binding = ItemCategorySpendingBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCategorySpendingBinding binding;

        public ViewHolder(ItemCategorySpendingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(CategorySpending item) {
            Context context = itemView.getContext();

            binding.tvCategoryName.setText(item.getCategory());
            binding.tvCategoryTotal.setText(CurrencyUtils.formatRupee(item.getTotalAmount()));

            int percentage = (int) Math.round((item.getTotalAmount() / totalExpense) * 100.0);
            String countText = item.getTransactionCount() + " transactions (" + percentage + "%) • Tap for details ➔";
            binding.tvTransactionCount.setText(countText);

            int iconRes = CategoryHelper.getCategoryIcon(item.getCategory());
            int colorRes = CategoryHelper.getCategoryColor(item.getCategory());
            int color = ContextCompat.getColor(context, colorRes);

            binding.ivCatIcon.setImageResource(iconRes);
            binding.ivCatIcon.setImageTintList(ColorStateList.valueOf(color));

            binding.pbCategory.setProgress(percentage);
            binding.pbCategory.setProgressTintList(ColorStateList.valueOf(color));

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCategoryClick(item);
                }
            });
        }
    }
}
