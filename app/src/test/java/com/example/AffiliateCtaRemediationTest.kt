package com.example

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.model.AffiliatePartnerOffer
import com.example.model.AffiliateRepository
import com.example.model.CalculatorType
import com.example.ui.components.AffiliateContextualCard
import com.example.ui.components.AffiliateOfferDetailSheet
import com.example.ui.components.AffiliatePartnerShowcaseSection
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ThemeMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AffiliateCtaRemediationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `affiliate repository gates unverified placeholder partner placements`() {
        assertFalse(AffiliateRepository.isAffiliateEnabled)
        assertTrue(AffiliateRepository.activeOffers.isEmpty())
        CalculatorType.entries.forEach { calc ->
            assertNull(AffiliateRepository.getActiveOfferForCalculator(calc))
        }
        AffiliateRepository.featuredOffers.forEach { offer ->
            assertFalse(offer.hasVerifiedDestination)
            assertTrue(offer.promoCode.isBlank())
        }
    }

    @Test
    fun `hasVerifiedDestination requires both active flag and https url`() {
        val sample = AffiliateRepository.featuredOffers.first()
        assertFalse(sample.copy(isIntegrationActive = true, partnerUrl = null).hasVerifiedDestination)
        assertFalse(sample.copy(isIntegrationActive = true, partnerUrl = "http://insecure.example.com").hasVerifiedDestination)
        assertFalse(sample.copy(isIntegrationActive = false, partnerUrl = "https://partner.example.com").hasVerifiedDestination)
        assertTrue(sample.copy(isIntegrationActive = true, partnerUrl = "https://partner.example.com").hasVerifiedDestination)
    }

    @Test
    fun `contextual card and partner showcase render nothing when affiliate offers are unverified`() {
        val sampleOffer: AffiliatePartnerOffer = AffiliateRepository.featuredOffers.first()

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                AffiliateContextualCard(offer = sampleOffer)
                AffiliatePartnerShowcaseSection()
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("affiliate_card_${sampleOffer.id}").assertDoesNotExist()
        composeTestRule.onNodeWithTag("affiliate_cta_${sampleOffer.id}").assertDoesNotExist()
        composeTestRule.onNodeWithText("Smart Wealth Partner Deals").assertDoesNotExist()
    }

    @Test
    fun `detail sheet hides promo code and disables cta when partner destination is unverified`() {
        val sampleOffer = AffiliateRepository.featuredOffers.first()

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                AffiliateOfferDetailSheet(
                    offer = sampleOffer,
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("NEXZYFREE").assertDoesNotExist()
        composeTestRule.onNodeWithText("Partner Promo Code").assertDoesNotExist()
        composeTestRule.onNodeWithText("Partner Link Unavailable").assertExists()
        composeTestRule.onNodeWithTag("claim_partner_deal_button").assertIsNotEnabled()
    }
}
