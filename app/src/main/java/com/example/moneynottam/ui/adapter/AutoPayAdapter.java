package com.example.moneynottam.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.AutoPayRule;
import com.example.moneynottam.databinding.ItemAutopayRuleBinding;
import com.example.moneynottam.utils.CategoryHelper;
import com.example.moneynottam.utils.CurrencyUtils;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

public class AutoPayAdapter extends ListAdapter<AutoPayRule, AutoPayAdapter.AutoPayViewHolder> {

    public interface OnAutoPayRuleClickListener {
        void onToggleActive(AutoPayRule rule);
        void onDeleteRule(AutoPayRule rule);
        void onEditRule(AutoPayRule rule);
    }

    private final OnAutoPayRuleClickListener listener;

    private static final DiffUtil.ItemCallback<AutoPayRule> DIFF_CALLBACK = new DiffUtil.ItemCallback<AutoPayRule>() {
        @Override
        public boolean areItemsTheSame(@NonNull AutoPayRule oldItem, @NonNull AutoPayRule newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull AutoPayRule oldItem, @NonNull AutoPayRule newItem) {
            return oldItem.isActive() == newItem.isActive()
                    && Double.compare(oldItem.getAmount(), newItem.getAmount()) == 0
                    && oldItem.getDeductionDay() == newItem.getDeductionDay()
                    && Objects.equals(oldItem.getTitle(), newItem.getTitle())
                    && Objects.equals(oldItem.getFrequency(), newItem.getFrequency())
                    && Objects.equals(oldItem.getCategory(), newItem.getCategory())
                    && oldItem.getLastProcessedDate() == newItem.getLastProcessedDate();
        }
    };

    public AutoPayAdapter(OnAutoPayRuleClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public AutoPayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAutopayRuleBinding binding = ItemAutopayRuleBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new AutoPayViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AutoPayViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class AutoPayViewHolder extends RecyclerView.ViewHolder {
        private final ItemAutopayRuleBinding binding;

        AutoPayViewHolder(ItemAutopayRuleBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(AutoPayRule rule) {
            Context context = itemView.getContext();

            binding.tvAutoPayTitle.setText(rule.getTitle());

            String freqText = AutoPayRule.FREQ_MONTHLY.equalsIgnoreCase(rule.getFrequency())
                    ? "🗓️ Monthly (" + com.example.moneynottam.utils.AutoPayEngine.formatDayOrdinal(rule.getDeductionDay()) + ") • " + rule.getCategory()
                    : "⚡ Daily • " + rule.getCategory();
            binding.tvFrequencyBadge.setText(freqText);

            String amountText = CurrencyUtils.formatRupee(rule.getAmount()) +
                    (AutoPayRule.FREQ_MONTHLY.equalsIgnoreCase(rule.getFrequency()) ? " / mo" : " / day");
            binding.tvAutoPayAmount.setText(amountText);

            if (rule.getLastProcessedDate() > 0) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMM", Locale.getDefault());
                binding.tvLastExecuted.setText("• Last: " + sdf.format(new Date(rule.getLastProcessedDate())));
            } else {
                binding.tvLastExecuted.setText("• Starting today");
            }

            // Category Icon & Color
            int iconRes = CategoryHelper.getCategoryIcon(rule.getCategory());
            int colorRes = CategoryHelper.getCategoryColor(rule.getCategory());
            binding.ivAutoPayIcon.setImageResource(iconRes);
            binding.ivAutoPayIcon.setColorFilter(ContextCompat.getColor(context, colorRes));

            // Active switch state
            binding.switchActive.setOnCheckedChangeListener(null);
            binding.switchActive.setChecked(rule.isActive());
            binding.switchActive.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (listener != null) {
                    listener.onToggleActive(rule);
                }
            });

            binding.btnDeleteRule.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteRule(rule);
                }
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onEditRule(rule);
                }
            });
        }
    }
}
