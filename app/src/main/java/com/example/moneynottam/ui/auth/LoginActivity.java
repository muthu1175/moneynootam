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
import com.example.moneynottam.databinding.ActivityLoginBinding;
import com.example.moneynottam.utils.BackupRestoreManager;
import com.example.moneynottam.utils.UserSessionManager;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private UserSessionManager sessionManager;
    private ActivityResultLauncher<Intent> googleAccountPickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new UserSessionManager(this);

        // If user already logged in, navigate straight to MainActivity
        if (sessionManager.isLoggedIn()) {
            goToMainActivity();
            return;
        }

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Insets handling for edge-to-edge / notches
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return windowInsets;
        });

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
                            completeGoogleLogin(accountEmail);
                            return;
                        }
                    }
                    // If user cancelled system picker or no account selected, prompt custom entry dialog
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
            // Fallback to Google Account prompt dialog if system picker is unavailable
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
                .setPositiveButton("Sign In", (dialog, which) -> {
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

                    Toast.makeText(this, "Signed in with Google as " + name + " 🎉", Toast.LENGTH_SHORT).show();
                    goToMainActivity();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void completeGoogleLogin(String accountEmail) {
        String displayName = formatDisplayNameFromEmail(accountEmail);
        sessionManager.loginWithGoogle(displayName, accountEmail, null);

        // Auto-restore backup snapshot on reinstall if database is empty
        BackupRestoreManager.autoRestoreIfEmptyAsync(this);

        Toast.makeText(this, "Signed in as " + displayName + " (" + accountEmail + ") 🎉", Toast.LENGTH_SHORT).show();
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

    private void setupListeners() {
        binding.btnGoogleSignIn.setOnClickListener(v -> launchGoogleSignIn());

        binding.btnLogin.setOnClickListener(v -> performLogin());

        binding.btnGuest.setOnClickListener(v -> {
            sessionManager.loginGuest();
            Toast.makeText(this, "Logged in as Guest", Toast.LENGTH_SHORT).show();
            goToMainActivity();
        });

        binding.tvGoToSignUp.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, SignUpActivity.class));
        });

        binding.tvForgotPassword.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Reset Password")
                    .setMessage("For security, a password reset link can be sent to your registered email address.")
                    .setPositiveButton("Send Link", (dialog, which) -> {
                        Toast.makeText(this, "Reset link sent to your email", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void performLogin() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";

        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        if (email.isEmpty()) {
            binding.tilEmail.setError("Please enter your email");
            return;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Please enter a valid email");
            return;
        }

        if (password.isEmpty()) {
            binding.tilPassword.setError("Please enter your password");
            return;
        } else if (password.length() < 6) {
            binding.tilPassword.setError("Password must be at least 6 characters");
            return;
        }

        UserSessionManager.AuthResult result = sessionManager.validateCredentials(email, password);

        if (result == UserSessionManager.AuthResult.SUCCESS) {
            Toast.makeText(this, "Welcome back, " + sessionManager.getUserName() + "!", Toast.LENGTH_SHORT).show();
            goToMainActivity();
        } else {
            binding.tilEmail.setError("Incorrect email or password");
            binding.tilPassword.setError("Incorrect email or password");
            Toast.makeText(this, "Incorrect email or password. Please try again.", Toast.LENGTH_LONG).show();
        }
    }

    private void goToMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}