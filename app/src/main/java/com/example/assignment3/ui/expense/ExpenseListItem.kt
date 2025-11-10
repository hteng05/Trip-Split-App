package com.example.assignment3.ui.expense

import com.example.assignment3.data.entity.ExpenseWithPayer
import com.example.assignment3.data.entity.SettlementPayment

sealed class ExpenseListItem {
    data class DateHeader(val date: String, val timestamp: Long) : ExpenseListItem()
    data class ExpenseItem(val expenseWithPayer: ExpenseWithPayer) : ExpenseListItem()
    data class SettlementItem(
        val payment: SettlementPayment,
        val fromPersonName: String,
        val toPersonName: String
    ) : ExpenseListItem()
}