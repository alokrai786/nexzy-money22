package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.security.BiometricAuthManager
import com.example.security.BiometricHardwareStatus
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

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        // Reset shared preferences before each test
        context.getSharedPreferences("nexzy_security_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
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
    fun testDefaultBackupPinIs1234() {
        assertEquals("1234", BiometricAuthManager.getBackupPin(context))
        assertTrue(BiometricAuthManager.verifyBackupPin(context, "1234"))
        assertFalse(BiometricAuthManager.verifyBackupPin(context, "0000"))
    }

    @Test
    fun testUpdateBackupPinAndVerification() {
        BiometricAuthManager.setBackupPin(context, "9876")
        assertEquals("9876", BiometricAuthManager.getBackupPin(context))
        assertTrue(BiometricAuthManager.verifyBackupPin(context, "9876"))
        assertFalse(BiometricAuthManager.verifyBackupPin(context, "1234"))
    }

    @Test
    fun testInvalidBackupPinDoesNotOverwriteValidPin() {
        BiometricAuthManager.setBackupPin(context, "5678")
        // Invalid pin with letters should be rejected
        BiometricAuthManager.setBackupPin(context, "abcd")
        assertEquals("5678", BiometricAuthManager.getBackupPin(context))

        // Too short should be rejected
        BiometricAuthManager.setBackupPin(context, "12")
        assertEquals("5678", BiometricAuthManager.getBackupPin(context))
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
