package com.example.moneynottam.ui.dialog;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import com.example.moneynottam.databinding.DialogBackupRestoreBinding;
import com.example.moneynottam.utils.BackupRestoreManager;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BackupRestoreBottomSheet extends BottomSheetDialogFragment {

    private DialogBackupRestoreBinding binding;

    public static BackupRestoreBottomSheet newInstance() {
        return new BackupRestoreBottomSheet();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogBackupRestoreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        boolean hasSnapshot = BackupRestoreManager.hasLocalSnapshot(requireContext());
        binding.cardQuickRestore.setVisibility(hasSnapshot ? View.VISIBLE : View.GONE);

        binding.btnQuickRestore.setOnClickListener(v -> performQuickRestore());
        binding.cardQuickRestore.setOnClickListener(v -> performQuickRestore());
        binding.btnExportBackup.setOnClickListener(v -> performExportBackup());
    }

    private void performQuickRestore() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Restore from Local Snapshot")
                .setMessage("This will restore all recorded transactions and AutoPay rules from the auto-backup snapshot. Continue?")
                .setPositiveButton("Restore Now", (dialog, which) -> {
                    BackupRestoreManager.restoreLocalSnapshot(requireContext(), new BackupRestoreManager.RestoreCallback() {
                        @Override
                        public void onSuccess(int transactionsRestored, int autoPayRulesRestored) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    Toast.makeText(requireContext(), "✅ Restored " + transactionsRestored + " transactions & " + autoPayRulesRestored + " AutoPay rules!", Toast.LENGTH_LONG).show();
                                    dismiss();
                                });
                            }
                        }

                        @Override
                        public void onError(String message) {
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    Toast.makeText(requireContext(), "Error: " + message, Toast.LENGTH_SHORT).show();
                                });
                            }
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performExportBackup() {
        com.example.moneynottam.data.local.AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                String json = BackupRestoreManager.createBackupJsonSync(requireContext());
                if (json == null) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> Toast.makeText(requireContext(), "Failed to create backup", Toast.LENGTH_SHORT).show());
                    }
                    return;
                }

                File exportDir = new File(requireContext().getCacheDir(), "exports");
                if (!exportDir.exists()) exportDir.mkdirs();
                String fileName = "MoneyNootam_Backup_" + new SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(new Date()) + ".json";
                File file = new File(exportDir, fileName);

                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(json.getBytes(StandardCharsets.UTF_8));
                }

                android.net.Uri fileUri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", file);

                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("application/json");
                shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "MoneyNootam Financial Backup");
                shareIntent.putExtra(Intent.EXTRA_TEXT, "Here is my MoneyNootam financial transactions & AutoPay backup file.");
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        startActivity(Intent.createChooser(shareIntent, "Export Backup to Drive / WhatsApp / Files"));
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> Toast.makeText(requireContext(), "Error exporting: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
