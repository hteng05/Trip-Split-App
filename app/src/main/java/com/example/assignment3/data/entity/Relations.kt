package com.example.assignment3.data.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Data class combining Trip with its People
 */
data class TripWithPeople(
    @Embedded val trip: Trip,
    @Relation(
        parentColumn = "tripId",
        entityColumn = "tripId"
    )
    val people: List<Person>
)

/**
 * Data class combining Trip with its Expenses
 */
data class TripWithExpenses(
    @Embedded val trip: Trip,
    @Relation(
        parentColumn = "tripId",
        entityColumn = "tripId"
    )
    val expenses: List<Expense>
)

/**
 * Data class combining Expense with the Person who paid
 */
data class ExpenseWithPayer(
    @Embedded val expense: Expense,
    @Relation(
        parentColumn = "paidByPersonId",
        entityColumn = "personId"
    )
    val payer: Person
)

/**
 * Data class combining Expense with its splits
 */
data class ExpenseWithSplits(
    @Embedded val expense: Expense,
    @Relation(
        parentColumn = "expenseId",
        entityColumn = "expenseId"
    )
    val splits: List<ExpenseSplit>,
    @Relation(
        parentColumn = "paidByPersonId",
        entityColumn = "personId"
    )
    val payer: Person
)

/**
 * Data class for displaying expense in list with all needed info
 */
data class ExpenseDetail(
    @Embedded val expense: Expense,
    @Relation(
        parentColumn = "paidByPersonId",
        entityColumn = "personId"
    )
    val payer: Person,
    @Relation(
        parentColumn = "expenseId",
        entityColumn = "expenseId"
    )
    val splits: List<ExpenseSplit>
)