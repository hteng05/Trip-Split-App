package com.example.assignment3.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.assignment3.data.entity.ExpenseSplit

/**
 * Data Access Object for ExpenseSplit entity
 */
@Dao
interface ExpenseSplitDao {

    @Query("SELECT * FROM expense_splits WHERE expenseId = :expenseId")
    fun getSplitsByExpense(expenseId: Long): LiveData<List<ExpenseSplit>>

    @Query("SELECT * FROM expense_splits WHERE expenseId = :expenseId")
    suspend fun getSplitsByExpenseSync(expenseId: Long): List<ExpenseSplit>

    @Query("SELECT * FROM expense_splits WHERE personId = :personId")
    suspend fun getSplitsByPerson(personId: Long): List<ExpenseSplit>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(split: ExpenseSplit): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(splits: List<ExpenseSplit>)

    @Update
    suspend fun update(split: ExpenseSplit)

    @Delete
    suspend fun delete(split: ExpenseSplit)

    @Query("DELETE FROM expense_splits WHERE expenseId = :expenseId")
    suspend fun deleteAllByExpense(expenseId: Long)

    @Query("DELETE FROM expense_splits WHERE personId = :personId")
    suspend fun deleteAllByPerson(personId: Long)

    @Query("DELETE FROM expense_splits WHERE personId = :personId")
    suspend fun deleteSplitsByPerson(personId: Long)

    @Query("""
        SELECT SUM(splitAmount) 
        FROM expense_splits 
        WHERE personId = :personId 
        AND expenseId IN (SELECT expenseId FROM expenses WHERE tripId = :tripId)
    """)
    suspend fun getTotalSplitForPersonInTrip(tripId: Long, personId: Long): Double?

    @Query("""
        SELECT COALESCE(SUM(es.splitAmount), 0) as amount
        FROM expense_splits es
        INNER JOIN expenses e ON es.expenseId = e.expenseId
        WHERE e.tripId = :tripId AND es.personId = :personId
    """)
    fun getTotalOwedByPersonInTrip(tripId: Long, personId: Long): LiveData<Double>
}