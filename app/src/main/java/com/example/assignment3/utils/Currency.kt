package com.example.assignment3.utils

import java.text.NumberFormat
import java.util.Locale

/**
 * Enum representing supported currencies
 */
enum class Currency(val code: String, val symbol: String, val locale: Locale) {
    VND("VND", "₫", Locale("vi", "VN")),
    AUD("AUD", "$", Locale("en", "AU"));

    companion object {
        fun fromCode(code: String): Currency {
            return values().find { it.code == code } ?: VND
        }

        fun getAllCodes(): Array<String> {
            return values().map { it.code }.toTypedArray()
        }
    }

    /**
     * Format amount according to currency
     */
    fun format(amount: Double): String {
        val formatter = NumberFormat.getCurrencyInstance(locale)
        formatter.currency = java.util.Currency.getInstance(code)
        return formatter.format(amount)
    }

    /**
     * Format amount with custom pattern (symbol + amount)
     */
    fun formatSimple(amount: Double): String {
        return when (this) {
            VND -> "$symbol${String.format("%,.0f", amount)}"
            AUD -> "$symbol${String.format("%,.2f", amount)}"
        }
    }
}