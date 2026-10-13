package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Represents the biometric availability status on the current device.
 */
enum class BiometricHardwareStatus(val title: String, val description: String) {
    READY(
        title = "Biometrics Ready",
        description = "Fingerprint or face authentication is configured and ready on this device."
    ),
    NOT_ENROLLED(
        title = "Not Enrolled",
        description = "Biometric hardware is supported, but no fingerprint or face is enrolled in device settings."
    ),
    NO_HARDWARE(
        title = "No Hardware",
        description = "This device does not have biometric sensors (e.g. fingerprint or face scanner)."
    ),
    HW_UNAVAILABLE(
        title = "Hardware Busy",
        description = "Biometric sensors are currently unavailable. Try again shortly."
    ),
    SECURITY_UPDATE_REQUIRED(
        title = "Security Update Required",
        description = "A security update is required before biometrics can be used."
    ),
    UNSUPPORTED(
        title = "Unsupported",
        description = "Biometric authentication is not supported on this device."
    )
}

/**
 * Result callback for biometric prompt authentication.
 */
sealed class BiometricAuthResult {
    data object Success : BiometricAuthResult()
    data class Error(val errorCode: Int, val errorMessage: String) : BiometricAuthResult()
    data object Failed : BiometricAuthResult()
    data object NegativeButtonClicked : BiometricAuthResult()
    data object UserCancelled : BiometricAuthResult()
}

/**
 * Centralized manager for handling biometric authentication (Fingerprint / Face)
 * and app-level security state for NexzyMoney financial data protection.
 */
object BiometricAuthManager {

    private const val PREFS_NAME = "nexzy_security_prefs"
    private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
    private const val KEY_AUTO_LOCK_ON_BACKGROUND = "auto_lock_on_background"
    private const val KEY_BACKUP_PIN = "backup_pin"
    private const val DEFAULT_PIN = "1234" // Default backup PIN if user enables lock before setting custom PIN

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Checks the device's biometric sensor availability.
     */
    fun checkBiometricStatus(context: Context): BiometricHardwareStatus {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK

        return when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricHardwareStatus.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricHardwareStatus.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricHardwareStatus.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricHardwareStatus.HW_UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricHardwareStatus.SECURITY_UPDATE_REQUIRED
            else -> BiometricHardwareStatus.UNSUPPORTED
        }
    }

    /**
     * Returns true if biometric hardware is present and ready for authentication.
     */
    fun isBiometricReady(context: Context): Boolean {
        return checkBiometricStatus(context) == BiometricHardwareStatus.READY
    }

    /**
     * Whether biometric lock is enabled in app settings.
     */
    fun isBiometricLockEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false)
    }

    /**
     * Toggles biometric lock preference.
     */
    fun setBiometricLockEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, enabled).apply()
    }

    /**
     * Whether app should automatically lock when placed in background.
     */
    fun isAutoLockOnBackgroundEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_LOCK_ON_BACKGROUND, true)
    }

    /**
     * Toggles auto-lock when app moves to background.
     */
    fun setAutoLockOnBackgroundEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_LOCK_ON_BACKGROUND, enabled).apply()
    }

    /**
     * Gets the configured backup PIN (or default 1234).
     */
    fun getBackupPin(context: Context): String {
        return getPrefs(context).getString(KEY_BACKUP_PIN, DEFAULT_PIN) ?: DEFAULT_PIN
    }

    /**
     * Sets a custom 4-digit backup PIN.
     */
    fun setBackupPin(context: Context, pin: String) {
        if (pin.length in 4..6 && pin.all { it.isDigit() }) {
            getPrefs(context).edit().putString(KEY_BACKUP_PIN, pin).apply()
        }
    }

    /**
     * Verifies the entered PIN against the saved backup PIN.
     */
    fun verifyBackupPin(context: Context, enteredPin: String): Boolean {
        val currentPin = getBackupPin(context)
        return enteredPin == currentPin
    }

    /**
     * Launches the AndroidX BiometricPrompt for fingerprint or face authentication.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String = "NexzyMoney Secure Access",
        subtitle: String = "Financial Data & Portfolio Protection",
        description: String = "Verify your fingerprint or face to access your financial calculations, savings goals, and records.",
        negativeButtonText: String = "Use PIN Fallback",
        onResult: (BiometricAuthResult) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setDescription(description)
            .setConfirmationRequired(false)

        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK

        promptInfoBuilder.setAllowedAuthenticators(authenticators)
        promptInfoBuilder.setNegativeButtonText(negativeButtonText)

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onResult(BiometricAuthResult.Success)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON -> {
                            onResult(BiometricAuthResult.NegativeButtonClicked)
                        }
                        BiometricPrompt.ERROR_USER_CANCELED -> {
                            onResult(BiometricAuthResult.UserCancelled)
                        }
                        else -> {
                            onResult(BiometricAuthResult.Error(errorCode, errString.toString()))
                        }
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onResult(BiometricAuthResult.Failed)
                }
            }
        )

        try {
            biometricPrompt.authenticate(promptInfoBuilder.build())
        } catch (e: Exception) {
            onResult(BiometricAuthResult.Error(-1, e.localizedMessage ?: "Failed to launch biometric authentication"))
        }
    }
}
