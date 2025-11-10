package com.example.assignment3.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a trip/group expense tracking session
 */
@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true)
    val tripId: Long = 0,

    val title: String,

    val emoji: String, // Emoji to represent the trip (e.g., "🏖️", "🍔", "✈️")

    val currency: String, // "VND" or "AUD"

    val createdDate: Long, // Unix timestamp

    val isActive: Boolean = true, // For soft delete if needed

    val isFinished: Boolean = false // field for marking trips as finished
)