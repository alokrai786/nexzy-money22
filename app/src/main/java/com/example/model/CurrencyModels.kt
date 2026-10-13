package com.example.model

enum class GlobalCurrency(
    val code: String,
    val currencyName: String,
    val symbol: String,
    val flagEmoji: String,
    val defaultInrRate: Double,
    val popularUses: String,
    val country: String,
    val typicalDailySpend: Double // typical daily travel spend in foreign currency
) {
    USD(
        code = "USD",
        currencyName = "US Dollar",
        symbol = "$",
        flagEmoji = "🇺🇸",
        defaultInrRate = 87.20,
        popularUses = "US Tech Stocks, S&P 500, USA Vacations, Global Trade",
        country = "United States",
        typicalDailySpend = 180.0
    ),
    EUR(
        code = "EUR",
        currencyName = "Euro",
        symbol = "€",
        flagEmoji = "🇪🇺",
        defaultInrRate = 95.10,
        popularUses = "Schengen Europe Trips, Paris, Rome, Eurozone Assets",
        country = "Eurozone (20 Countries)",
        typicalDailySpend = 150.0
    ),
    GBP(
        code = "GBP",
        currencyName = "British Pound",
        symbol = "£",
        flagEmoji = "🇬🇧",
        defaultInrRate = 114.50,
        popularUses = "UK Tourism, London Universities, Family Remittances",
        country = "United Kingdom",
        typicalDailySpend = 140.0
    ),
    AED(
        code = "AED",
        currencyName = "UAE Dirham",
        symbol = "AED",
        flagEmoji = "🇦🇪",
        defaultInrRate = 23.74,
        popularUses = "Dubai Vacations, Gold Shopping, Middle East Hub",
        country = "United Arab Emirates",
        typicalDailySpend = 450.0
    ),
    SGD(
        code = "SGD",
        currencyName = "Singapore Dollar",
        symbol = "S$",
        flagEmoji = "🇸🇬",
        defaultInrRate = 66.80,
        popularUses = "Singapore Vacations, Sentosa, Marina Bay, Tech Hub",
        country = "Singapore",
        typicalDailySpend = 200.0
    ),
    THB(
        code = "THB",
        currencyName = "Thai Baht",
        symbol = "฿",
        flagEmoji = "🇹🇭",
        defaultInrRate = 2.52,
        popularUses = "Thailand Vacations, Phuket, Bangkok Leisure & Food",
        country = "Thailand",
        typicalDailySpend = 2200.0
    ),
    CAD(
        code = "CAD",
        currencyName = "Canadian Dollar",
        symbol = "C$",
        flagEmoji = "🇨🇦",
        defaultInrRate = 62.40,
        popularUses = "Canada Higher Studies, Toronto/Vancouver Living",
        country = "Canada",
        typicalDailySpend = 160.0
    ),
    AUD(
        code = "AUD",
        currencyName = "Australian Dollar",
        symbol = "A$",
        flagEmoji = "🇦🇺",
        defaultInrRate = 56.70,
        popularUses = "Australia Trips, Sydney/Melbourne Living, Studies",
        country = "Australia",
        typicalDailySpend = 175.0
    ),
    JPY(
        code = "JPY",
        currencyName = "Japanese Yen",
        symbol = "¥",
        flagEmoji = "🇯🇵",
        defaultInrRate = 0.58,
        popularUses = "Japan Vacations, Tokyo, Kyoto, High-Tech Imports",
        country = "Japan",
        typicalDailySpend = 18000.0
    ),
    CHF(
        code = "CHF",
        currencyName = "Swiss Franc",
        symbol = "CHF",
        flagEmoji = "🇨🇭",
        defaultInrRate = 98.40,
        popularUses = "Swiss Alpine Holidays, Luxury & Safe-Haven Assets",
        country = "Switzerland",
        typicalDailySpend = 220.0
    ),
    SAR(
        code = "SAR",
        currencyName = "Saudi Riyal",
        symbol = "SAR",
        flagEmoji = "🇸🇦",
        defaultInrRate = 23.25,
        popularUses = "Hajj & Umrah Pilgrimage, Middle East Living",
        country = "Saudi Arabia",
        typicalDailySpend = 400.0
    ),
    KWD(
        code = "KWD",
        currencyName = "Kuwaiti Dinar",
        symbol = "KD",
        flagEmoji = "🇰🇼",
        defaultInrRate = 283.50,
        popularUses = "Highest Valued World Currency, Remittances to India",
        country = "Kuwait",
        typicalDailySpend = 35.0
    )
}

data class TripPresetDestination(
    val id: String,
    val name: String,
    val flag: String,
    val currency: GlobalCurrency,
    val typicalFlightInr: Double,
    val defaultDays: Int,
    val stayDailyForeign: Double,
    val foodDailyForeign: Double,
    val activitiesDailyForeign: Double,
    val transportDailyForeign: Double,
    val shoppingForeign: Double
)

object TripDestinationPresets {
    val presets = listOf(
        TripPresetDestination(
            id = "thailand",
            name = "Thailand (Bangkok & Phuket)",
            flag = "🇹🇭",
            currency = GlobalCurrency.THB,
            typicalFlightInr = 22_000.0,
            defaultDays = 7,
            stayDailyForeign = 2_000.0,
            foodDailyForeign = 1_000.0,
            activitiesDailyForeign = 1_200.0,
            transportDailyForeign = 400.0,
            shoppingForeign = 10_000.0
        ),
        TripPresetDestination(
            id = "dubai",
            name = "Dubai & Abu Dhabi (UAE)",
            flag = "🇦🇪",
            currency = GlobalCurrency.AED,
            typicalFlightInr = 24_000.0,
            defaultDays = 5,
            stayDailyForeign = 350.0,
            foodDailyForeign = 200.0,
            activitiesDailyForeign = 250.0,
            transportDailyForeign = 80.0,
            shoppingForeign = 1_500.0
        ),
        TripPresetDestination(
            id = "europe",
            name = "Europe Schengen (Paris/Swiss/Italy)",
            flag = "🇪🇺",
            currency = GlobalCurrency.EUR,
            typicalFlightInr = 55_000.0,
            defaultDays = 10,
            stayDailyForeign = 120.0,
            foodDailyForeign = 60.0,
            activitiesDailyForeign = 50.0,
            transportDailyForeign = 30.0,
            shoppingForeign = 400.0
        ),
        TripPresetDestination(
            id = "usa",
            name = "United States (NYC / California)",
            flag = "🇺🇸",
            currency = GlobalCurrency.USD,
            typicalFlightInr = 75_000.0,
            defaultDays = 12,
            stayDailyForeign = 160.0,
            foodDailyForeign = 75.0,
            activitiesDailyForeign = 60.0,
            transportDailyForeign = 35.0,
            shoppingForeign = 600.0
        ),
        TripPresetDestination(
            id = "singapore",
            name = "Singapore (City & Sentosa)",
            flag = "🇸🇬",
            currency = GlobalCurrency.SGD,
            typicalFlightInr = 26_000.0,
            defaultDays = 5,
            stayDailyForeign = 180.0,
            foodDailyForeign = 70.0,
            activitiesDailyForeign = 80.0,
            transportDailyForeign = 25.0,
            shoppingForeign = 300.0
        ),
        TripPresetDestination(
            id = "japan",
            name = "Japan (Tokyo, Kyoto, Osaka)",
            flag = "🇯🇵",
            currency = GlobalCurrency.JPY,
            typicalFlightInr = 48_000.0,
            defaultDays = 9,
            stayDailyForeign = 15_000.0,
            foodDailyForeign = 6_000.0,
            activitiesDailyForeign = 5_000.0,
            transportDailyForeign = 3_000.0,
            shoppingForeign = 35_000.0
        ),
        TripPresetDestination(
            id = "uk",
            name = "United Kingdom (London & Scotland)",
            flag = "🇬🇧",
            currency = GlobalCurrency.GBP,
            typicalFlightInr = 52_000.0,
            defaultDays = 8,
            stayDailyForeign = 130.0,
            foodDailyForeign = 55.0,
            activitiesDailyForeign = 45.0,
            transportDailyForeign = 25.0,
            shoppingForeign = 350.0
        )
    )
}

data class TripBudgetBreakdownResult(
    val destinationName: String,
    val currency: GlobalCurrency,
    val exchangeRate: Double,
    val tripDays: Int,
    val numberOfTravelers: Int,
    val flightsCostInr: Double,
    val stayForeign: Double,
    val foodForeign: Double,
    val activitiesForeign: Double,
    val transportForeign: Double,
    val shoppingForeign: Double,
    val totalForeignSpend: Double,
    val baseSpendInr: Double,
    val standardBankForexMarkupInr: Double, // 3.5%
    val gstOnMarkupInr: Double, // 18% of markup fee
    val totalBankChargesInr: Double,
    val zeroForexCardSavingsInr: Double,
    val grandTotalTripCostInr: Double
)

data class GlobalInvestmentResult(
    val currency: GlobalCurrency,
    val exchangeRate: Double,
    val monthlyForeignInvestment: Double,
    val tenureYears: Int,
    val expectedAnnualReturnForeignPercent: Double, // e.g. 10% in USD
    val expectedAnnualInrDepreciationPercent: Double, // e.g. 3.5% historical INR slide
    val monthlyInrInvestment: Double,
    val totalForeignInvested: Double,
    val totalInrInvested: Double,
    val projectedForeignCorpus: Double,
    val projectedInrCorpusConstantFx: Double, // if FX remained unchanged
    val projectedInrCorpusWithFxDepreciation: Double, // actual real-world INR value
    val fxDepreciationGainInr: Double, // extra wealth gained purely due to holding strong global currency
    val effectiveInrAnnualReturnPercent: Double
)
