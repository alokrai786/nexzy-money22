package com.example.utils

import java.text.DecimalFormat
import java.util.Locale

object CurrencyFormatter {

    /**
     * Formats a number in Indian Numbering System (e.g., 1,50,000 or 1,23,45,678)
     */
    fun formatInr(amount: Double, showDecimals: Boolean = false): String {
        val isNegative = amount < 0
        val absVal = kotlin.math.abs(amount)
        val longVal = absVal.toLong()
        val decimalPart = if (showDecimals) {
            val dec = ((absVal - longVal) * 100).toLong()
            if (dec > 0) ".%02d".format(Locale.US, dec) else ""
        } else ""

        val s = longVal.toString()
        if (s.length <= 3) {
            return "${if (isNegative) "-" else ""}₹$s$decimalPart"
        }

        val lastThree = s.substring(s.length - 3)
        var rest = s.substring(0, s.length - 3)
        val sb = StringBuilder()

        while (rest.length > 2) {
            sb.insert(0, "," + rest.substring(rest.length - 2))
            rest = rest.substring(0, rest.length - 2)
        }
        sb.insert(0, rest)
        sb.append(",").append(lastThree).append(decimalPart)

        return "${if (isNegative) "-" else ""}₹$sb"
    }

    /**
     * Compact Indian format: e.g. ₹1.25 Cr, ₹24.5 L, ₹85 K
     */
    fun formatCompactInr(amount: Double): String {
        val absVal = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""

        return when {
            absVal >= 10_000_000 -> { // 1 Crore
                val cr = absVal / 10_000_000.0
                "${sign}₹${String.format(Locale.US, "%.2f", cr)} Cr"
            }
            absVal >= 100_000 -> { // 1 Lakh
                val lk = absVal / 100_000.0
                "${sign}₹${String.format(Locale.US, "%.2f", lk)} L"
            }
            absVal >= 1_000 -> {
                val k = absVal / 1_000.0
                "${sign}₹${String.format(Locale.US, "%.1f", k)} K"
            }
            else -> "${sign}₹${absVal.toLong()}"
        }
    }

    fun formatPercent(value: Double): String {
        return "${String.format(Locale.US, "%.1f", value)}%"
    }
}
