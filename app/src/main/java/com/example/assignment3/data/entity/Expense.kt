package com.example.assignment3.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity representing an expense in a trip
 */
@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = Trip::class,
            parentColumns = ["tripId"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Person::class,
            parentColumns = ["personId"],
            childColumns = ["paidByPersonId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tripId"), Index("paidByPersonId")]
)
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val expenseId: Long = 0,

    val tripId: Long, // Foreign key to Trip

    val title: String,

    val category: String?, // Category from ExpenseCategory enum

    val amount: Double,

    val paidByPersonId: Long, // Foreign key to Person who paid

    val date: Long, // Unix timestamp

    val receiptUri: String? = null // URI of receipt photo (optional)
)