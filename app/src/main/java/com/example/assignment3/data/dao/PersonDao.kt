package com.example.assignment3.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.assignment3.data.entity.Person

/**
 * Data Access Object for Person entity
 */
@Dao
interface PersonDao {

    @Query("SELECT * FROM people WHERE tripId = :tripId ORDER BY isCurrentUser DESC, name ASC")
    fun getPeopleByTrip(tripId: Long): LiveData<List<Person>>

    @Query("SELECT * FROM people WHERE tripId = :tripId ORDER BY isCurrentUser DESC, name ASC")
    suspend fun getPeopleByTripSync(tripId: Long): List<Person>

    @Query("SELECT * FROM people WHERE personId = :personId")
    fun getPersonById(personId: Long): LiveData<Person?>

    @Query("SELECT * FROM people WHERE personId = :personId")
    suspend fun getPersonByIdSync(personId: Long): Person?

    @Query("SELECT * FROM people WHERE tripId = :tripId AND isCurrentUser = 1 LIMIT 1")
    suspend fun getCurrentUserForTrip(tripId: Long): Person?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(person: Person): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(people: List<Person>): List<Long>

    @Update
    suspend fun update(person: Person)

    @Delete
    suspend fun delete(person: Person)

    @Query("DELETE FROM people WHERE tripId = :tripId")
    suspend fun deleteAllByTrip(tripId: Long)

    @Query("SELECT COUNT(*) FROM people WHERE tripId = :tripId")
    suspend fun getPersonCountForTrip(tripId: Long): Int

    @Update
    suspend fun updatePerson(person: Person)

    @Delete
    suspend fun deletePerson(person: Person)
}