package com.example.assignment3.utils

data class ExpenseFilter(
    val categories: Set<String> = emptySet(),
    val payers: Set<Long> = emptySet(),
    val minAmount: Double? = null,
    val maxAmount: Double? = null
) {
    fun isActive(): Boolean {
        return categories.isNotEmpty() ||
                payers.isNotEmpty() ||
                minAmount != null ||
                maxAmount != null
    }

    fun getActiveFilterCount(): Int {
        var count = 0
        if (categories.isNotEmpty()) count++
        if (payers.isNotEmpty()) count++
        if (minAmount != null || maxAmount != null) count++
        return count
    }
}