package com.example.assignment3.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.assignment3.data.entity.SettlementPayment

/**
 * Data Access Object for SettlementPayment entity
 */
@Dao
interface SettlementPaymentDao {

    @Query("SELECT * FROM settlement_payments WHERE tripId = :tripId ORDER BY date DESC")
    fun getPaymentsByTrip(tripId: Long): LiveData<List<SettlementPayment>>

    @Query("SELECT * FROM settlement_payments WHERE tripId = :tripId ORDER BY date DESC")
    suspend fun getPaymentsByTripSync(tripId: Long): List<SettlementPayment>

    @Query("""
        SELECT * FROM settlement_payments 
        WHERE tripId = :tripId 
        AND fromPersonId = :fromPersonId 
        AND toPersonId = :toPersonId
    """)
    suspend fun getPaymentBetween(tripId: Long, fromPersonId: Long, toPersonId: Long): List<SettlementPayment>

    @Query("""
        SELECT * FROM settlement_payments 
        WHERE tripId = :tripId 
        AND fromPersonId = :fromPersonId 
        AND toPersonId = :toPersonId
        AND isReminderSent = :isReminder
        ORDER BY date DESC
        LIMIT 1
    """)
    suspend fun checkPaymentOrReminder(
        tripId: Long,
        fromPersonId: Long,
        toPersonId: Long,
        isReminder: Boolean
    ): SettlementPayment?

    @Query("""
        SELECT COALESCE(SUM(amount), 0) 
        FROM settlement_payments 
        WHERE tripId = :tripId 
        AND fromPersonId = :fromPersonId 
        AND toPersonId = :toPersonId
        AND isReminderSent = 0
    """)
    suspend fun getTotalPaidBetween(tripId: Long, fromPersonId: Long, toPersonId: Long): Double

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: SettlementPayment): Long

    @Update
    suspend fun update(payment: SettlementPayment)

    @Delete
    suspend fun delete(payment: SettlementPayment)

    @Query("DELETE FROM settlement_payments WHERE tripId = :tripId")
    suspend fun deleteAllByTrip(tripId: Long)

    @Query("""
        DELETE FROM settlement_payments 
        WHERE tripId = :tripId 
        AND fromPersonId = :fromPersonId 
        AND toPersonId = :toPersonId
    """)
    suspend fun deletePaymentsBetween(tripId: Long, fromPersonId: Long, toPersonId: Long)

    @Query("""
        DELETE FROM settlement_payments 
        WHERE tripId = :tripId 
        AND fromPersonId = :fromPersonId 
        AND toPersonId = :toPersonId
        AND isReminderSent = 1
    """)
    suspend fun deleteRemindersBetween(tripId: Long, fromPersonId: Long, toPersonId: Long)
}