package com.example.moneynottam;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.example.moneynottam.databinding.ActivitySplashBinding;
import com.example.moneynottam.ui.auth.LoginActivity;
import com.example.moneynottam.utils.UserSessionManager;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION = 3000L; // 3 seconds display
    private ActivitySplashBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable navigateRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Edge-to-edge immersive styling
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        }
        getWindow().setStatusBarColor(0xFF0F382C);
        getWindow().setNavigationBarColor(0xFF061A14);

        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        startIntroAnimations();

        // 3-second display timer before proceeding into the app
        navigateRunnable = this::proceedNext;
        handler.postDelayed(navigateRunnable, SPLASH_DURATION);
    }

    private void startIntroAnimations() {
        // Initial state for smooth reveal
        binding.cardLogo.setScaleX(0.75f);
        binding.cardLogo.setScaleY(0.75f);
        binding.cardLogo.setAlpha(0f);
        binding.tvAppName.setAlpha(0f);
        binding.tvTagline.setAlpha(0f);
        binding.tvAppName.setTranslationY(30f);
        binding.tvTagline.setTranslationY(30f);

        // Animate Logo pop & reveal
        binding.cardLogo.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .alpha(1.0f)
                .setDuration(900)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Animate App Name & Tagline fade in
        binding.tvAppName.animate()
                .alpha(1.0f)
                .translationY(0f)
                .setDuration(800)
                .setStartDelay(250)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        binding.tvTagline.animate()
                .alpha(1.0f)
                .translationY(0f)
                .setDuration(800)
                .setStartDelay(450)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    private void proceedNext() {
        if (isFinishing() || isDestroyed()) return;

        UserSessionManager sessionManager = new UserSessionManager(this);
        Intent intent;
        if (sessionManager.isLoggedIn()) {
            intent = new Intent(SplashActivity.this, MainActivity.class);
        } else {
            intent = new Intent(SplashActivity.this, LoginActivity.class);
        }

        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null && navigateRunnable != null) {
            handler.removeCallbacks(navigateRunnable);
        }
    }
}
