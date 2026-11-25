package com.example.data.repository

import com.example.model.CardDataConfidence
import com.example.model.CardFeeTier
import com.example.model.CardNetwork
import com.example.model.CardRecommendationCategory
import com.example.model.CardSpendingCategory
import com.example.model.CategoryRewardRule
import com.example.model.CreditCardProduct
import com.example.model.OfficialCardSource
import com.example.model.RewardUnitType

/**
 * Curated, locally bundled repository of 20 verified Indian credit cards from major RBI-regulated issuers.
 * Terms are grounded in official issuer product pages, Key Fact Statements (KFS), and MITC schedules.
 * Unknown or unverified underwriting thresholds are explicitly marked "Not verified" rather than guessed.
 */
object IndianCreditCardRepository {

    const val DATASET_VERIFIED_DATE = "2026-11-21"

    val allCards: List<CreditCardProduct> = listOf(
        // 1. CASHBACK SBI Card
        CreditCardProduct(
            id = "sbi_cashback",
            bankName = "SBI Card",
            cardName = "CASHBACK SBI Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.MASTERCARD),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 999.0,
            annualFeeInr = 999.0,
            annualFeeWaiverSpendInr = 200_000.0,
            feeSummaryText = "₹999 + GST (waived on ₹2,00,000 annual spend)",
            rewardUnitType = RewardUnitType.CASHBACK_INR,
            pointValueInr = 1.0,
            baseRewardPercent = 1.0,
            baseMonthlyCapInr = 2_000.0,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 2_000.0,
                    partnerNote = "5% cashback on eligible online spends (capped at ₹2,000/statement cycle)"
                )
            ),
            combinedMonthlyAcceleratedCapInr = 4_000.0,
            excludedTransactions = listOf(
                "Utilities, Insurance, Fuel, Rent, Wallet loads, Education, Jewellery, Railways, Govt, Tolls, EMI"
            ),
            minimumSpendRule = "Cashback auto-credited to SBI Card account within 2 working days of statement generation",
            redemptionRestrictions = "Auto-credit statement cashback; zero redemption fee",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Does not expire (direct statement cashback)",
            loungeAccessSummary = "Not included",
            fuelBenefitsSummary = "1% fuel surcharge waiver (₹500–₹3,000, max ₹100/cycle); no 5%/1% cashback on fuel",
            travelBenefitsSummary = "5% online cashback applies on eligible flight/hotel merchant MCCs (non-railways)",
            shoppingBenefitsSummary = "5% cashback across eligible online merchants up to ₹2,000/cycle",
            diningBenefitsSummary = "5% on eligible online food apps; 1% offline POS dining",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "3.5% + GST (per SBI Card MITC)",
            officialIncomeEligibility = "Not verified (issuer underwriting based on credit profile & income)",
            officialCreditScorePolicy = "Not verified (subject to SBI Card underwriting)",
            pros = listOf(
                "5% cashback across most online merchants without single-brand lock-in",
                "Auto-credited direct cashback with zero redemption fee"
            ),
            cons = listOf(
                "Excludes utilities, rent, fuel, insurance, jewellery, railways, and wallet loads",
                "₹2,000/cycle online cap limits high-spend months"
            ),
            importantLimitations = listOf(
                "Utilities, insurance, fuel, rent, jewellery, wallet loads & railways earn 0% cashback",
                "Combined monthly cashback cap applies across online (₹2,000) & offline (₹2,000)"
            ),
            officialSources = listOf(
                OfficialCardSource("SBI Card Official Product Page", "https://www.sbicard.com/en/personal/credit-cards/rewards/cashback-sbi-card.page")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_CASHBACK,
                CardRecommendationCategory.BEST_SHOPPING,
                CardRecommendationCategory.BEST_LOW_FEE
            )
        ),

        // 2. HDFC Millennia Credit Card
        CreditCardProduct(
            id = "hdfc_millennia",
            bankName = "HDFC Bank",
            cardName = "HDFC Millennia Credit Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.MASTERCARD),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 1_000.0,
            annualFeeInr = 1_000.0,
            annualFeeWaiverSpendInr = 100_000.0,
            feeSummaryText = "₹1,000 + GST (waived on ₹1,00,000 annual spend)",
            rewardUnitType = RewardUnitType.CASHBACK_POINTS,
            pointValueInr = 1.0,
            baseRewardPercent = 1.0,
            baseMonthlyCapInr = 1_500.0,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 1_000.0,
                    partnerNote = "5% CashPoints on Amazon, Flipkart, Myntra, Tata CLiQ, Cult.fit & Sony LIV (1,000 pts/mo combined cap)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.DINING,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 1_000.0,
                    partnerNote = "5% CashPoints on Swiggy & Zomato (shares 1,000 pts/mo partner cap)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ENTERTAINMENT,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 1_000.0,
                    partnerNote = "5% CashPoints on BookMyShow & Sony LIV (shares 1,000 pts/mo partner cap)"
                )
            ),
            combinedMonthlyAcceleratedCapInr = 1_000.0,
            excludedTransactions = listOf(
                "Fuel, Wallet loads, Rent, Government transactions, Third-party education apps"
            ),
            minimumSpendRule = "Minimum 500 CashPoints required for ₹1/point statement credit redemption",
            redemptionRestrictions = "Max 3,000 CashPoints/month redeemable against statement balance (1 CashPoint = ₹1)",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "CashPoints expire 2 years from date of accumulation",
            loungeAccessSummary = "Milestone-based domestic lounge / ₹1,000 gift voucher on ₹1,00,000 quarterly spend",
            fuelBenefitsSummary = "1% fuel surcharge waiver (₹400–₹5,000, max ₹250/cycle)",
            travelBenefitsSummary = "5% CashPoints on Uber rides (shared partner cap); milestone vouchers",
            shoppingBenefitsSummary = "5% on Amazon, Flipkart, Myntra & Tata CLiQ up to 1,000 CashPoints/month",
            diningBenefitsSummary = "5% on Swiggy & Zomato + Good Food Trail dining offers",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "3.5% + GST (per HDFC KFS)",
            officialIncomeEligibility = "Salaried: ~₹35,000+/mo; Self-Employed: ITR > ₹6L p.a. (indicative; check bank offer)",
            minSuggestedMonthlyIncomeInr = 35_000.0,
            officialCreditScorePolicy = "Not verified (subject to HDFC Bank underwriting)",
            pros = listOf(
                "5% CashPoints across top 10 youth & e-commerce partners",
                "Low ₹1,00,000 annual spend waiver threshold"
            ),
            cons = listOf(
                "1,000 CashPoints/month cap on 5% partner category (₹20,000/mo spend ceiling)",
                "CashPoints expire after 2 years"
            ),
            importantLimitations = listOf(
                "Minimum 500 CashPoints required for statement credit redemption",
                "Partner 5% cap shared across all 10 merchants (max 1,000 pts/month)"
            ),
            officialSources = listOf(
                OfficialCardSource("HDFC Bank Millennia", "https://www.hdfcbank.com/personal/pay/cards/millennia-cards/millennia-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_CASHBACK,
                CardRecommendationCategory.BEST_SHOPPING,
                CardRecommendationCategory.BEST_LOW_FEE
            )
        ),

        // 3. Swiggy HDFC Bank Credit Card
        CreditCardProduct(
            id = "swiggy_hdfc",
            bankName = "HDFC Bank",
            cardName = "Swiggy HDFC Bank Credit Card",
            networks = listOf(CardNetwork.MASTERCARD),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 500.0,
            annualFeeInr = 500.0,
            annualFeeWaiverSpendInr = 200_000.0,
            feeSummaryText = "₹500 + GST (spend waiver subject to bank MITC / ₹2,00,000 tier)",
            rewardUnitType = RewardUnitType.CASHBACK_INR,
            pointValueInr = 1.0,
            baseRewardPercent = 1.0,
            baseMonthlyCapInr = 500.0,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.DINING,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 1_500.0,
                    partnerNote = "10% cashback on Swiggy Food & Dineout (capped ₹1,500/cycle)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.GROCERIES,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 1_500.0,
                    partnerNote = "10% cashback on Swiggy Instamart (shares ₹1,500 Swiggy cycle cap)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 1_500.0,
                    partnerNote = "5% cashback on eligible online shopping MCCs (capped ₹1,500/cycle)"
                )
            ),
            excludedTransactions = listOf(
                "Swiggy Money wallet, Swiggy Liquor, Swiggy Minis, Fuel, Rent, Jewellery, Govt, Gift cards, Wallet loads"
            ),
            minimumSpendRule = "Cashback auto-credited directly to card statement balance",
            redemptionRestrictions = "Auto-adjusted in monthly statement; excludes non-eligible MCCs",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Does not expire (direct statement cashback)",
            loungeAccessSummary = "Not included",
            fuelBenefitsSummary = "Excluded from cashback; standard surcharge rules apply",
            travelBenefitsSummary = "5% on eligible online travel MCCs if classified under eligible online merchant codes",
            shoppingBenefitsSummary = "5% across eligible online merchants up to ₹1,500/cycle",
            diningBenefitsSummary = "10% on Swiggy food delivery & Dineout + complimentary Swiggy One (welcome offer)",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "3.5% + GST (standard HDFC co-branded schedule)",
            officialIncomeEligibility = "Not verified (subject to HDFC Bank / Swiggy eligibility offer)",
            officialCreditScorePolicy = "Not verified (subject to HDFC Bank underwriting)",
            pros = listOf(
                "10% cashback on Swiggy Food, Instamart & Dineout + 5% online shopping",
                "Low ₹500 + GST fee with direct statement cashback"
            ),
            cons = listOf(
                "1% other-spends bucket capped at ₹500/billing cycle",
                "Excludes Swiggy Money wallet, fuel, rent, jewellery, and gift cards"
            ),
            importantLimitations = listOf(
                "Swiggy 10% cashback (₹1,500/mo) and Online 5% (₹1,500/mo) have separate hard monthly caps"
            ),
            officialSources = listOf(
                OfficialCardSource("HDFC Swiggy Credit Card", "https://www.hdfcbank.com/personal/pay/cards/credit-cards/swiggy-hdfc-bank-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_CASHBACK,
                CardRecommendationCategory.BEST_SHOPPING,
                CardRecommendationCategory.BEST_LOW_FEE
            )
        ),

        // 4. Amazon Pay ICICI Bank Credit Card
        CreditCardProduct(
            id = "icici_amazon_pay",
            bankName = "ICICI Bank",
            cardName = "Amazon Pay ICICI Bank Credit Card",
            networks = listOf(CardNetwork.VISA),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 0.0,
            annualFeeInr = 0.0,
            gstApplicable = false,
            annualFeeWaiverSpendInr = null,
            feeSummaryText = "Lifetime Free (₹0 joining, ₹0 annual fee)",
            rewardUnitType = RewardUnitType.CASHBACK_INR,
            pointValueInr = 1.0,
            baseRewardPercent = 1.0,
            baseMonthlyCapInr = null,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 5.0,
                    partnerNote = "5% for Amazon Prime members on Amazon.in (3% for non-Prime); 2% on 100+ Pay partners"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.UTILITIES,
                    earnRatePercent = 2.0,
                    partnerNote = "2% cashback on bill payments/recharges via Amazon Pay"
                )
            ),
            excludedTransactions = listOf(
                "Fuel purchases, EMI conversions, gold purchases & select excluded utility/rent categories"
            ),
            minimumSpendRule = "No minimum spend for cashback credit; uncapped earnings on Amazon.in",
            redemptionRestrictions = "Credited as Amazon Pay balance within 2 working days of statement generation",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "1% / 5% Amazon Pay balance follows Amazon Pay Gift Card validity terms",
            loungeAccessSummary = "Not included",
            fuelBenefitsSummary = "1% fuel surcharge waiver at petrol pumps; 0% reward on fuel",
            travelBenefitsSummary = "5% (Prime) / 3% (non-Prime) on flights/hotels booked on Amazon.in",
            shoppingBenefitsSummary = "Uncapped 5% (Prime) / 3% (non-Prime) cashback on Amazon India",
            diningBenefitsSummary = "1% on general dining; up to 15% ICICI Culinary Treats dining offers",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "1.99% (per ICICI reduced international markup schedule)",
            officialIncomeEligibility = "Not verified (invitation / ICICI eligibility criteria)",
            officialCreditScorePolicy = "Not verified (subject to ICICI Bank credit checks)",
            pros = listOf(
                "Lifetime Free with zero joining or annual fee",
                "Uncapped 5% cashback on Amazon.in for Prime members + auto-credit"
            ),
            cons = listOf(
                "Cashback is credited to Amazon Pay balance rather than card statement",
                "3% on Amazon if you do not hold Amazon Prime; no airport lounge access"
            ),
            importantLimitations = listOf(
                "5% headline rate applies only to Amazon Prime members on Amazon.in (non-Prime earns 3%)"
            ),
            officialSources = listOf(
                OfficialCardSource("ICICI Amazon Pay Card", "https://www.icicibank.com/personal-banking/cards/credit-card/amazon-pay-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LIFETIME_FREE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_LIFETIME_FREE,
                CardRecommendationCategory.BEST_SHOPPING,
                CardRecommendationCategory.BEST_CASHBACK
            )
        ),

        // 5. Tata Neu Infinity HDFC Bank Credit Card (RuPay / UPI)
        CreditCardProduct(
            id = "tata_neu_infinity_hdfc",
            bankName = "HDFC Bank",
            cardName = "Tata Neu Infinity HDFC Credit Card",
            networks = listOf(CardNetwork.RUPAY, CardNetwork.VISA),
            isRuPayAvailable = true,
            supportsUpiRewards = true,
            upiRewardRatePercent = 1.5,
            upiMonthlyCapInr = 500.0,
            joiningFeeInr = 1_499.0,
            annualFeeInr = 1_499.0,
            annualFeeWaiverSpendInr = 300_000.0,
            feeSummaryText = "₹1,499 + GST (waived on ₹3,00,000 annual spend)",
            rewardUnitType = RewardUnitType.NEUCOINS,
            pointValueInr = 1.0,
            baseRewardPercent = 1.5,
            baseMonthlyCapInr = null,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.GROCERIES,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 2_000.0,
                    partnerNote = "Up to 10% total on BigBasket with NeuPass (5% card + 5% NeuPass); grocery capped 2,000 NeuCoins/mo"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 5.0,
                    partnerNote = "5% via card + 5% NeuPass on Tata Neu, Croma, Tata CLiQ & Air India Express"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.UTILITIES,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 2_000.0,
                    partnerNote = "5% on Tata Neu utility payments (utilities/telecom capped 2,000 NeuCoins/mo)"
                )
            ),
            excludedTransactions = listOf(
                "Fuel, Wallet loads, Rent, Government payments, EMI & Jewellery limits per MITC"
            ),
            minimumSpendRule = "RuPay UPI 1.5% total cashback requires payments via Tata Neu UPI ID (0.5% bank + 1% Tata Neu)",
            redemptionRestrictions = "1 NeuCoin = ₹1 redeemable on Tata Neu partner apps (BigBasket, Croma, 1mg, Air India, Taj)",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "NeuCoins follow Tata Neu Pass expiry schedule (typically 365 days from earn)",
            loungeAccessSummary = "8 complimentary domestic (2/quarter) + 4 international lounge visits/year (subject to bank T&Cs)",
            fuelBenefitsSummary = "1% fuel surcharge waiver (max ₹500/cycle); 0% NeuCoins on fuel",
            travelBenefitsSummary = "5%+ on Air India / IHCL Taj via Tata Neu + domestic & international lounges",
            shoppingBenefitsSummary = "Up to 10% total value-back on Croma, Tata CLiQ & Westside (with NeuPass)",
            diningBenefitsSummary = "Up to 10% at IHCL Taj Qmin & partner dining; 1.5% elsewhere",
            upiCompatibilitySummary = "RuPay UPI enabled — up to 1.5% on Tata Neu UPI (capped 500 NeuCoins/mo)",
            forexMarkupText = "2.0% + GST",
            isZeroOrLowForex = true,
            officialIncomeEligibility = "Salaried: ₹1,00,000+/mo; Self-Employed: ITR > ₹12L p.a. (indicative HDFC tier)",
            minSuggestedMonthlyIncomeInr = 100_000.0,
            officialCreditScorePolicy = "Not verified (subject to HDFC Bank underwriting)",
            pros = listOf(
                "Strong RuPay UPI card with 1.5% UPI rewards & 2% low forex markup",
                "Domestic + international lounge access and BigBasket/Croma rewards"
            ),
            cons = listOf(
                "NeuCoins can only be redeemed within Tata Neu ecosystem, not cash statement credit",
                "UPI rewards capped at 500 NeuCoins/month; groceries/utilities capped at 2,000/month"
            ),
            importantLimitations = listOf(
                "Full 1.5% UPI rate requires paying via Tata Neu UPI ID (capped 500 NeuCoins/mo)",
                "Rewards earned as NeuCoins for Tata ecosystem redemption only"
            ),
            officialSources = listOf(
                OfficialCardSource("HDFC Tata Neu Infinity", "https://www.hdfcbank.com/personal/pay/cards/credit-cards/tata-neu-infinity-hdfc-bank-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.MID_TIER,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_RUPAY_UPI,
                CardRecommendationCategory.BEST_TRAVEL,
                CardRecommendationCategory.BEST_SHOPPING
            )
        ),

        // 6. Tata Neu Plus HDFC Bank Credit Card (RuPay / Low Fee)
        CreditCardProduct(
            id = "tata_neu_plus_hdfc",
            bankName = "HDFC Bank",
            cardName = "Tata Neu Plus HDFC Credit Card",
            networks = listOf(CardNetwork.RUPAY, CardNetwork.VISA),
            isRuPayAvailable = true,
            supportsUpiRewards = true,
            upiRewardRatePercent = 1.0,
            upiMonthlyCapInr = 500.0,
            joiningFeeInr = 499.0,
            annualFeeInr = 499.0,
            annualFeeWaiverSpendInr = 100_000.0,
            feeSummaryText = "₹499 + GST (waived on ₹1,00,000 annual spend)",
            rewardUnitType = RewardUnitType.NEUCOINS,
            pointValueInr = 1.0,
            baseRewardPercent = 1.0,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.GROCERIES,
                    earnRatePercent = 2.0,
                    monthlyCapInr = 1_000.0,
                    partnerNote = "2% via card (+5% NeuPass = 7% total) on BigBasket; grocery capped per Tata Neu schedule"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 2.0,
                    partnerNote = "2% card + 5% NeuPass on Tata Neu partner brands"
                )
            ),
            excludedTransactions = listOf("Fuel, Wallet loads, Rent, Government spends"),
            minimumSpendRule = "1% RuPay UPI rewards requires Tata Neu UPI ID",
            redemptionRestrictions = "1 NeuCoin = ₹1 inside Tata Neu partner apps",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "365 days from earn date",
            loungeAccessSummary = "4 complimentary domestic airport lounge visits/year (1/quarter, spend criteria may apply)",
            fuelBenefitsSummary = "1% fuel surcharge waiver (max ₹250/cycle)",
            travelBenefitsSummary = "2%+ on Air India / Tata travel bookings via Tata Neu",
            shoppingBenefitsSummary = "Up to 7% total with NeuPass across Croma, BigBasket & Tata CLiQ",
            diningBenefitsSummary = "1% base on dining; up to 7% at IHCL/Qmin",
            upiCompatibilitySummary = "RuPay UPI enabled — 1% via Tata Neu UPI (capped 500 NeuCoins/mo)",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Salaried: ₹25,000+/mo; Self-Employed: ITR > ₹6L p.a. (indicative)",
            minSuggestedMonthlyIncomeInr = 25_000.0,
            officialCreditScorePolicy = "Not verified (subject to HDFC Bank underwriting)",
            pros = listOf(
                "Accessible ₹499 + GST card with ₹1,00,000 annual waiver & RuPay UPI support",
                "Includes 4 domestic lounge visits/year and Tata ecosystem rewards"
            ),
            cons = listOf(
                "Lower 1% base rate & ecosystem-only NeuCoin redemption",
                "UPI rewards capped at 500 NeuCoins/month"
            ),
            importantLimitations = listOf(
                "1% UPI rate requires Tata Neu UPI ID; caps apply on grocery, utility & UPI"
            ),
            officialSources = listOf(
                OfficialCardSource("HDFC Tata Neu Plus", "https://www.hdfcbank.com/personal/pay/cards/credit-cards/tata-neu-plus-hdfc-bank-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_RUPAY_UPI,
                CardRecommendationCategory.BEST_LOW_FEE
            )
        ),

        // 7. Axis Bank ACE Credit Card
        CreditCardProduct(
            id = "axis_ace",
            bankName = "Axis Bank",
            cardName = "Axis Bank ACE Credit Card",
            networks = listOf(CardNetwork.VISA),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 499.0,
            annualFeeInr = 499.0,
            annualFeeWaiverSpendInr = 200_000.0,
            feeSummaryText = "₹499 + GST (waived on ₹2,00,000 annual spend)",
            rewardUnitType = RewardUnitType.CASHBACK_INR,
            pointValueInr = 1.0,
            baseRewardPercent = 1.5,
            baseMonthlyCapInr = null,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.UTILITIES,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 500.0,
                    partnerNote = "5% on utility/DTH/mobile bills strictly via Google Pay (shares ₹500/cycle cap)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.DINING,
                    earnRatePercent = 4.0,
                    monthlyCapInr = 500.0,
                    partnerNote = "4% on Swiggy, Zomato & Ola (shares ₹500/cycle cap with 5% utilities)"
                )
            ),
            combinedMonthlyAcceleratedCapInr = 500.0,
            excludedTransactions = listOf(
                "Fuel, EMI, Wallet loads, Cash advances, Rent, Gold/Jewellery, Insurance, Education"
            ),
            minimumSpendRule = "Auto-credited statement cashback; Google Pay Android required for 5% utilities",
            redemptionRestrictions = "Auto-credited directly to card statement; zero redemption fee",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Does not expire (direct statement cashback)",
            loungeAccessSummary = "4 complimentary domestic airport lounges/year (subject to ₹50,000 spend in prior 3 months)",
            fuelBenefitsSummary = "1% fuel surcharge waiver (₹400–₹4,000, max ₹500/cycle)",
            travelBenefitsSummary = "4% on Ola rides (shared cap) + 1.5% uncapped on travel bookings",
            shoppingBenefitsSummary = "1.5% uncapped cashback on eligible online & offline shopping",
            diningBenefitsSummary = "4% on Swiggy/Zomato (shared ₹500 cap) + Axis EazyDiner dining discounts",
            upiCompatibilitySummary = "Visa network (not RuPay UPI)",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Not verified (Axis Bank underwriting & eligibility offer)",
            officialCreditScorePolicy = "Not verified (subject to Axis Bank underwriting)",
            pros = listOf(
                "Strong 1.5% uncapped base cashback on everyday online/offline spends",
                "5% on utilities via Google Pay & 4% on Swiggy/Zomato/Ola"
            ),
            cons = listOf(
                "5% and 4% categories share a tight ₹500/cycle combined cap",
                "5% utility cashback works only on Android Google Pay"
            ),
            importantLimitations = listOf(
                "Combined accelerated cashback cap of ₹500/month across 5% & 4% tiers",
                "Lounge access requires ₹50,000 quarterly spend"
            ),
            officialSources = listOf(
                OfficialCardSource("Axis Bank ACE Credit Card", "https://www.axisbank.com/retail/cards/credit-card/axis-bank-ace-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_CASHBACK,
                CardRecommendationCategory.BEST_LOW_FEE
            )
        ),

        // 8. Airtel Axis Bank Credit Card
        CreditCardProduct(
            id = "axis_airtel",
            bankName = "Axis Bank",
            cardName = "Airtel Axis Bank Credit Card",
            networks = listOf(CardNetwork.MASTERCARD, CardNetwork.RUPAY),
            isRuPayAvailable = true,
            supportsUpiRewards = false,
            joiningFeeInr = 500.0,
            annualFeeInr = 500.0,
            annualFeeWaiverSpendInr = 200_000.0,
            feeSummaryText = "₹500 + GST (waived on ₹2,00,000 annual spend)",
            rewardUnitType = RewardUnitType.CASHBACK_INR,
            pointValueInr = 1.0,
            baseRewardPercent = 1.0,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.UTILITIES,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 250.0,
                    partnerNote = "25% Airtel bills & 10% utilities on Airtel Thanks App (dynamically capped by base spend per updated MITC)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.DINING,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 200.0,
                    partnerNote = "10% value back on Zomato (capped ₹200/partner/month)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.GROCERIES,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 200.0,
                    partnerNote = "10% value back on Blinkit (capped ₹200/partner/month)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ENTERTAINMENT,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 200.0,
                    partnerNote = "10% value back on District Movies (capped ₹200/partner/month)"
                )
            ),
            excludedTransactions = listOf("Fuel, Rent, Wallet loads, EMI, Jewellery, Insurance, Education"),
            minimumSpendRule = "Updated MITC caps Airtel 25% at 2x base cashback and 10% utilities at 1x base cashback earned in that cycle",
            redemptionRestrictions = "Auto-credited as statement credit; Airtel Thanks App required for bill cashback",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Does not expire (direct statement cashback)",
            loungeAccessSummary = "4 complimentary domestic lounges/year (quarterly spend criteria apply)",
            fuelBenefitsSummary = "1% fuel surcharge waiver (max ₹500/month)",
            travelBenefitsSummary = "1% base cashback on travel spends",
            shoppingBenefitsSummary = "1% base cashback on general retail shopping",
            diningBenefitsSummary = "10% on Zomato (max ₹200/mo) + EazyDiner Axis partner discounts",
            upiCompatibilitySummary = "RuPay variant available for UPI payments; accelerated cashback applies only on partner Ecom flows",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Not verified (subject to Axis Bank underwriting)",
            officialCreditScorePolicy = "Not verified (subject to Axis Bank underwriting)",
            pros = listOf(
                "25% on Airtel bills & 10% on utilities, Zomato, Blinkit & District",
                "Low ₹500 + GST fee with RuPay variant option"
            ),
            cons = listOf(
                "Utility & Airtel caps now scale dynamically with 1x/2x base cashback earned",
                "Strict ₹200/month per-partner cap on Zomato, Blinkit & District"
            ),
            importantLimitations = listOf(
                "Dynamic cap rule: 25% Airtel & 10% utility cashback require enough 1% base retail spend to unlock"
            ),
            officialSources = listOf(
                OfficialCardSource("Airtel Axis Bank Card", "https://www.axisbank.com/retail/cards/credit-card/airtel-axis-bank-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_CASHBACK,
                CardRecommendationCategory.BEST_LOW_FEE,
                CardRecommendationCategory.BEST_RUPAY_UPI
            )
        ),

        // 9. Flipkart Axis Bank Credit Card
        CreditCardProduct(
            id = "axis_flipkart",
            bankName = "Axis Bank",
            cardName = "Flipkart Axis Bank Credit Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.MASTERCARD),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 500.0,
            annualFeeInr = 500.0,
            annualFeeWaiverSpendInr = 350_000.0,
            feeSummaryText = "₹500 + GST (waived on ₹3,50,000 annual spend)",
            rewardUnitType = RewardUnitType.CASHBACK_INR,
            pointValueInr = 1.0,
            baseRewardPercent = 1.5,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 5.0,
                    quarterlyCapInr = 4_000.0,
                    partnerNote = "5% on Flipkart & 7.5% on Myntra (capped ₹4,000/quarter per merchant)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.TRAVEL,
                    earnRatePercent = 5.0,
                    quarterlyCapInr = 4_000.0,
                    partnerNote = "5% on Cleartrip flight/hotel bookings (capped ₹4,000/quarter)"
                )
            ),
            excludedTransactions = listOf(
                "Fuel, Utilities, Telecom, Insurance, Education, Rent, Wallet loads, Gold/Jewellery, EMI"
            ),
            minimumSpendRule = "Auto-credited statement cashback; quarterly cap ₹4,000 per merchant",
            redemptionRestrictions = "Direct statement credit; no redemption fee",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Does not expire (direct statement cashback)",
            loungeAccessSummary = "Not included (revised Axis terms)",
            fuelBenefitsSummary = "1% fuel surcharge waiver (₹400–₹4,000); 0% cashback",
            travelBenefitsSummary = "5% on Cleartrip up to ₹4,000/quarter",
            shoppingBenefitsSummary = "7.5% on Myntra & 5% on Flipkart (₹4,000/quarter cap each) + 1.5% elsewhere",
            diningBenefitsSummary = "1.5% base cashback on dining + EazyDiner partner discounts",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Not verified (subject to Axis Bank underwriting)",
            officialCreditScorePolicy = "Not verified (subject to Axis Bank underwriting)",
            pros = listOf(
                "7.5% on Myntra, 5% on Flipkart & Cleartrip, and 1.5% uncapped base",
                "Affordable ₹500 + GST fee"
            ),
            cons = listOf(
                "High ₹3,50,000 annual fee waiver threshold",
                "Excludes utilities, telecom, insurance & education from 1.5% base cashback"
            ),
            importantLimitations = listOf(
                "Accelerated Flipkart/Myntra/Cleartrip cashback capped at ₹4,000/statement quarter per merchant"
            ),
            officialSources = listOf(
                OfficialCardSource("Flipkart Axis Bank Card", "https://www.axisbank.com/retail/cards/credit-card/flipkart-axisbank-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_SHOPPING,
                CardRecommendationCategory.BEST_CASHBACK,
                CardRecommendationCategory.BEST_LOW_FEE
            )
        ),

        // 10. HSBC Live+ Credit Card
        CreditCardProduct(
            id = "hsbc_live_plus",
            bankName = "HSBC India",
            cardName = "HSBC Live+ Credit Card",
            networks = listOf(CardNetwork.VISA),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 999.0,
            annualFeeInr = 999.0,
            annualFeeWaiverSpendInr = 200_000.0,
            feeSummaryText = "₹999 + GST (waived on ₹2,00,000 annual spend)",
            rewardUnitType = RewardUnitType.CASHBACK_INR,
            pointValueInr = 1.0,
            baseRewardPercent = 1.5,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.DINING,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 1_200.0,
                    partnerNote = "10% cashback on dining & food delivery (Swiggy/Zomato; shared ₹1,200/cycle cap)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.GROCERIES,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 1_200.0,
                    partnerNote = "10% cashback on groceries (shares ₹1,200/cycle cap)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.UTILITIES,
                    earnRatePercent = 10.0,
                    monthlyCapInr = 1_200.0,
                    partnerNote = "10% cashback on eligible utility categories (shares ₹1,200/cycle cap)"
                )
            ),
            combinedMonthlyAcceleratedCapInr = 1_200.0,
            excludedTransactions = listOf(
                "Fuel, Wallet loads, Rent, Jewellery, Education, Government & EMI per HSBC T&Cs"
            ),
            minimumSpendRule = "Auto-credited cashback up to ₹1,200/month on accelerated categories",
            redemptionRestrictions = "Auto-credited to statement within billing cycle",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Does not expire (direct statement cashback)",
            loungeAccessSummary = "4 complimentary domestic airport lounges/year (1/quarter); check HSBC international/Live+ Reserve perks",
            fuelBenefitsSummary = "Excluded from cashback; standard pump surcharge terms",
            travelBenefitsSummary = "1.99% reduced forex markup + 1.5% unlimited cashback on flights/hotels",
            shoppingBenefitsSummary = "1.5% unlimited cashback across general online & offline shopping",
            diningBenefitsSummary = "10% cashback on restaurants & food delivery + Live+ Reserve dining discounts",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "1.99% + GST",
            isZeroOrLowForex = true,
            officialIncomeEligibility = "Salaried in select HSBC serviceable cities (min income per HSBC criteria)",
            officialCreditScorePolicy = "Not verified (subject to HSBC India credit policy)",
            pros = listOf(
                "10% cashback across dining, food delivery & groceries (up to ₹1,200/cycle)",
                "1.5% unlimited base cashback + 1.99% lower forex markup"
            ),
            cons = listOf(
                "Issued only in select HSBC India metro/serviceable cities",
                "Accelerated 10% cashback capped at ₹1,200/month combined"
            ),
            importantLimitations = listOf(
                "Combined 10% accelerated cap is ₹1,200 per billing cycle; city serviceability limits apply"
            ),
            officialSources = listOf(
                OfficialCardSource("HSBC Live+ Credit Card", "https://www.hsbc.co.in/credit-cards/products/live-plus/")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_CASHBACK,
                CardRecommendationCategory.BEST_LOW_FEE,
                CardRecommendationCategory.BEST_TRAVEL
            )
        ),

        // 11. Kiwi RuPay YES Bank Credit Card (Klick)
        CreditCardProduct(
            id = "kiwi_yes_bank",
            bankName = "YES Bank (via Kiwi)",
            cardName = "Kiwi YES Bank RuPay Credit Card",
            networks = listOf(CardNetwork.RUPAY),
            isRuPayAvailable = true,
            supportsUpiRewards = true,
            upiRewardRatePercent = 1.5,
            upiMonthlyCapInr = null,
            joiningFeeInr = 0.0,
            annualFeeInr = 0.0,
            gstApplicable = false,
            annualFeeWaiverSpendInr = null,
            feeSummaryText = "Lifetime Free (₹0 joining, ₹0 annual fee)",
            rewardUnitType = RewardUnitType.CASHBACK_INR,
            pointValueInr = 1.0,
            baseRewardPercent = 0.5,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.OFFLINE_SHOPPING,
                    earnRatePercent = 1.5,
                    partnerNote = "1.5% cashback on RuPay UPI Scan & Pay merchant transactions via Kiwi app (up to 5% with paid Neon)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.GROCERIES,
                    earnRatePercent = 1.5,
                    partnerNote = "1.5% on merchant UPI Scan & Pay via Kiwi app"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.DINING,
                    earnRatePercent = 1.5,
                    partnerNote = "1.5% on merchant UPI Scan & Pay via Kiwi app"
                )
            ),
            excludedTransactions = listOf(
                "P2P transfers, Fuel, Wallet loads, Rent, Government MCCs, Jewellery & utility exclusions per YES Bank"
            ),
            minimumSpendRule = "Base 1.5% UPI rate requires scanning & paying merchants via Kiwi app",
            redemptionRestrictions = "Kiwi rewards redeemable to bank/statement via Kiwi app; 5% rate requires paid Neon subscription",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Not verified uniformly (check Kiwi / YES Bank T&Cs)",
            loungeAccessSummary = "Airport lounge perks require paid Kiwi Neon milestone tiers (not included on free base)",
            fuelBenefitsSummary = "1% surcharge waiver on eligible fuel spends; 0% UPI rewards on fuel",
            travelBenefitsSummary = "0.5% online / 1.5% Kiwi UPI P2M",
            shoppingBenefitsSummary = "0.5% online spends; 1.5% merchant UPI QR via Kiwi",
            diningBenefitsSummary = "1.5% at restaurants accepting RuPay UPI via Kiwi",
            upiCompatibilitySummary = "Built specifically for RuPay UPI Scan & Pay via Kiwi (1.5% base, up to 5% with paid Neon)",
            forexMarkupText = "3.5% + GST (per YES Bank RuPay schedule)",
            officialIncomeEligibility = "Not verified (subject to YES Bank / Kiwi digital underwriting)",
            officialCreditScorePolicy = "Not verified (subject to YES Bank underwriting)",
            pros = listOf(
                "Lifetime Free RuPay credit card built specifically for daily UPI Scan & Pay",
                "1.5% cashback on eligible P2M UPI transactions via Kiwi app"
            ),
            cons = listOf(
                "0.5% reward rate on standard online card-number checkouts",
                "Upgraded 2%–5% rates & lounges require optional paid Kiwi Neon membership"
            ),
            importantLimitations = listOf(
                "1.5% UPI rate applies only on merchant QR payments via Kiwi app; P2P & fuel excluded"
            ),
            officialSources = listOf(
                OfficialCardSource("Kiwi YES Bank Card", "https://www.yesbank.in/personal-banking/yes-individual/cards/credit-cards/klick-rupay-credit-card"),
                OfficialCardSource("Kiwi Official", "https://gokiwi.in/")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LIFETIME_FREE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_RUPAY_UPI,
                CardRecommendationCategory.BEST_LIFETIME_FREE,
                CardRecommendationCategory.BEST_CASHBACK
            )
        ),

        // 12. Scapia Federal Bank Credit Card
        CreditCardProduct(
            id = "federal_scapia",
            bankName = "Federal Bank",
            cardName = "Scapia Federal Credit Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.RUPAY),
            isRuPayAvailable = true,
            supportsUpiRewards = true,
            upiRewardRatePercent = 2.0,
            joiningFeeInr = 0.0,
            annualFeeInr = 0.0,
            gstApplicable = false,
            annualFeeWaiverSpendInr = null,
            feeSummaryText = "Lifetime Free (₹0 joining, ₹0 annual fee)",
            rewardUnitType = RewardUnitType.REWARD_POINTS,
            pointValueInr = 0.20,
            baseRewardPercent = 2.0,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.TRAVEL,
                    earnRatePercent = 4.0,
                    partnerNote = "20% Scapia coins (= 4% value) on travel booked inside the Scapia app"
                )
            ),
            excludedTransactions = listOf(
                "Fuel, Rent, Wallet loads, Jewellery, Government & international spends earn 0% coins (0% forex applies)"
            ),
            minimumSpendRule = "Unlimited domestic airport lounge access requires ₹10,000+ monthly spend (Visa) / ₹15,000+ (RuPay)",
            redemptionRestrictions = "5 Scapia coins = ₹1 (redeemable only for flights, hotels, buses & trains in Scapia app)",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Not verified (subject to Scapia & Federal Bank T&Cs)",
            loungeAccessSummary = "Unlimited complimentary domestic airport lounge access upon meeting monthly spend criterion",
            fuelBenefitsSummary = "0% Scapia coins on fuel; 1% surcharge waiver on eligible slabs",
            travelBenefitsSummary = "0% Forex Markup worldwide + 4% value-back on Scapia app travel bookings",
            shoppingBenefitsSummary = "10% Scapia coins (= 2% travel value-back) on eligible retail spends",
            diningBenefitsSummary = "2% travel value-back on eligible restaurant spends",
            upiCompatibilitySummary = "RuPay dual-card / RuPay variant supports UPI with Scapia rewards",
            forexMarkupText = "0% (Zero Forex Markup)",
            isZeroOrLowForex = true,
            officialIncomeEligibility = "Not verified (subject to Federal Bank digital onboarding checks)",
            officialCreditScorePolicy = "Not verified (subject to Federal Bank credit policy)",
            pros = listOf(
                "Lifetime Free with true 0% Forex Markup on international trips",
                "Unlimited domestic airport lounge access when monthly spend threshold is met"
            ),
            cons = listOf(
                "International transactions earn 0% Scapia coins (you save 3.5%+ forex fee instead)",
                "Rewards can only be redeemed for travel inside the Scapia app, not cash"
            ),
            importantLimitations = listOf(
                "Monthly spend requirement applies for airport lounge unlock; travel-only coin redemption"
            ),
            officialSources = listOf(
                OfficialCardSource("Federal Bank Scapia Card", "https://www.federalbank.co.in/scapia-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LIFETIME_FREE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_TRAVEL,
                CardRecommendationCategory.BEST_LIFETIME_FREE,
                CardRecommendationCategory.BEST_RUPAY_UPI
            )
        ),

        // 13. Ixigo AU Credit Card (AU Small Finance Bank)
        CreditCardProduct(
            id = "au_ixigo",
            bankName = "AU Small Finance Bank",
            cardName = "ixigo AU Credit Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.RUPAY),
            isRuPayAvailable = true,
            supportsUpiRewards = true,
            upiRewardRatePercent = 1.25,
            joiningFeeInr = 0.0,
            annualFeeInr = 0.0,
            gstApplicable = false,
            annualFeeWaiverSpendInr = null,
            feeSummaryText = "Lifetime Free (₹0 joining & ₹0 annual fee)",
            rewardUnitType = RewardUnitType.REWARD_POINTS,
            pointValueInr = 0.25,
            baseRewardPercent = 1.25,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.TRAVEL,
                    earnRatePercent = 2.5,
                    partnerNote = "20 RP/₹200 (2.5% value) on train bookings + 10% instant discount caps on ixigo"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 2.5,
                    partnerNote = "10 RP per ₹200 (~1.25%–2.5% depending on redemption channel) on online spends"
                )
            ),
            excludedTransactions = listOf("Fuel, Rent, Wallet loads, Govt & EMI transactions"),
            minimumSpendRule = "Zero PG charges on train bookings twice a month via ixigo",
            redemptionRestrictions = "Reward points redeemable on AU Rewardz portal (1 RP ≈ ₹0.25 ixigo money / catalog)",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "Not verified uniformly across catalog changes",
            loungeAccessSummary = "16 complimentary domestic airport & railway lounge visits/year (check quarterly spend rules)",
            fuelBenefitsSummary = "1% fuel surcharge waiver (₹400–₹5,000, max ₹100/cycle)",
            travelBenefitsSummary = "0% Forex Markup + domestic airport & railway lounges + ixigo flight/train discounts",
            shoppingBenefitsSummary = "10 RP per ₹200 on online shopping",
            diningBenefitsSummary = "5 RP per ₹200 on offline dining",
            upiCompatibilitySummary = "RuPay variant supports UPI transactions",
            forexMarkupText = "0% (Nil Foreign Currency Markup)",
            isZeroOrLowForex = true,
            officialIncomeEligibility = "Not verified (subject to AU Bank underwriting)",
            officialCreditScorePolicy = "Not verified (subject to AU Bank credit checks)",
            pros = listOf(
                "Lifetime Free with 0% Forex Markup and complimentary railway + airport lounges",
                "Zero payment gateway fee on train bookings via ixigo"
            ),
            cons = listOf(
                "Reward point redemption value varies outside ixigo travel redemptions",
                "Serviceable only in AU Small Finance Bank PIN codes"
            ),
            importantLimitations = listOf(
                "Availability limited to serviceable AU Bank cities; lounge terms subject to periodic revision"
            ),
            officialSources = listOf(
                OfficialCardSource("AU Bank ixigo Credit Card", "https://www.aubank.in/personal-banking/credit-cards/ixigo-au-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LIFETIME_FREE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_TRAVEL,
                CardRecommendationCategory.BEST_LIFETIME_FREE,
                CardRecommendationCategory.BEST_RUPAY_UPI
            )
        ),

        // 14. BPCL SBI Card
        CreditCardProduct(
            id = "sbi_bpcl",
            bankName = "SBI Card",
            cardName = "BPCL SBI Card",
            networks = listOf(CardNetwork.RUPAY, CardNetwork.VISA),
            isRuPayAvailable = true,
            supportsUpiRewards = false,
            joiningFeeInr = 499.0,
            annualFeeInr = 499.0,
            annualFeeWaiverSpendInr = 100_000.0,
            feeSummaryText = "₹499 + GST (waived on ₹1,00,000 annual spend)",
            rewardUnitType = RewardUnitType.REWARD_POINTS,
            pointValueInr = 0.25,
            baseRewardPercent = 0.25,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.FUEL,
                    earnRatePercent = 4.25,
                    monthlyCapInr = 425.0,
                    partnerNote = "13X RP per ₹100 at BPCL pumps (capped 1,300 RP/mo = ₹325) + 1% surcharge waiver (cap ₹100/mo)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.GROCERIES,
                    earnRatePercent = 1.25,
                    monthlyCapInr = 1_250.0,
                    partnerNote = "5 RP per ₹100 on groceries & departmental stores (capped 5,000 RP/mo)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.DINING,
                    earnRatePercent = 1.25,
                    monthlyCapInr = 1_250.0,
                    partnerNote = "5 RP per ₹100 on dining (shares 5,000 RP/mo cap)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ENTERTAINMENT,
                    earnRatePercent = 1.25,
                    monthlyCapInr = 1_250.0,
                    partnerNote = "5 RP per ₹100 on movies (shares 5,000 RP/mo cap)"
                )
            ),
            excludedTransactions = listOf("Non-BPCL fuel pumps earn 0% accelerated fuel rewards; wallet loads & govt excluded"),
            minimumSpendRule = "1% surcharge waiver valid on fuel transactions up to ₹4,000",
            redemptionRestrictions = "4 Reward Points = ₹1 (redeemable directly for BPCL fuel vouchers or POS)",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "24 months from accrual",
            loungeAccessSummary = "Not included (offered on higher BPCL Octane variant)",
            fuelBenefitsSummary = "Up to 4.25% total value-back at BPCL fuel stations (3.25% rewards + 1% surcharge waiver)",
            travelBenefitsSummary = "0.25% base rewards on general travel",
            shoppingBenefitsSummary = "1.25% on departmental stores & groceries",
            diningBenefitsSummary = "1.25% on dining transactions",
            upiCompatibilitySummary = "RuPay variant available; fuel rewards apply at BPCL pump POS",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Not verified (subject to SBI Card underwriting)",
            officialCreditScorePolicy = "Not verified (subject to SBI Card underwriting)",
            pros = listOf(
                "Up to 4.25% value-back on BPCL fuel with 1,300 RP/month fuel cap",
                "Low ₹499 + GST fee easily waived at ₹1,00,000 annual spend"
            ),
            cons = listOf(
                "Fuel rewards capped at ₹10,000 monthly BPCL spend (1,300 RP/mo)",
                "Low 0.25% base earn rate on general online shopping"
            ),
            importantLimitations = listOf(
                "Accelerated 13X fuel points apply ONLY at Bharat Petroleum (BPCL) outlets, capped at 1,300 RP/mo"
            ),
            officialSources = listOf(
                OfficialCardSource("BPCL SBI Card", "https://www.sbicard.com/en/personal/credit-cards/travel/bpcl-sbi-card.page")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_FUEL,
                CardRecommendationCategory.BEST_LOW_FEE,
                CardRecommendationCategory.BEST_RUPAY_UPI
            )
        ),

        // 15. IndianOil Axis Bank Credit Card
        CreditCardProduct(
            id = "axis_indianoil",
            bankName = "Axis Bank",
            cardName = "IndianOil Axis Bank Credit Card",
            networks = listOf(CardNetwork.RUPAY, CardNetwork.VISA),
            isRuPayAvailable = true,
            supportsUpiRewards = true,
            upiRewardRatePercent = 0.20,
            joiningFeeInr = 500.0,
            annualFeeInr = 500.0,
            annualFeeWaiverSpendInr = 350_000.0,
            feeSummaryText = "₹500 + GST (waived on ₹3,50,000 annual spend)",
            rewardUnitType = RewardUnitType.REWARD_POINTS,
            pointValueInr = 0.20,
            baseRewardPercent = 0.20,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.FUEL,
                    earnRatePercent = 4.0,
                    monthlyCapInr = 200.0,
                    partnerNote = "20 EDGE RP/₹100 (4% value) at IOCL outlets ₹400–₹4,000, capped at 1,000 RP/month (₹5,000 spend)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 1.0,
                    monthlyCapInr = 50.0,
                    partnerNote = "5 EDGE RP/₹100 (1% value) on online shopping capped at ₹5,000 spend/month"
                )
            ),
            excludedTransactions = listOf("Non-IOCL fuel stations, Rent, Wallet loads, Govt & Insurance"),
            minimumSpendRule = "IOCL fuel transaction must be ₹400–₹4,000 to earn 4% EDGE points",
            redemptionRestrictions = "1 EDGE Reward Point = ₹0.20 on Axis EDGE catalog",
            redemptionCostInr = 99.0,
            rewardExpiryPolicy = "EDGE Reward Points valid for 3 years",
            loungeAccessSummary = "Not included",
            fuelBenefitsSummary = "4% value-back at IndianOil outlets (up to ₹5,000/mo spend) + 1% surcharge waiver (max ₹50/cycle)",
            travelBenefitsSummary = "0.2% base EDGE points",
            shoppingBenefitsSummary = "1% on online shopping up to ₹5,000/month + 10% BookMyShow instant discount",
            diningBenefitsSummary = "Axis EazyDiner dining discounts; 0.2% base points",
            upiCompatibilitySummary = "Widely issued on RuPay network for UPI Scan & Pay",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Not verified (subject to Axis Bank underwriting)",
            officialCreditScorePolicy = "Not verified (subject to Axis Bank underwriting)",
            pros = listOf(
                "4% rewards at IndianOil fuel pumps on RuPay UPI-enabled card",
                "1% online shopping + BookMyShow instant movie discounts"
            ),
            cons = listOf(
                "Strict ₹5,000/month spend ceiling on 4% IOCL fuel & 1% online rewards",
                "High ₹3,50,000 annual spend required for fee waiver + ₹99 redemption fee on catalog"
            ),
            importantLimitations = listOf(
                "4% IOCL fuel rate only applies on single transactions between ₹400 and ₹4,000 (max 1,000 EDGE RP/mo)"
            ),
            officialSources = listOf(
                OfficialCardSource("IndianOil Axis Bank Card", "https://www.axisbank.com/retail/cards/credit-card/indianoil-axis-bank-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_FUEL,
                CardRecommendationCategory.BEST_LOW_FEE,
                CardRecommendationCategory.BEST_RUPAY_UPI
            )
        ),

        // 16. IDFC FIRST Millennia Credit Card
        CreditCardProduct(
            id = "idfc_first_millennia",
            bankName = "IDFC FIRST Bank",
            cardName = "IDFC FIRST Millennia Credit Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.MASTERCARD),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 0.0,
            annualFeeInr = 0.0,
            gstApplicable = false,
            annualFeeWaiverSpendInr = null,
            feeSummaryText = "Lifetime Free (₹0 joining & ₹0 annual fee)",
            rewardUnitType = RewardUnitType.REWARD_POINTS,
            pointValueInr = 0.25,
            baseRewardPercent = 0.75,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 1.5,
                    partnerNote = "6X online points (~1.5% base; scales up to 10X above ₹20,000/mo threshold)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.OFFLINE_SHOPPING,
                    earnRatePercent = 0.75,
                    partnerNote = "3X offline retail points (~0.75% up to ₹20,000/mo)"
                )
            ),
            excludedTransactions = listOf("Fuel, EMI, Cash withdrawal, Wallet loads & Rent"),
            minimumSpendRule = "10X tier activates on incremental monthly spend above ₹20,000",
            redemptionRestrictions = "1 RP = ₹0.25; ₹99 + GST redemption fee applies on online point redemptions",
            redemptionCostInr = 99.0,
            rewardExpiryPolicy = "Never expires (lifetime validity)",
            loungeAccessSummary = "4 complimentary domestic railway lounge visits/quarter (subject to ₹20,000 monthly spend)",
            fuelBenefitsSummary = "1% fuel surcharge waiver up to ₹200/month",
            travelBenefitsSummary = "Domestic railway lounges + travel insurance coverage",
            shoppingBenefitsSummary = "Non-expiring points + instant 25% movie discount (up to ₹100) on Paytm Movies",
            diningBenefitsSummary = "Up to 20% partner restaurant discounts; 3X–10X points on dining",
            upiCompatibilitySummary = "Not RuPay UPI (separate IDFC FIRST UPI virtual card available optionally)",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Salaried: ₹25,000+/mo indicative (per IDFC FIRST onboarding)",
            minSuggestedMonthlyIncomeInr = 25_000.0,
            officialCreditScorePolicy = "Not verified (subject to IDFC FIRST underwriting)",
            pros = listOf(
                "Lifetime Free with reward points that never expire",
                "Low interest rate starting from ~9%–42% p.a. dynamic & railway lounge access"
            ),
            cons = listOf(
                "Base earn rate (0.75%–1.5%) is modest below ₹20,000/month spend",
                "₹99 + GST redemption fee per reward redemption request"
            ),
            importantLimitations = listOf(
                "Utilities & insurance earn lower base 1X rate; ₹99 + GST redemption fee applies"
            ),
            officialSources = listOf(
                OfficialCardSource("IDFC FIRST Millennia", "https://www.idfcfirstbank.com/credit-card/millennia")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LIFETIME_FREE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_LIFETIME_FREE
            )
        ),

        // 17. SimplyCLICK SBI Card
        CreditCardProduct(
            id = "sbi_simplyclick",
            bankName = "SBI Card",
            cardName = "SimplyCLICK SBI Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.MASTERCARD),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 499.0,
            annualFeeInr = 499.0,
            annualFeeWaiverSpendInr = 100_000.0,
            feeSummaryText = "₹499 + GST (waived on ₹1,00,000 annual spend)",
            rewardUnitType = RewardUnitType.REWARD_POINTS,
            pointValueInr = 0.25,
            baseRewardPercent = 0.25,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 1.25,
                    partnerNote = "5X online points (1.25% value) & 10X on BookMyShow, Cleartrip, Domino's, Myntra & Swiggy"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ENTERTAINMENT,
                    earnRatePercent = 2.5,
                    partnerNote = "10X Reward Points (2.5% value) on BookMyShow & partner platforms"
                )
            ),
            excludedTransactions = listOf("Fuel, Wallet loads, Rent & Government transactions"),
            minimumSpendRule = "Cleartrip/Yatra ₹2,000 voucher milestones on ₹1L & ₹2L annual online spend",
            redemptionRestrictions = "Redeemable for Amazon/partner e-vouchers (1 RP = ₹0.25); ₹99 + GST redemption fee",
            redemptionCostInr = 99.0,
            rewardExpiryPolicy = "24 months from earn date",
            loungeAccessSummary = "Not included",
            fuelBenefitsSummary = "1% fuel surcharge waiver (₹500–₹3,000)",
            travelBenefitsSummary = "10X on Cleartrip + milestone ₹2,000 e-vouchers on ₹1L & ₹2L annual online spend",
            shoppingBenefitsSummary = "5X on all online spends & 10X on Myntra/Apollo/Netmeds",
            diningBenefitsSummary = "10X on Swiggy/Domino's; 0.25% offline dining",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Not verified (entry-level SBI Card underwriting)",
            officialCreditScorePolicy = "Not verified (subject to SBI Card underwriting)",
            pros = listOf(
                "Beginner-friendly ₹499 card with ₹1L waiver & ₹2,000 milestone vouchers",
                "10X points on Swiggy, BookMyShow, Cleartrip & Myntra"
            ),
            cons = listOf(
                "0.25% base rate on offline spends; ₹99 + GST redemption fee",
                "10X cap limits total accelerated rewards on high online spends"
            ),
            importantLimitations = listOf(
                "₹99 + GST reward redemption fee applies; milestone vouchers have partner restrictions"
            ),
            officialSources = listOf(
                OfficialCardSource("SimplyCLICK SBI Card", "https://www.sbicard.com/en/personal/credit-cards/shopping/simplyclick-sbi-card.page")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_LOW_FEE,
                CardRecommendationCategory.BEST_SHOPPING
            )
        ),

        // 18. HDFC Regalia Gold Credit Card
        CreditCardProduct(
            id = "hdfc_regalia_gold",
            bankName = "HDFC Bank",
            cardName = "HDFC Regalia Gold Credit Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.MASTERCARD),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 2_500.0,
            annualFeeInr = 2_500.0,
            annualFeeWaiverSpendInr = 400_000.0,
            feeSummaryText = "₹2,500 + GST (waived on ₹4,00,000 annual spend)",
            rewardUnitType = RewardUnitType.REWARD_POINTS,
            pointValueInr = 0.50,
            baseRewardPercent = 1.25,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.TRAVEL,
                    earnRatePercent = 2.5,
                    partnerNote = "SmartBuy flight/hotel redemption @ ₹0.50/RP + ₹5,000 flight vouchers at ₹5L & ₹7.5L annual spend"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ONLINE_SHOPPING,
                    earnRatePercent = 3.0,
                    monthlyCapInr = 2_500.0,
                    partnerNote = "5X RP on Nykaa, Myntra, Marks & Spencer & Reliance Digital (capped 5,000 incremental RP/mo)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.GROCERIES,
                    earnRatePercent = 1.25,
                    monthlyCapInr = 1_000.0,
                    partnerNote = "Grocery RP capped at 2,000 RP/month"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.UTILITIES,
                    earnRatePercent = 1.25,
                    monthlyCapInr = 1_000.0,
                    partnerNote = "Utility & telecom RP capped at 2,000 RP/month"
                )
            ),
            excludedTransactions = listOf("Fuel, Rent, Wallet loads, Government & Education third-party apps"),
            minimumSpendRule = "5 RP per ₹200 calculated in complete ₹200 increments; milestone vouchers on ₹1.5L/qtr & ₹5L/yr",
            redemptionRestrictions = "₹0.50/RP value applies on SmartBuy flights/hotels & Gold Catalog; cash credit value is lower (₹0.20/RP)",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "2 years from date of accumulation",
            loungeAccessSummary = "12 complimentary domestic + 6 international Priority Pass lounge visits/year (no quarterly spend gate verified)",
            fuelBenefitsSummary = "1% fuel surcharge waiver; 0% RP on fuel",
            travelBenefitsSummary = "Low 2% forex markup + 12 domestic & 6 global lounges + ₹5,000 flight milestone vouchers",
            shoppingBenefitsSummary = "5X points on Myntra, Nykaa, Marks & Spencer & Reliance Digital",
            diningBenefitsSummary = "HDFC Good Food Trail dining offers + 1.25% base SmartBuy value",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "2.0% + GST",
            isZeroOrLowForex = true,
            officialIncomeEligibility = "Salaried: ₹1,00,000+/mo indicative (₹1.5L+/mo non-HDFC salary); check bank offer",
            minSuggestedMonthlyIncomeInr = 100_000.0,
            officialCreditScorePolicy = "Not verified (subject to HDFC Bank premium underwriting)",
            pros = listOf(
                "12 domestic + 6 international Priority Pass lounges without strict quarterly spend hurdles",
                "Low 2% forex markup + strong travel SmartBuy & milestone benefits"
            ),
            cons = listOf(
                "Points yield full ₹0.50 value only on travel/Gold Catalog (lower ₹0.20 for cash credit)",
                "Monthly caps on grocery (2,000 RP) and utilities (2,000 RP)"
            ),
            importantLimitations = listOf(
                "Estimated ₹0.50/RP assumes SmartBuy flight/hotel redemption; cash statement credit is ₹0.20/RP"
            ),
            officialSources = listOf(
                OfficialCardSource("HDFC Regalia Gold", "https://www.hdfcbank.com/personal/pay/cards/credit-cards/regalia-gold-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.PREMIUM,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_TRAVEL
            )
        ),

        // 19. Axis Bank Atlas Credit Card
        CreditCardProduct(
            id = "axis_atlas",
            bankName = "Axis Bank",
            cardName = "Axis Bank Atlas Credit Card",
            networks = listOf(CardNetwork.VISA, CardNetwork.MASTERCARD),
            isRuPayAvailable = false,
            supportsUpiRewards = false,
            joiningFeeInr = 5_000.0,
            annualFeeInr = 5_000.0,
            annualFeeWaiverSpendInr = null,
            feeSummaryText = "₹5,000 + GST (No annual fee waiver; milestone bonus miles apply)",
            rewardUnitType = RewardUnitType.MILES,
            pointValueInr = 1.0,
            baseRewardPercent = 2.0,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.TRAVEL,
                    earnRatePercent = 5.0,
                    monthlyCapInr = 10_000.0,
                    partnerNote = "5 EDGE Miles/₹100 on direct airlines, hotels & Travel EDGE (first ₹2,00,000/month; ≥ ₹1/Mile baseline)"
                )
            ),
            excludedTransactions = listOf(
                "Rent, Insurance, Wallet loads, Government, Utilities, Telecom, Fuel, Gold/Jewellery"
            ),
            minimumSpendRule = "Silver (<₹7.5L), Gold (₹7.5L–₹15L), Platinum (₹15L+) annual tiers unlock bonus EDGE Miles & extra lounges",
            redemptionRestrictions = "Redeemable for airline/hotel partner miles (1:2 ratio on many partners -> value depends on partner redemption)",
            redemptionCostInr = 0.0,
            rewardExpiryPolicy = "3 years from date of accrual",
            loungeAccessSummary = "8 domestic + 4 international (Silver); up to 18 domestic + 12 international (Platinum)",
            fuelBenefitsSummary = "0% EDGE Miles on fuel",
            travelBenefitsSummary = "5% EDGE Miles on airlines/hotels/Travel EDGE + milestone bonus miles + global lounges",
            shoppingBenefitsSummary = "2% EDGE Miles on everyday non-excluded retail shopping",
            diningBenefitsSummary = "2% EDGE Miles on dining + EazyDiner Axis offers",
            upiCompatibilitySummary = "Not available on RuPay UPI",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Salaried: ₹12L+ p.a. indicative (~₹1,00,000/mo); Self-Employed: ₹15L+ p.a. (check bank offer)",
            minSuggestedMonthlyIncomeInr = 100_000.0,
            officialCreditScorePolicy = "Not verified (subject to Axis Bank underwriting)",
            pros = listOf(
                "5 EDGE Miles/₹100 on direct airline & hotel bookings + high mile transfer flexibility",
                "Generous Silver/Gold/Platinum lounge & milestone bonuses for frequent travellers"
            ),
            cons = listOf(
                "₹5,000 + GST fee with no annual fee waiver regardless of spend",
                "Strict exclusions on utilities, insurance, telecom, fuel, rent & gold"
            ),
            importantLimitations = listOf(
                "Conservative ₹1/Mile baseline used; airline/hotel transfer partners can yield higher or lower value depending on bookings"
            ),
            officialSources = listOf(
                OfficialCardSource("Axis Bank Atlas", "https://www.axisbank.com/retail/cards/credit-card/axis-bank-atlas-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.PREMIUM,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_TRAVEL
            )
        ),

        // 20. ICICI Bank Coral Credit Card
        CreditCardProduct(
            id = "icici_coral",
            bankName = "ICICI Bank",
            cardName = "ICICI Bank Coral Credit Card",
            networks = listOf(CardNetwork.RUPAY, CardNetwork.VISA, CardNetwork.MASTERCARD),
            isRuPayAvailable = true,
            supportsUpiRewards = true,
            upiRewardRatePercent = 0.50,
            joiningFeeInr = 500.0,
            annualFeeInr = 500.0,
            annualFeeWaiverSpendInr = 150_000.0,
            feeSummaryText = "₹500 + GST (waived on ₹1,50,000 annual spend)",
            rewardUnitType = RewardUnitType.REWARD_POINTS,
            pointValueInr = 0.25,
            baseRewardPercent = 0.50,
            categoryRules = listOf(
                CategoryRewardRule(
                    category = CardSpendingCategory.UTILITIES,
                    earnRatePercent = 0.25,
                    partnerNote = "1 RP per ₹100 on utilities & insurance (0.25% value)"
                ),
                CategoryRewardRule(
                    category = CardSpendingCategory.ENTERTAINMENT,
                    earnRatePercent = 1.0,
                    partnerNote = "25% discount (up to ₹100) twice a month on BookMyShow & INOX + 2 RP/₹100"
                )
            ),
            excludedTransactions = listOf("Fuel earns 0% rewards; wallet/rent rules per ICICI MITC"),
            minimumSpendRule = "Complimentary domestic airport lounge requires minimum quarterly spend (per ICICI criteria)",
            redemptionRestrictions = "1 ICICI Reward Point = ₹0.25 catalog/voucher; ₹99 + GST redemption handling fee",
            redemptionCostInr = 99.0,
            rewardExpiryPolicy = "3 years from date of accumulation",
            loungeAccessSummary = "1 complimentary domestic airport + 1 railway lounge/quarter (quarterly spend condition applies)",
            fuelBenefitsSummary = "1% fuel surcharge waiver at HPCL pumps",
            travelBenefitsSummary = "Domestic airport & railway lounges upon meeting quarterly spend threshold",
            shoppingBenefitsSummary = "0.5% base retail points + ICICI bank instant discount festival sales",
            diningBenefitsSummary = "ICICI Culinary Treats dining discounts + 0.5% points",
            upiCompatibilitySummary = "RuPay variant supports UPI Scan & Pay with standard ICICI Reward Points",
            forexMarkupText = "3.5% + GST",
            officialIncomeEligibility = "Not verified (entry-to-mid ICICI underwriting)",
            officialCreditScorePolicy = "Not verified (subject to ICICI Bank underwriting)",
            pros = listOf(
                "Available on RuPay (UPI-ready), Visa & Mastercard with low ₹500 + GST fee",
                "BookMyShow/INOX movie discounts & ICICI e-commerce instant discount sales"
            ),
            cons = listOf(
                "Modest 0.5% base reward rate compared to pure cashback cards",
                "Airport lounge requires meeting prior-quarter spend thresholds"
            ),
            importantLimitations = listOf(
                "Airport lounge access gated by prior quarter spend; ₹99 + GST point redemption fee applies"
            ),
            officialSources = listOf(
                OfficialCardSource("ICICI Coral Credit Card", "https://www.icicibank.com/personal-banking/cards/credit-card/coral-credit-card")
            ),
            lastVerifiedDate = DATASET_VERIFIED_DATE,
            dataConfidence = CardDataConfidence.VERIFIED_OFFICIAL,
            feeTier = CardFeeTier.LOW_FEE,
            recommendationTags = setOf(
                CardRecommendationCategory.BEST_LOW_FEE,
                CardRecommendationCategory.BEST_RUPAY_UPI
            )
        )
    )

    fun activeVerifiedCards(): List<CreditCardProduct> =
        allCards.filter { it.isActive && it.dataConfidence != CardDataConfidence.NOT_VERIFIED }

    fun findById(id: String): CreditCardProduct? =
        allCards.firstOrNull { it.id == id }
}
