package com.example.moneynottam.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.moneynottam.data.model.ChatMessage;
import com.example.moneynottam.databinding.ItemChatBotBinding;
import com.example.moneynottam.databinding.ItemChatUserBinding;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_USER = 1;
    private static final int VIEW_TYPE_BOT = 2;

    private final List<ChatMessage> messages = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).isUser() ? VIEW_TYPE_USER : VIEW_TYPE_BOT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_USER) {
            ItemChatUserBinding binding = ItemChatUserBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new UserViewHolder(binding);
        } else {
            ItemChatBotBinding binding = ItemChatBotBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new BotViewHolder(binding);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        String formattedTime = timeFormat.format(new Date(message.getTimestamp()));

        if (holder instanceof UserViewHolder) {
            ((UserViewHolder) holder).binding.tvUserMessage.setText(message.getMessage());
            ((UserViewHolder) holder).binding.tvUserTime.setText(formattedTime);
        } else if (holder instanceof BotViewHolder) {
            ((BotViewHolder) holder).binding.tvBotMessage.setText(message.getMessage());
            ((BotViewHolder) holder).binding.tvBotTime.setText(formattedTime);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        final ItemChatUserBinding binding;
        UserViewHolder(ItemChatUserBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    static class BotViewHolder extends RecyclerView.ViewHolder {
        final ItemChatBotBinding binding;
        BotViewHolder(ItemChatBotBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}