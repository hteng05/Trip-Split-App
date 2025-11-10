package com.example.assignment3.utils

/**
 * Enum representing expense categories with display names and colors
 */
enum class ExpenseCategory(val displayName: String, val colorHex: String) {
    FOOD("Food & Drinks", "#FF6B6B"),
    ENTERTAINMENT("Entertainment", "#4ECDC4"),
    TRANSPORT("Transport", "#45B7D1"),
    ACCOMMODATION("Accommodation", "#96CEB4"),
    SHOPPING("Shopping", "#FFEAA7"),
    OTHER("Other", "#DFE6E9");

    companion object {
        fun fromDisplayName(name: String?): ExpenseCategory {
            return values().find { it.displayName == name } ?: OTHER
        }

        fun getAllDisplayNames(): Array<String> {
            return values().map { it.displayName }.toTypedArray()
        }
    }

    fun getColor(): Int {
        return when (this) {
            FOOD -> 0xFFFF6B6B.toInt()
            ENTERTAINMENT -> 0xFF4ECDC4.toInt()
            TRANSPORT -> 0xFF45B7D1.toInt()
            ACCOMMODATION -> 0xFF96CEB4.toInt()
            SHOPPING -> 0xFFFFEAA7.toInt()
            OTHER -> 0xFFDFE6E9.toInt()
        }
    }
}