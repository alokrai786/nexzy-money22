package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.security.BiometricAuthManager
import com.example.security.BiometricHardwareStatus
import com.example.security.PinVerificationResult
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class BiometricSecurityTest {

    private lateinit var context: Context

    private fun securityPrefs() =
        context.getSharedPreferences("nexzy_security_prefs", Context.MODE_PRIVATE)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        BiometricAuthManager.timeProvider = { System.currentTimeMillis() }
        securityPrefs().edit().clear().commit()
    }

    @After
    fun tearDown() {
        BiometricAuthManager.timeProvider = { System.currentTimeMillis() }
        securityPrefs().edit().clear().commit()
    }

    @Test
    fun testDefaultBiometricLockIsDisabledInitially() {
        assertFalse(
            "Biometric lock should default to false so new users are not locked out",
            BiometricAuthManager.isBiometricLockEnabled(context)
        )
    }

    @Test
    fun testToggleBiometricLockPreference() {
        BiometricAuthManager.setBiometricLockEnabled(context, true)
        assertTrue(BiometricAuthManager.isBiometricLockEnabled(context))

        BiometricAuthManager.setBiometricLockEnabled(context, false)
        assertFalse(BiometricAuthManager.isBiometricLockEnabled(context))
    }

    @Test
    fun testDefaultAutoLockOnBackgroundIsEnabled() {
        assertTrue(
            "Auto lock on background should default to true when biometric lock is active",
            BiometricAuthManager.isAutoLockOnBackgroundEnabled(context)
        )
    }

    @Test
    fun testToggleAutoLockOnBackgroundPreference() {
        BiometricAuthManager.setAutoLockOnBackgroundEnabled(context, false)
        assertFalse(BiometricAuthManager.isAutoLockOnBackgroundEnabled(context))

        BiometricAuthManager.setAutoLockOnBackgroundEnabled(context, true)
        assertTrue(BiometricAuthManager.isAutoLockOnBackgroundEnabled(context))
    }

    @Test
    fun testDefaultBackupPinWorksWithoutStoringPlaintext() {
        assertTrue(BiometricAuthManager.isUsingDefaultPin(context))
        assertTrue(BiometricAuthManager.verifyBackupPin(context, "1234"))
        assertFalse(BiometricAuthManager.verifyBackupPin(context, "0000"))

        val prefs = securityPrefs()
        assertFalse(prefs.contains("backup_pin"))
        assertFalse(prefs.getString("backup_pin_hash", "").isNullOrBlank())
        assertFalse(prefs.getString("backup_pin_salt", "").isNullOrBlank())
        assertFalse(prefs.all.values.any { it.toString().contains("1234") })
    }

    @Test
    fun testUpdateBackupPinAndVerificationNeverStoresPlaintext() {
        assertTrue(BiometricAuthManager.setBackupPin(context, "9876"))
        assertFalse(BiometricAuthManager.isUsingDefaultPin(context))
        assertEquals(PinVerificationResult.Success, BiometricAuthManager.verifyBackupPinWithStatus(context, "9876"))
        assertTrue(BiometricAuthManager.verifyBackupPin(context, "9876"))
        assertFalse(BiometricAuthManager.verifyBackupPin(context, "1234"))

        val prefs = securityPrefs()
        assertFalse("Legacy plaintext key must not exist", prefs.contains("backup_pin"))
        assertFalse(
            "Plaintext PIN must never appear in SharedPreferences",
            prefs.all.values.any { it.toString().contains("9876") }
        )
    }

    @Test
    fun testInvalidBackupPinDoesNotOverwriteValidPin() {
        assertTrue(BiometricAuthManager.setBackupPin(context, "5678"))
        // Invalid pin with letters should be rejected
        assertFalse(BiometricAuthManager.setBackupPin(context, "abcd"))
        assertTrue(BiometricAuthManager.verifyBackupPin(context, "5678"))

        // Too short should be rejected
        assertFalse(BiometricAuthManager.setBackupPin(context, "12"))
        assertTrue(BiometricAuthManager.verifyBackupPin(context, "5678"))
    }

    @Test
    fun testLegacyPlaintextPinMigrationPreservesAccessAndDeletesPlaintext() {
        // Simulate an existing user upgrading from a version that saved plaintext PIN "4321"
        securityPrefs().edit()
            .putString("backup_pin", "4321")
            .putBoolean("biometric_lock_enabled", true)
            .commit()

        assertTrue(
            "Migrated legacy PIN must continue verifying cleanly",
            BiometricAuthManager.verifyBackupPin(context, "4321")
        )
        assertFalse(BiometricAuthManager.verifyBackupPin(context, "1234"))
        assertFalse(BiometricAuthManager.isUsingDefaultPin(context))

        val prefs = securityPrefs()
        assertFalse("Legacy plaintext key must be deleted after migration", prefs.contains("backup_pin"))
        assertFalse(
            "Migrated PIN must not remain anywhere in SharedPreferences in plaintext",
            prefs.all.values.any { it.toString().contains("4321") }
        )
        assertFalse(prefs.getString("backup_pin_hash", "").isNullOrBlank())
        assertFalse(prefs.getString("backup_pin_salt", "").isNullOrBlank())
    }

    @Test
    fun testSaltUniquenessAcrossIdenticalPins() {
        assertTrue(BiometricAuthManager.setBackupPin(context, "2468"))
        val firstSalt = securityPrefs().getString("backup_pin_salt", null)
        val firstHash = securityPrefs().getString("backup_pin_hash", null)

        assertTrue(BiometricAuthManager.setBackupPin(context, "2468"))
        val secondSalt = securityPrefs().getString("backup_pin_salt", null)
        val secondHash = securityPrefs().getString("backup_pin_hash", null)

        assertNotNull(firstSalt)
        assertNotNull(secondSalt)
        assertNotEquals("Each PIN write must use a unique random salt", firstSalt, secondSalt)
        assertNotEquals("Distinct salts must produce distinct derived hashes", firstHash, secondHash)
        assertTrue(BiometricAuthManager.verifyBackupPin(context, "2468"))
    }

    @Test
    fun testRepeatedFailedAttemptsTriggerRateLimitAndRecoverAfterCooldownOrReset() {
        var fakeNowMs = 1_000_000L
        BiometricAuthManager.timeProvider = { fakeNowMs }
        assertTrue(BiometricAuthManager.setBackupPin(context, "2580"))

        val maxAttempts = BiometricAuthManager.MAX_ATTEMPTS_PER_WINDOW
        for (attempt in 1 until maxAttempts) {
            val result = BiometricAuthManager.verifyBackupPinWithStatus(context, "0000")
            assertEquals(PinVerificationResult.InvalidPin(maxAttempts - attempt), result)
        }

        // 5th consecutive wrong attempt triggers rate-limit cooldown (30s)
        val lockoutResult = BiometricAuthManager.verifyBackupPinWithStatus(context, "0000")
        assertTrue(lockoutResult is PinVerificationResult.RateLimited)
        assertEquals(30L, (lockoutResult as PinVerificationResult.RateLimited).remainingSeconds)

        // Even the correct PIN is blocked during active cooldown
        val blockedEvenWithValidPin = BiometricAuthManager.verifyBackupPinWithStatus(context, "2580")
        assertTrue(blockedEvenWithValidPin is PinVerificationResult.RateLimited)

        // Advancing time past 30s cooldown automatically restores verification
        fakeNowMs += 31_000L
        assertEquals(
            PinVerificationResult.Success,
            BiometricAuthManager.verifyBackupPinWithStatus(context, "2580")
        )

        // Trigger cooldown again and verify recovery path (e.g., biometric unlock clearing rate limit)
        repeat(maxAttempts) {
            BiometricAuthManager.verifyBackupPinWithStatus(context, "9999")
        }
        assertTrue(BiometricAuthManager.getRemainingLockoutSeconds(context) > 0L)
        BiometricAuthManager.resetRateLimit(context)
        assertEquals(0L, BiometricAuthManager.getRemainingLockoutSeconds(context))
        assertEquals(
            PinVerificationResult.Success,
            BiometricAuthManager.verifyBackupPinWithStatus(context, "2580")
        )
    }

    @Test
    fun testCheckBiometricHardwareStatusDoesNotCrash() {
        val status = BiometricAuthManager.checkBiometricStatus(context)
        assertNotNull(status)
        assertTrue(status is BiometricHardwareStatus)
        assertNotNull(status.title)
        assertNotNull(status.description)
    }
}
