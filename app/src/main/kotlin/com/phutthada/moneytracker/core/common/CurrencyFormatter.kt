package com.phutthada.moneytracker.core.common

import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {
    private val thLocale = Locale("th", "TH")

    fun formatThb(amount: Double, decimals: Int = 2): String {
        val formatter = NumberFormat.getCurrencyInstance(thLocale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return formatter.format(amount)
    }

    fun formatCompactNumber(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(thLocale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        return formatter.format(amount)
    }
}
