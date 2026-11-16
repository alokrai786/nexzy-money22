package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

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
 * Structured result for backup PIN verification including rate-limiting feedback.
 */
sealed class PinVerificationResult {
    data object Success : PinVerificationResult()
    data class InvalidPin(val remainingAttempts: Int) : PinVerificationResult()
    data class RateLimited(val remainingSeconds: Long) : PinVerificationResult()
    data object InvalidFormat : PinVerificationResult()
}

/**
 * Centralized manager for handling biometric authentication (Fingerprint / Face)
 * and app-level security state for NexzyMoney financial data protection.
 */
object BiometricAuthManager {

    private const val PREFS_NAME = "nexzy_security_prefs"
    private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
    private const val KEY_AUTO_LOCK_ON_BACKGROUND = "auto_lock_on_background"

    // Legacy plaintext key kept only as constant for one-time migration & deletion
    private const val LEGACY_KEY_BACKUP_PIN = "backup_pin"

    // Salted KDF storage keys
    private const val KEY_BACKUP_PIN_HASH = "backup_pin_hash"
    private const val KEY_BACKUP_PIN_SALT = "backup_pin_salt"
    private const val KEY_BACKUP_PIN_ALGO = "backup_pin_algo"
    private const val KEY_BACKUP_PIN_ITERATIONS = "backup_pin_iterations"
    private const val KEY_BACKUP_PIN_IS_DEFAULT = "backup_pin_is_default"

    // Rate-limiting keys
    private const val KEY_FAILED_ATTEMPTS = "pin_failed_attempts"
    private const val KEY_LOCKOUT_UNTIL_MS = "pin_lockout_until_ms"
    private const val KEY_LOCKOUT_LEVEL = "pin_lockout_level"

    private const val DEFAULT_PIN = "1234"
    private const val PREFERRED_KDF_ALGO = "PBKDF2WithHmacSHA256"
    private const val FALLBACK_KDF_ALGO = "PBKDF2WithHmacSHA1"
    private const val DEFAULT_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    const val MAX_ATTEMPTS_PER_WINDOW = 5
    private val LOCKOUT_DURATIONS_MS = longArrayOf(30_000L, 60_000L, 300_000L)

    private val secureRandom = SecureRandom()

    // Overridable clock for deterministic unit testing
    internal var timeProvider: () -> Long = { System.currentTimeMillis() }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun isValidPinFormat(pin: String): Boolean {
        return pin.length in 4..6 && pin.all { it.isDigit() }
    }

    private fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        return salt
    }

    private fun resolveKdfAlgorithm(): String {
        return try {
            SecretKeyFactory.getInstance(PREFERRED_KDF_ALGO)
            PREFERRED_KDF_ALGO
        } catch (_: NoSuchAlgorithmException) {
            FALLBACK_KDF_ALGO
        }
    }

    private fun derivePinHash(
        pin: String,
        salt: ByteArray,
        algorithm: String,
        iterations: Int
    ): ByteArray {
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(algorithm)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun writeHashedPin(
        prefs: SharedPreferences,
        pin: String,
        isDefault: Boolean
    ) {
        val salt = generateSalt()
        val algorithm = resolveKdfAlgorithm()
        val iterations = DEFAULT_ITERATIONS
        val hash = derivePinHash(pin, salt, algorithm, iterations)

        prefs.edit()
            .putString(KEY_BACKUP_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putString(KEY_BACKUP_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_BACKUP_PIN_ALGO, algorithm)
            .putInt(KEY_BACKUP_PIN_ITERATIONS, iterations)
            .putBoolean(KEY_BACKUP_PIN_IS_DEFAULT, isDefault)
            .remove(LEGACY_KEY_BACKUP_PIN)
            .commit()
    }

    /**
     * Ensures any legacy plaintext PIN is migrated to a salted PBKDF2 hash and removed,
     * and initializes a salted hash for the default PIN fallback when no PIN has been set yet
     * so existing users are never locked out.
     */
    @Synchronized
    fun migrateLegacyPinIfNeeded(context: Context) {
        val prefs = getPrefs(context)
        val hasLegacyPlaintext = prefs.contains(LEGACY_KEY_BACKUP_PIN)
        val hasHashedCredential = !prefs.getString(KEY_BACKUP_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_BACKUP_PIN_SALT, null).isNullOrBlank()

        if (hasLegacyPlaintext) {
            val legacyPin = prefs.getString(LEGACY_KEY_BACKUP_PIN, null)
            if (!hasHashedCredential) {
                val pinToMigrate = if (legacyPin != null && isValidPinFormat(legacyPin)) {
                    legacyPin
                } else {
                    DEFAULT_PIN
                }
                writeHashedPin(
                    prefs = prefs,
                    pin = pinToMigrate,
                    isDefault = (pinToMigrate == DEFAULT_PIN)
                )
            } else {
                // Hash already exists; guarantee legacy plaintext key is wiped
                prefs.edit().remove(LEGACY_KEY_BACKUP_PIN).commit()
            }
        } else if (!hasHashedCredential) {
            writeHashedPin(
                prefs = prefs,
                pin = DEFAULT_PIN,
                isDefault = true
            )
        }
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
        if (enabled) {
            migrateLegacyPinIfNeeded(context)
        }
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
     * Returns true if the user has not yet replaced the initial default fallback PIN.
     */
    fun isUsingDefaultPin(context: Context): Boolean {
        migrateLegacyPinIfNeeded(context)
        return getPrefs(context).getBoolean(KEY_BACKUP_PIN_IS_DEFAULT, true)
    }

    /**
     * Sets a custom 4-6 digit backup PIN stored exclusively as a salted PBKDF2 hash.
     * Clears any prior failed attempt counters or cooldown lockouts.
     */
    fun setBackupPin(context: Context, pin: String): Boolean {
        migrateLegacyPinIfNeeded(context)
        if (!isValidPinFormat(pin)) {
            return false
        }
        val prefs = getPrefs(context)
        writeHashedPin(prefs = prefs, pin = pin, isDefault = false)
        resetRateLimit(context)
        return true
    }

    /**
     * Returns remaining cooldown seconds if PIN verification is temporarily rate-limited, or 0.
     */
    fun getRemainingLockoutSeconds(context: Context): Long {
        val prefs = getPrefs(context)
        val now = timeProvider()
        val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        return if (lockoutUntil > now) {
            (lockoutUntil - now + 999L) / 1000L
        } else {
            0L
        }
    }

    /**
     * Returns remaining PIN attempts in the current window before temporary cooldown triggers.
     */
    fun getRemainingAttempts(context: Context): Int {
        val prefs = getPrefs(context)
        val failed = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
        return (MAX_ATTEMPTS_PER_WINDOW - failed).coerceAtLeast(0)
    }

    /**
     * Clears failed PIN attempt counters and active cooldown lockout.
     * Invoked automatically on successful PIN verification, PIN update, or biometric unlock.
     */
    fun resetRateLimit(context: Context) {
        getPrefs(context).edit()
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL_MS)
            .remove(KEY_LOCKOUT_LEVEL)
            .commit()
    }

    /**
     * Verifies the entered PIN against the stored salted PBKDF2 hash with constant-time comparison
     * and progressive rate limiting.
     */
    @Synchronized
    fun verifyBackupPinWithStatus(context: Context, enteredPin: String): PinVerificationResult {
        migrateLegacyPinIfNeeded(context)
        val prefs = getPrefs(context)
        val now = timeProvider()

        val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        if (lockoutUntil > now) {
            val remainingSeconds = (lockoutUntil - now + 999L) / 1000L
            return PinVerificationResult.RateLimited(remainingSeconds)
        }

        // If cooldown has elapsed, reset attempt counter for the next window while retaining escalation level
        if (lockoutUntil > 0L && now >= lockoutUntil) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
                .commit()
        }

        if (enteredPin.isBlank()) {
            return PinVerificationResult.InvalidFormat
        }

        val storedHashB64 = prefs.getString(KEY_BACKUP_PIN_HASH, null)
        val storedSaltB64 = prefs.getString(KEY_BACKUP_PIN_SALT, null)
        val algorithm = prefs.getString(KEY_BACKUP_PIN_ALGO, PREFERRED_KDF_ALGO) ?: PREFERRED_KDF_ALGO
        val iterations = prefs.getInt(KEY_BACKUP_PIN_ITERATIONS, DEFAULT_ITERATIONS)

        val isMatch = if (!storedHashB64.isNullOrBlank() && !storedSaltB64.isNullOrBlank()) {
            val storedHash = Base64.decode(storedHashB64, Base64.NO_WRAP)
            val storedSalt = Base64.decode(storedSaltB64, Base64.NO_WRAP)
            val computedHash = derivePinHash(enteredPin, storedSalt, algorithm, iterations)
            MessageDigest.isEqual(computedHash, storedHash)
        } else {
            false
        }

        if (isMatch) {
            resetRateLimit(context)
            return PinVerificationResult.Success
        }

        val failedCount = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        return if (failedCount >= MAX_ATTEMPTS_PER_WINDOW) {
            val level = prefs.getInt(KEY_LOCKOUT_LEVEL, 0)
                .coerceIn(0, LOCKOUT_DURATIONS_MS.lastIndex)
            val lockoutDurationMs = LOCKOUT_DURATIONS_MS[level]
            val nextLevel = (level + 1).coerceAtMost(LOCKOUT_DURATIONS_MS.lastIndex)
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL_MS, now + lockoutDurationMs)
                .putInt(KEY_LOCKOUT_LEVEL, nextLevel)
                .commit()
            PinVerificationResult.RateLimited((lockoutDurationMs + 999L) / 1000L)
        } else {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, failedCount)
                .commit()
            PinVerificationResult.InvalidPin(MAX_ATTEMPTS_PER_WINDOW - failedCount)
        }
    }

    /**
     * Boolean convenience wrapper for verifying the entered PIN against the stored salted hash.
     */
    fun verifyBackupPin(context: Context, enteredPin: String): Boolean {
        return verifyBackupPinWithStatus(context, enteredPin) is PinVerificationResult.Success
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
        val appContext = activity.applicationContext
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
                    resetRateLimit(appContext)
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
