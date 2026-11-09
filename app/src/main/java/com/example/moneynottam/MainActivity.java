package com.example.moneynottam;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import com.example.moneynottam.databinding.ActivityMainBinding;
import com.example.moneynottam.ui.dialog.AddEditTransactionBottomSheet;
import com.example.moneynottam.ui.fragments.AnalyticsFragment;
import com.example.moneynottam.ui.fragments.HistoryFragment;
import com.example.moneynottam.ui.fragments.HomeFragment;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private final Fragment homeFragment = new HomeFragment();
    private final Fragment analyticsFragment = new AnalyticsFragment();
    private final Fragment historyFragment = new HistoryFragment();
    private final Fragment chatFragment = new com.example.moneynottam.ui.fragments.ChatFragment();

    public interface OnKeyboardVisibilityListener {
        void onKeyboardVisibilityChanged(boolean isOpen, int keyboardHeight);
    }

    private OnKeyboardVisibilityListener keyboardVisibilityListener;

    public void setOnKeyboardVisibilityListener(OnKeyboardVisibilityListener listener) {
        this.keyboardVisibilityListener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Autofit system bars
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.fragmentContainer.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            binding.bottomAppBar.setPadding(0, 0, 0, systemBars.bottom);
            return windowInsets;
        });

        // Bulletproof Keyboard Listener to hide bottomAppBar & notify fragment of exact keyboard height
        binding.getRoot().getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            if (binding == null) return;
            android.graphics.Rect r = new android.graphics.Rect();
            binding.getRoot().getWindowVisibleDisplayFrame(r);
            int screenHeight = binding.getRoot().getRootView().getHeight();
            int keypadHeight = screenHeight - r.bottom;

            boolean isKeyboardOpen = keypadHeight > screenHeight * 0.15;
            int currentTab = binding.bottomNav.getSelectedItemId();

            if (isKeyboardOpen) {
                binding.bottomAppBar.setVisibility(android.view.View.GONE);
                binding.fabAdd.setVisibility(android.view.View.GONE);
            } else {
                binding.bottomAppBar.setVisibility(android.view.View.VISIBLE);
                if (currentTab != R.id.nav_chat) {
                    binding.fabAdd.setVisibility(android.view.View.VISIBLE);
                } else {
                    binding.fabAdd.setVisibility(android.view.View.GONE);
                }
            }

            if (keyboardVisibilityListener != null) {
                keyboardVisibilityListener.onKeyboardVisibilityChanged(isKeyboardOpen, isKeyboardOpen ? keypadHeight : 0);
            }
        });

        if (savedInstanceState == null) {
            loadFragment(homeFragment);
        }

        setupBottomNavigation();
        setupFab();

        // Process daily AutoPay investments on app startup
        com.example.moneynottam.utils.AutoPayEngine.processAutoPayRulesAsync(this, null);
    }

    private void setupBottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                binding.fabAdd.show();
                loadFragment(homeFragment);
                return true;
            } else if (itemId == R.id.nav_analytics) {
                binding.fabAdd.show();
                loadFragment(analyticsFragment);
                return true;
            } else if (itemId == R.id.nav_history) {
                binding.fabAdd.show();
                loadFragment(historyFragment);
                return true;
            } else if (itemId == R.id.nav_chat) {
                binding.fabAdd.hide();
                loadFragment(chatFragment);
                return true;
            }
            return false;
        });
    }

    private void setupFab() {
        binding.fabAdd.setOnClickListener(v -> {
            AddEditTransactionBottomSheet sheet = AddEditTransactionBottomSheet.newInstance();
            sheet.show(getSupportFragmentManager(), "AddTransactionSheet");
        });
    }

    public void navigateToTab(int menuItemId) {
        binding.bottomNav.setSelectedItemId(menuItemId);
    }

    public int getBottomNavHeight() {
        if (binding == null || binding.bottomAppBar == null) return 0;
        int height = binding.bottomAppBar.getHeight();
        if (height <= 0) {
            height = binding.bottomAppBar.getMeasuredHeight();
        }
        if (height <= 0) {
            height = (int) (64 * getResources().getDisplayMetrics().density);
        }
        return height;
    }

    public void setBottomNavVisible(boolean visible) {
        if (binding == null || binding.bottomAppBar == null) return;
        int currentTab = binding.bottomNav.getSelectedItemId();
        if (visible) {
            binding.bottomAppBar.setVisibility(android.view.View.VISIBLE);
            if (currentTab != R.id.nav_chat) {
                binding.fabAdd.setVisibility(android.view.View.VISIBLE);
            } else {
                binding.fabAdd.setVisibility(android.view.View.GONE);
            }
        } else {
            binding.bottomAppBar.setVisibility(android.view.View.GONE);
            binding.fabAdd.setVisibility(android.view.View.GONE);
        }
    }

    private void loadFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.replace(R.id.fragmentContainer, fragment);
        transaction.commit();
    }
}
