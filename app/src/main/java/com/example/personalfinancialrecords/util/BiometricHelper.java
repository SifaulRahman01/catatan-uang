package com.example.personalfinancialrecords.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

/** Pembantu untuk dialog sidik jari bawaan Android. */
public class BiometricHelper {

    // Kalau HP-mu dinyatakan "tidak mendukung" padahal punya sensor,
    // ganti BIOMETRIC_STRONG jadi BIOMETRIC_WEAK.
    private static final int AUTH = BiometricManager.Authenticators.BIOMETRIC_STRONG;

    public interface Callback {
        void onSuccess();

        /** userCancelled = true kalau pengguna sendiri yang menutup dialog. */
        void onError(CharSequence message, boolean userCancelled);
    }

    /** BiometricManager.BIOMETRIC_SUCCESS kalau siap dipakai. */
    public static int status(Context c) {
        return BiometricManager.from(c.getApplicationContext()).canAuthenticate(AUTH);
    }

    public static boolean isAvailable(Context c) {
        return status(c) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public static void prompt(FragmentActivity activity, String title, String subtitle,
                              Callback callback) {
        BiometricPrompt prompt = new BiometricPrompt(activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int code, @NonNull CharSequence message) {
                        boolean cancelled = code == BiometricPrompt.ERROR_USER_CANCELED
                                || code == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                || code == BiometricPrompt.ERROR_CANCELED;
                        callback.onError(message, cancelled);
                    }
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText("Batal")
                .setAllowedAuthenticators(AUTH)
                .build();
        prompt.authenticate(info);
    }
}