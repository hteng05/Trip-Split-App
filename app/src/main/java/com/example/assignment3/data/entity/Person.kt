package com.example.assignment3.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entity representing a person/participant in a trip
 */
@Entity(
    tableName = "people",
    foreignKeys = [
        ForeignKey(
            entity = Trip::class,
            parentColumns = ["tripId"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tripId")]
)
data class Person(
    @PrimaryKey(autoGenerate = true)
    val personId: Long = 0,

    val tripId: Long, // Foreign key to Trip

    val name: String,

    val isCurrentUser: Boolean = false // Indicates if this is "Me"
)