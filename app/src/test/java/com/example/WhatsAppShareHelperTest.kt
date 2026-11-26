package com.example

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.utils.WhatsAppShareHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WhatsAppShareHelperTest {

    @Test
    fun `shareCalculationToEmail launches chooser intent with subject, primary result, metrics, and link`() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        WhatsAppShareHelper.shareCalculationToEmail(
            context = app,
            calculatorTitle = "Income Tax Calculator",
            primaryResultText = "₹97,500",
            supportingMetrics = listOf(
                "Recommended Regime" to "New Regime",
                "Tax Saved" to "₹27,300"
            )
        )

        val launched = shadowOf(app).nextStartedActivity
        assertNotNull("Expected email chooser intent to be started", launched)
        assertEquals(Intent.ACTION_CHOOSER, launched.action)
        assertTrue((launched.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

        @Suppress("DEPRECATION")
        val targetIntent = launched.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("Expected wrapped email intent inside chooser", targetIntent)
        assertEquals("NexzyMoney Report: Income Tax Calculator", targetIntent!!.getStringExtra(Intent.EXTRA_SUBJECT))

        val body = targetIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(body.contains("Income Tax Calculator: ₹97,500"))
        assertTrue(body.contains("Recommended Regime: New Regime"))
        assertTrue(body.contains("Tax Saved: ₹27,300"))
        assertTrue(body.contains(WhatsAppShareHelper.OFFICIAL_APP_LINK))
    }

    @Test
    fun `shareTextViaEmail sets subject and body cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        WhatsAppShareHelper.shareTextViaEmail(
            context = app,
            subject = "Custom Subject",
            body = "Custom financial breakdown"
        )

        val launched = shadowOf(app).nextStartedActivity
        assertNotNull(launched)
        assertEquals(Intent.ACTION_CHOOSER, launched.action)

        @Suppress("DEPRECATION")
        val targetIntent = launched.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals("Custom Subject", targetIntent!!.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals("Custom financial breakdown", targetIntent.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun `shareCalculationToWhatsApp falls back to sharesheet when WhatsApp is not installed`() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        WhatsAppShareHelper.shareCalculationToWhatsApp(
            context = app,
            calculatorTitle = "SIP Planner",
            primaryResultText = "₹23,23,391",
            supportingMetrics = listOf("Invested" to "₹12,00,000")
        )

        val launched = shadowOf(app).nextStartedActivity
        assertNotNull(launched)
        assertEquals(Intent.ACTION_CHOOSER, launched.action)

        @Suppress("DEPRECATION")
        val targetIntent = launched.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        val text = targetIntent!!.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(text.contains("SIP Planner is ₹23,23,391"))
        assertTrue(text.contains("Invested: ₹12,00,000"))
    }
}
