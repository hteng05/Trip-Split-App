package com.example.assignment3.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.assignment3.data.entity.Expense
import com.example.assignment3.data.entity.ExpenseDetail
import com.example.assignment3.data.entity.ExpenseWithPayer
import com.example.assignment3.data.entity.ExpenseWithSplits

/**
 * Data Access Object for Expense entity
 */
@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses WHERE tripId = :tripId ORDER BY date DESC")
    fun getExpensesByTrip(tripId: Long): LiveData<List<Expense>>

    @Query("SELECT * FROM expenses WHERE tripId = :tripId ORDER BY date DESC")
    suspend fun getExpensesByTripSync(tripId: Long): List<Expense>

    @Transaction
    @Query("SELECT * FROM expenses WHERE tripId = :tripId ORDER BY date DESC")
    fun getExpensesWithPayerByTrip(tripId: Long): LiveData<List<ExpenseWithPayer>>

    @Transaction
    @Query("SELECT * FROM expenses WHERE expenseId = :expenseId")
    fun getExpenseWithSplits(expenseId: Long): LiveData<ExpenseWithSplits?>

    @Transaction
    @Query("SELECT * FROM expenses WHERE expenseId = :expenseId")
    suspend fun getExpenseWithSplitsSync(expenseId: Long): ExpenseWithSplits?

    @Transaction
    @Query("SELECT * FROM expenses WHERE tripId = :tripId ORDER BY date DESC")
    fun getExpenseDetailsForTrip(tripId: Long): LiveData<List<ExpenseDetail>>

    @Query("SELECT * FROM expenses WHERE expenseId = :expenseId")
    suspend fun getExpenseByIdSync(expenseId: Long): Expense?

    @Query("SELECT * FROM expenses WHERE expenseId = :expenseId")
    fun getExpenseById(expenseId: Long): LiveData<Expense?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: Expense): Long

    @Update
    suspend fun update(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    @Query("DELETE FROM expenses WHERE tripId = :tripId")
    suspend fun deleteAllByTrip(tripId: Long)

    @Query("SELECT SUM(amount) FROM expenses WHERE tripId = :tripId")
    fun getTotalExpensesForTrip(tripId: Long): LiveData<Double?>

    @Query("SELECT SUM(amount) FROM expenses WHERE tripId = :tripId")
    suspend fun getTotalExpensesForTripSync(tripId: Long): Double?

    @Query("SELECT SUM(amount) FROM expenses WHERE tripId = :tripId AND paidByPersonId = :personId")
    suspend fun getTotalPaidByPerson(tripId: Long, personId: Long): Double?

    @Query("SELECT * FROM expenses WHERE tripId = :tripId AND (title LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%') ORDER BY date DESC")
    fun searchExpenses(tripId: Long, query: String): LiveData<List<Expense>>
}