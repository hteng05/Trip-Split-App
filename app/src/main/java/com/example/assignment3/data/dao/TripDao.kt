package com.example.assignment3.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.assignment3.data.entity.Trip
import com.example.assignment3.data.entity.TripWithPeople
import com.example.assignment3.data.entity.TripWithExpenses

/**
 * Data Access Object for Trip entity
 */
@Dao
interface TripDao {

    @Query("SELECT * FROM trips WHERE isActive = 1 ORDER BY createdDate DESC")
    fun getAllTrips(): LiveData<List<Trip>>

    @Query("SELECT * FROM trips WHERE tripId = :tripId")
    fun getTripById(tripId: Long): LiveData<Trip?>

    @Query("SELECT * FROM trips WHERE tripId = :tripId")
    suspend fun getTripByIdSync(tripId: Long): Trip?

    @Transaction
    @Query("SELECT * FROM trips WHERE tripId = :tripId")
    fun getTripWithPeople(tripId: Long): LiveData<TripWithPeople?>

    @Transaction
    @Query("SELECT * FROM trips WHERE tripId = :tripId")
    suspend fun getTripWithPeopleSync(tripId: Long): TripWithPeople?

    @Transaction
    @Query("SELECT * FROM trips WHERE tripId = :tripId")
    fun getTripWithExpenses(tripId: Long): LiveData<TripWithExpenses?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trip: Trip): Long

    @Update
    suspend fun update(trip: Trip)

    @Delete
    suspend fun delete(trip: Trip)

    @Query("UPDATE trips SET isActive = 0 WHERE tripId = :tripId")
    suspend fun softDelete(tripId: Long)

    @Query("SELECT COUNT(*) FROM trips WHERE isActive = 1")
    fun getTripCount(): LiveData<Int>
}