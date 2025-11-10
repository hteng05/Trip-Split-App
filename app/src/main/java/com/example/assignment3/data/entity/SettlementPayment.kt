package com.example.assignment3.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity representing a settlement payment between two people
 * This tracks when someone marks a debt as paid, without affecting actual expenses
 */
@Entity(
    tableName = "settlement_payments",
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
            childColumns = ["fromPersonId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Person::class,
            parentColumns = ["personId"],
            childColumns = ["toPersonId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tripId"), Index("fromPersonId"), Index("toPersonId")]
)
data class SettlementPayment(
    @PrimaryKey(autoGenerate = true)
    val paymentId: Long = 0,

    val tripId: Long, // Foreign key to Trip

    val fromPersonId: Long, // Person who paid (owed money)

    val toPersonId: Long, // Person who received payment (was owed money)

    val amount: Double, // Amount settled

    val date: Long = System.currentTimeMillis(), // When payment was marked

    val isReminderSent: Boolean = false // Track if this was just a reminder
)