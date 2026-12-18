package com.example.moneynottam.ui.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.example.moneynottam.R;
import com.example.moneynottam.data.model.Transaction;
import com.example.moneynottam.databinding.ItemTransactionBinding;
import com.example.moneynottam.utils.CategoryHelper;
import com.example.moneynottam.utils.CurrencyUtils;
import com.example.moneynottam.utils.DateUtils;

public class TransactionAdapter extends ListAdapter<Transaction, TransactionAdapter.TransactionViewHolder> {

    private final OnTransactionClickListener listener;

    public interface OnTransactionClickListener {
        void onTransactionClick(Transaction transaction);
        void onTransactionLongClick(Transaction transaction);
        default void onLoanStatusToggle(Transaction transaction) {}
    }

    public TransactionAdapter(OnTransactionClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Transaction> DIFF_CALLBACK = new DiffUtil.ItemCallback<Transaction>() {
        @Override
        public boolean areItemsTheSame(@NonNull Transaction oldItem, @NonNull Transaction newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Transaction oldItem, @NonNull Transaction newItem) {
            boolean sameStatus = (oldItem.getLoanStatus() == null && newItem.getLoanStatus() == null) ||
                    (oldItem.getLoanStatus() != null && oldItem.getLoanStatus().equals(newItem.getLoanStatus()));
            boolean sameBorrower = (oldItem.getBorrowerName() == null && newItem.getBorrowerName() == null) ||
                    (oldItem.getBorrowerName() != null && oldItem.getBorrowerName().equals(newItem.getBorrowerName()));
            boolean sameHistory = (oldItem.getPartialHistory() == null && newItem.getPartialHistory() == null) ||
                    (oldItem.getPartialHistory() != null && oldItem.getPartialHistory().equals(newItem.getPartialHistory()));
            return Double.compare(oldItem.getAmount(), newItem.getAmount()) == 0 &&
                    Double.compare(oldItem.getReturnedAmount(), newItem.getReturnedAmount()) == 0 &&
                    oldItem.getTitle().equals(newItem.getTitle()) &&
                    oldItem.getType().equals(newItem.getType()) &&
                    oldItem.getDate() == newItem.getDate() &&
                    oldItem.getCategory().equals(newItem.getCategory()) &&
                    sameStatus &&
                    sameBorrower &&
                    sameHistory;
        }
    };

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTransactionBinding binding = ItemTransactionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TransactionViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class TransactionViewHolder extends RecyclerView.ViewHolder {
        private final ItemTransactionBinding binding;

        public TransactionViewHolder(ItemTransactionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Transaction transaction) {
            Context context = itemView.getContext();

            binding.tvTitle.setText(transaction.getTitle());

            // Subtitle: Category • Payment Mode • Formatted Date (+ Note if present)
            String subtitle = transaction.getCategory() + " • " + transaction.getPaymentMode() +
                    " • " + DateUtils.formatDate(transaction.getDate());
            if (transaction.getNote() != null && !transaction.getNote().trim().isEmpty()) {
                subtitle += "\n📝 " + transaction.getNote().trim();
            }
            binding.tvSubtitle.setText(subtitle);

            // Icon & Color
            int iconRes = CategoryHelper.getCategoryIcon(transaction.getCategory());
            int colorRes = CategoryHelper.getCategoryColor(transaction.getCategory());
            int resolvedColor = ContextCompat.getColor(context, colorRes);

            binding.ivCategoryIcon.setImageResource(iconRes);
            binding.ivCategoryIcon.setImageTintList(ColorStateList.valueOf(resolvedColor));

            // Amount Formatting & Color & Loan Status
            if (Transaction.TYPE_INCOME.equals(transaction.getType())) {
                binding.tvAmount.setText("+" + CurrencyUtils.formatRupee(transaction.getAmount()));
                binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.income_green));
                binding.btnQuickMarkReturned.setVisibility(ViewGroup.GONE);
            } else if (Transaction.TYPE_SAVING.equals(transaction.getType())) {
                binding.tvAmount.setText("₹" + CurrencyUtils.formatRupeeCompact(transaction.getAmount()));
                binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.savings_blue));
                binding.btnQuickMarkReturned.setVisibility(ViewGroup.GONE);
            } else if (Transaction.TYPE_LENT.equals(transaction.getType())) {
                boolean isSettled = Transaction.STATUS_SETTLED.equals(transaction.getLoanStatus());
                String borrower = (transaction.getBorrowerName() != null && !transaction.getBorrowerName().trim().isEmpty())
                        ? transaction.getBorrowerName().trim()
                        : "Friend";

                binding.btnQuickMarkReturned.setVisibility(ViewGroup.VISIBLE);

                if (isSettled) {
                    binding.tvAmount.setText("✓ " + CurrencyUtils.formatRupee(transaction.getAmount()));
                    binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.income_green));
                    binding.tvSubtitle.setText(borrower + " • " + transaction.getCategory() + " • " + DateUtils.formatDate(transaction.getDate()));
                    binding.btnQuickMarkReturned.setText("✅ Returned");
                    binding.btnQuickMarkReturned.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.income_green_light)));
                    binding.btnQuickMarkReturned.setTextColor(ContextCompat.getColor(context, R.color.income_green));
                } else {
                    double remaining = transaction.getRemainingAmount();
                    double returned = transaction.getReturnedAmount();
                    binding.tvAmount.setText("-" + CurrencyUtils.formatRupee(remaining));
                    binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.lent_orange));
                    String splitInfo = returned > 0
                            ? " • Paid " + CurrencyUtils.formatRupeeCompact(returned) + " of " + CurrencyUtils.formatRupeeCompact(transaction.getAmount())
                            : "";
                    binding.tvSubtitle.setText(borrower + " • " + transaction.getCategory() + splitInfo + " • " + DateUtils.formatDate(transaction.getDate()));
                    binding.btnQuickMarkReturned.setText(returned > 0 ? "⏳ " + CurrencyUtils.formatRupeeCompact(remaining) + " Left" : "⏳ Pending / Split");
                    binding.btnQuickMarkReturned.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.lent_orange_light)));
                    binding.btnQuickMarkReturned.setTextColor(ContextCompat.getColor(context, R.color.lent_orange));
                }

                binding.btnQuickMarkReturned.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onLoanStatusToggle(transaction);
                    }
                });
            } else if (Transaction.TYPE_BORROWED.equals(transaction.getType())) {
                boolean isSettled = Transaction.STATUS_SETTLED.equals(transaction.getLoanStatus());
                String friendName = (transaction.getBorrowerName() != null && !transaction.getBorrowerName().trim().isEmpty())
                        ? transaction.getBorrowerName().trim()
                        : "Friend";

                binding.btnQuickMarkReturned.setVisibility(ViewGroup.VISIBLE);

                if (isSettled) {
                    binding.tvAmount.setText("✓ " + CurrencyUtils.formatRupee(transaction.getAmount()));
                    binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
                    binding.tvSubtitle.setText("Returned to " + friendName + " • " + transaction.getCategory() + " • " + DateUtils.formatDate(transaction.getDate()));
                    binding.btnQuickMarkReturned.setText("✅ Returned");
                    binding.btnQuickMarkReturned.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.income_green_light)));
                    binding.btnQuickMarkReturned.setTextColor(ContextCompat.getColor(context, R.color.income_green));
                } else {
                    double remaining = transaction.getRemainingAmount();
                    double returned = transaction.getReturnedAmount();
                    binding.tvAmount.setText("💼 " + CurrencyUtils.formatRupee(remaining));
                    binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.lent_purple));
                    String splitInfo = returned > 0
                            ? " • Given " + CurrencyUtils.formatRupeeCompact(returned) + " of " + CurrencyUtils.formatRupeeCompact(transaction.getAmount())
                            : "";
                    binding.tvSubtitle.setText("Held for " + friendName + " • " + transaction.getCategory() + splitInfo + " • " + DateUtils.formatDate(transaction.getDate()));
                    binding.btnQuickMarkReturned.setText(returned > 0 ? "⏳ " + CurrencyUtils.formatRupeeCompact(remaining) + " Left" : "⏳ To Return / Split");
                    binding.btnQuickMarkReturned.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.lent_purple_light)));
                    binding.btnQuickMarkReturned.setTextColor(ContextCompat.getColor(context, R.color.lent_purple));
                }

                binding.btnQuickMarkReturned.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onLoanStatusToggle(transaction);
                    }
                });
            } else {
                binding.tvAmount.setText("-" + CurrencyUtils.formatRupee(transaction.getAmount()));
                binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.expense_red));
                binding.btnQuickMarkReturned.setVisibility(ViewGroup.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTransactionClick(transaction);
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onTransactionLongClick(transaction);
                    return true;
                }
                return false;
            });
        }
    }
}
