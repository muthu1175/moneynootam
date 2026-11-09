package com.example.moneynottam.ui.auth;

import android.accounts.AccountManager;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.widget.EditText;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.moneynottam.MainActivity;
import com.example.moneynottam.R;
import com.example.moneynottam.databinding.ActivitySignupBinding;
import com.example.moneynottam.utils.BackupRestoreManager;
import com.example.moneynottam.utils.UserSessionManager;

public class SignUpActivity extends AppCompatActivity {

    private ActivitySignupBinding binding;
    private UserSessionManager sessionManager;
    private ActivityResultLauncher<Intent> googleAccountPickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new UserSessionManager(this);

        // Autofit Screen Insets
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return windowInsets;
        });

        // Prefill email if navigated from login prompt
        if (getIntent() != null && getIntent().hasExtra("email_prefill")) {
            String prefill = getIntent().getStringExtra("email_prefill");
            binding.etEmail.setText(prefill);
        }

        setupGoogleAccountPicker();
        setupListeners();
    }

    private void setupGoogleAccountPicker() {
        googleAccountPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        String accountEmail = result.getData().getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
                        if (accountEmail != null && !accountEmail.trim().isEmpty()) {
                            completeGoogleSignUp(accountEmail);
                            return;
                        }
                    }
                    showManualGoogleAccountDialog();
                }
        );
    }

    private void launchGoogleSignIn() {
        try {
            Intent intent = AccountManager.newChooseAccountIntent(
                    null,
                    null,
                    new String[]{"com.google"},
                    null,
                    null,
                    null,
                    null
            );
            googleAccountPickerLauncher.launch(intent);
        } catch (Exception e) {
            e.printStackTrace();
            showManualGoogleAccountDialog();
        }
    }

    private void showManualGoogleAccountDialog() {
        android.view.View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_manual_google_account, null, false);
        EditText etGoogleEmail = dialogView.findViewById(R.id.etGoogleEmail);
        EditText etGoogleName = dialogView.findViewById(R.id.etGoogleName);

        new AlertDialog.Builder(this)
                .setTitle("Connect Google Account")
                .setView(dialogView)
                .setPositiveButton("Sign Up", (dialog, which) -> {
                    String email = etGoogleEmail.getText() != null ? etGoogleEmail.getText().toString().trim() : "";
                    String name = etGoogleName.getText() != null ? etGoogleName.getText().toString().trim() : "";

                    if (email.isEmpty()) {
                        Toast.makeText(this, "Please enter your Google Email", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!email.contains("@")) {
                        email += "@gmail.com";
                    }

                    if (name.isEmpty()) {
                        name = formatDisplayNameFromEmail(email);
                    }

                    sessionManager.loginWithGoogle(name, email, null);
                    BackupRestoreManager.autoRestoreIfEmptyAsync(this);

                    Toast.makeText(this, "Welcome to MoneyNootam, " + name + " 🎉", Toast.LENGTH_SHORT).show();
                    goToMainActivity();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void completeGoogleSignUp(String accountEmail) {
        String displayName = formatDisplayNameFromEmail(accountEmail);
        sessionManager.loginWithGoogle(displayName, accountEmail, null);
        BackupRestoreManager.autoRestoreIfEmptyAsync(this);

        Toast.makeText(this, "Welcome to MoneyNootam, " + displayName + " 🎉", Toast.LENGTH_SHORT).show();
        goToMainActivity();
    }

    private String formatDisplayNameFromEmail(String email) {
        if (email == null || !email.contains("@")) return "Google User";
        String username = email.substring(0, email.indexOf("@"));
        String[] parts = username.split("[._-]");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(Character.toUpperCase(part.charAt(0)));
                if (part.length() > 1) {
                    sb.append(part.substring(1));
                }
            }
        }
        return sb.length() > 0 ? sb.toString() : "Google User";
    }

    private void goToMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupListeners() {
        binding.btnGoogleSignUp.setOnClickListener(v -> launchGoogleSignIn());

        binding.btnSignUp.setOnClickListener(v -> performSignUp());

        binding.tvGoToLogin.setOnClickListener(v -> {
            finish();
        });
    }

    private void performSignUp() {
        String name = binding.etName.getText() != null ? binding.etName.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null ? binding.etConfirmPassword.getText().toString().trim() : "";

        binding.tilName.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);

        if (name.isEmpty()) {
            binding.tilName.setError("Please enter your full name");
            return;
        }

        if (email.isEmpty()) {
            binding.tilEmail.setError("Please enter your email");
            return;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Please enter a valid email address");
            return;
        }

        // Check if account already exists
        if (sessionManager.isEmailRegistered(email)) {
            binding.tilEmail.setError("An account already exists with this email. Please sign in.");
            Toast.makeText(this, "Account already exists! Please sign in.", Toast.LENGTH_LONG).show();
            return;
        }

        if (password.isEmpty()) {
            binding.tilPassword.setError("Please enter a password");
            return;
        } else if (password.length() < 6) {
            binding.tilPassword.setError("Password must be at least 6 characters");
            return;
        }

        if (!password.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError("Passwords do not match");
            return;
        }

        sessionManager.registerUser(name, email, password);
        Toast.makeText(this, "Account created successfully! Welcome, " + name, Toast.LENGTH_SHORT).show();

        goToMainActivity();
    }
}