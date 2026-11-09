package com.example.moneynottam.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.moneynottam.data.model.ChatMessage;
import com.example.moneynottam.databinding.FragmentChatBinding;
import com.example.moneynottam.ui.adapter.ChatAdapter;
import com.example.moneynottam.utils.FinanceBotEngine;

public class ChatFragment extends Fragment implements com.example.moneynottam.MainActivity.OnKeyboardVisibilityListener {

    private FragmentChatBinding binding;
    private ChatAdapter chatAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getActivity() instanceof com.example.moneynottam.MainActivity) {
            ((com.example.moneynottam.MainActivity) getActivity()).setOnKeyboardVisibilityListener(this);
        }

        setupRecyclerView();
        setupInput();
        setupSuggestionChips();
        setupKeyboardInsets();

        binding.btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof com.example.moneynottam.MainActivity) {
                ((com.example.moneynottam.MainActivity) getActivity()).navigateToTab(com.example.moneynottam.R.id.nav_home);
            }
        });

        // Initial layout positioning above BottomNav
        binding.layoutInputBar.post(() -> {
            if (binding == null) return;
            com.example.moneynottam.MainActivity activity = getActivity() instanceof com.example.moneynottam.MainActivity
                    ? (com.example.moneynottam.MainActivity) getActivity() : null;
            int bottomNavHeight = activity != null ? activity.getBottomNavHeight() : 0;
            if (bottomNavHeight > 0) {
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) binding.layoutInputBar.getLayoutParams();
                params.bottomMargin = bottomNavHeight;
                binding.layoutInputBar.setLayoutParams(params);
            }
        });

        // Initial welcome message from bot
        if (chatAdapter.getItemCount() == 0) {
            String welcomeText = "Hello! 👋 I'm **Nootam AI**, your smart personal finance assistant.\n\n" +
                    "I can guide you on budgeting, expense tracking, savings strategies, and smart tips.\n\n" +
                    "What would you like to know today?";
            chatAdapter.addMessage(new ChatMessage(welcomeText, false, System.currentTimeMillis()));
        }
    }

    @Override
    public void onKeyboardVisibilityChanged(boolean isOpen, int keyboardHeight) {
        if (binding == null) return;
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) binding.layoutInputBar.getLayoutParams();
        com.example.moneynottam.MainActivity activity = getActivity() instanceof com.example.moneynottam.MainActivity
                ? (com.example.moneynottam.MainActivity) getActivity() : null;

        if (isOpen && keyboardHeight > 0) {
            params.bottomMargin = keyboardHeight;
        } else {
            int bottomNavHeight = activity != null ? activity.getBottomNavHeight() : 0;
            params.bottomMargin = bottomNavHeight;
        }
        binding.layoutInputBar.setLayoutParams(params);
        scrollToBottom();
    }

    private void setupKeyboardInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, windowInsets) -> {
            boolean isKeyboardVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime());
            int imeHeight = windowInsets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) binding.layoutInputBar.getLayoutParams();
            com.example.moneynottam.MainActivity activity = getActivity() instanceof com.example.moneynottam.MainActivity
                    ? (com.example.moneynottam.MainActivity) getActivity() : null;

            if (isKeyboardVisible && imeHeight > 0) {
                // When keyboard is open, input sits directly above keyboard
                params.bottomMargin = imeHeight;
                if (activity != null) {
                    activity.setBottomNavVisible(false);
                }
                scrollToBottom();
            } else if (!isKeyboardVisible) {
                // When keyboard is closed, calculate exact height of bottom bar
                int bottomNavHeight = activity != null ? activity.getBottomNavHeight() : 0;
                params.bottomMargin = bottomNavHeight;
                if (activity != null) {
                    activity.setBottomNavVisible(true);
                }
            }
            binding.layoutInputBar.setLayoutParams(params);
            return windowInsets;
        });
    }

    private void setupRecyclerView() {
        chatAdapter = new ChatAdapter();
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        layoutManager.setStackFromEnd(true);
        binding.rvChat.setLayoutManager(layoutManager);
        binding.rvChat.setAdapter(chatAdapter);
    }

    private void setupInput() {
        binding.btnSend.setOnClickListener(v -> sendMessage());

        binding.etMessage.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                scrollToBottom();
            }
        });

        binding.etMessage.setOnClickListener(v -> scrollToBottom());

        binding.etMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });
    }

    private void setupSuggestionChips() {
        binding.chipPromptBudget.setOnClickListener(v -> sendCustomQuery("Explain the 50/30/20 budgeting rule"));
        binding.chipPromptSip.setOnClickListener(v -> sendCustomQuery("What is SIP and how does compounding work?"));
        binding.chipPromptGold.setOnClickListener(v -> sendCustomQuery("Should I invest in Gold or Mutual Funds?"));
        binding.chipPromptBalance.setOnClickListener(v -> sendCustomQuery("Show my live financial status and balance"));
        binding.chipPromptCreditCard.setOnClickListener(v -> sendCustomQuery("What are the smart credit card rules to avoid debt?"));
        binding.chipPromptSave.setOnClickListener(v -> sendCustomQuery("How can I cut daily expenses and save money?"));
        binding.chipPromptEmergency.setOnClickListener(v -> sendCustomQuery("What is an emergency fund and how to build one?"));
        binding.chipPromptInvest.setOnClickListener(v -> sendCustomQuery("How to control food and dining expenses?"));
    }

    private void sendCustomQuery(String query) {
        binding.etMessage.setText(query);
        sendMessage();
    }

    private void sendMessage() {
        String text = binding.etMessage.getText() != null ? binding.etMessage.getText().toString().trim() : "";
        if (text.isEmpty()) return;

        // Add user message
        chatAdapter.addMessage(new ChatMessage(text, true, System.currentTimeMillis()));
        binding.etMessage.setText("");
        scrollToBottom();

        // Query AI Engine
        FinanceBotEngine.generateResponse(requireContext(), text, answer -> {
            if (isAdded() && binding != null) {
                chatAdapter.addMessage(new ChatMessage(answer, false, System.currentTimeMillis()));
                scrollToBottom();
            }
        });
    }

    private void scrollToBottom() {
        if (chatAdapter.getItemCount() > 0) {
            binding.rvChat.postDelayed(() -> {
                if (binding != null && chatAdapter.getItemCount() > 0) {
                    binding.rvChat.smoothScrollToPosition(chatAdapter.getItemCount() - 1);
                }
            }, 100);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (getActivity() instanceof com.example.moneynottam.MainActivity) {
            ((com.example.moneynottam.MainActivity) getActivity()).setBottomNavVisible(true);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (getActivity() instanceof com.example.moneynottam.MainActivity) {
            ((com.example.moneynottam.MainActivity) getActivity()).setOnKeyboardVisibilityListener(null);
            ((com.example.moneynottam.MainActivity) getActivity()).setBottomNavVisible(true);
        }
        binding = null;
    }
}