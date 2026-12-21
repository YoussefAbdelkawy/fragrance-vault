package com.joecode.fragrancevault.ui.util

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Prices are stored as plain numbers. The original app always showed them
 * in US dollars, so this keeps USD until a currency setting exists.
 */
fun formatPrice(value: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    format.currency = Currency.getInstance("USD")
    format.maximumFractionDigits = 0
    return format.format(value)
}

fun String.capitalized(): String = replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
