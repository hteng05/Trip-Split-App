package com.example.assignment3.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.assignment3.data.dao.*
import com.example.assignment3.data.entity.*

/**
 * Room database for TripSplit app
 * Version 1: Initial schema
 */
@Database(
    entities = [
        Trip::class,
        Person::class,
        Expense::class,
        ExpenseSplit::class,
        SettlementPayment::class
    ],
    version = 7,
    exportSchema = false
)
abstract class TripSplitDatabase : RoomDatabase() {

    abstract fun tripDao(): TripDao
    abstract fun personDao(): PersonDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun expenseSplitDao(): ExpenseSplitDao

    abstract fun settlementPaymentDao(): SettlementPaymentDao

    companion object {
        @Volatile
        private var INSTANCE: TripSplitDatabase? = null

        fun getDatabase(context: Context): TripSplitDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TripSplitDatabase::class.java,
                    "trip_split_database"
                )
                    .fallbackToDestructiveMigration() // For development only
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}