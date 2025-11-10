package com.example.assignment3.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Junction table representing how an expense is split among people
 * This is a many-to-many relationship between Expense and Person
 */
@Entity(
    tableName = "expense_splits",
    primaryKeys = ["expenseId", "personId"],
    foreignKeys = [
        ForeignKey(
            entity = Expense::class,
            parentColumns = ["expenseId"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Person::class,
            parentColumns = ["personId"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId"), Index("personId")]
)
data class ExpenseSplit(
    val expenseId: Long,

    val personId: Long,

    val splitAmount: Double // How much this person owes for this expense
)