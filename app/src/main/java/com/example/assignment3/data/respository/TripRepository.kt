package com.example.assignment3.data.repository

import androidx.lifecycle.LiveData
import com.example.assignment3.data.dao.*
import com.example.assignment3.data.entity.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for Trip-related operations
 * Provides a clean API for data access to the UI layer
 */
class TripRepository(
    private val tripDao: TripDao,
    private val personDao: PersonDao,
    private val expenseDao: ExpenseDao,
    private val expenseSplitDao: ExpenseSplitDao,
    private val settlementPaymentDao: SettlementPaymentDao
) {

    // Trip operations
    val allTrips: LiveData<List<Trip>> = tripDao.getAllTrips()

    fun getTripById(tripId: Long): LiveData<Trip?> = tripDao.getTripById(tripId)

    suspend fun getTripByIdSync(tripId: Long): Trip? = tripDao.getTripByIdSync(tripId)

    fun getTripWithPeople(tripId: Long): LiveData<TripWithPeople?> = tripDao.getTripWithPeople(tripId)

    suspend fun insertTrip(trip: Trip): Long = tripDao.insert(trip)

    suspend fun updateTrip(trip: Trip) = tripDao.update(trip)

    suspend fun deleteTripCompletely(trip: Trip) {
        withContext(Dispatchers.IO) {
            tripDao.delete(trip)
        }
    }

    // Person operations
    fun getPeopleByTrip(tripId: Long): LiveData<List<Person>> = personDao.getPeopleByTrip(tripId)

    suspend fun getPeopleByTripSync(tripId: Long): List<Person> = personDao.getPeopleByTripSync(tripId)

    suspend fun getPersonByIdSync(personId: Long): Person? = personDao.getPersonByIdSync(personId)

    suspend fun insertPerson(person: Person): Long = personDao.insert(person)

    suspend fun insertPeople(people: List<Person>): List<Long> = personDao.insertAll(people)

    suspend fun updatePerson(person: Person) {
        withContext(Dispatchers.IO) {
            personDao.updatePerson(person)
        }
    }

    suspend fun deletePerson(person: Person) {
        withContext(Dispatchers.IO) {
            personDao.deletePerson(person)
        }
    }

    suspend fun getCurrentUserForTrip(tripId: Long): Person? = personDao.getCurrentUserForTrip(tripId)

    // Expense operations
    fun getExpensesByTrip(tripId: Long): LiveData<List<Expense>> = expenseDao.getExpensesByTrip(tripId)

    fun getExpensesWithPayerByTrip(tripId: Long): LiveData<List<ExpenseWithPayer>> =
        expenseDao.getExpensesWithPayerByTrip(tripId)

    fun getExpenseDetailsForTrip(tripId: Long): LiveData<List<ExpenseDetail>> =
        expenseDao.getExpenseDetailsForTrip(tripId)

    fun getExpenseWithSplits(expenseId: Long): LiveData<ExpenseWithSplits?> {
        return expenseDao.getExpenseWithSplits(expenseId)
    }

    suspend fun getExpenseWithSplitsSync(expenseId: Long): ExpenseWithSplits? =
        expenseDao.getExpenseWithSplitsSync(expenseId)

    suspend fun insertExpense(expense: Expense): Long = expenseDao.insert(expense)

    suspend fun updateExpense(expense: Expense) = expenseDao.update(expense)

    suspend fun deleteExpense(expense: Expense) {
        withContext(Dispatchers.IO) {
            // First delete all splits for this expense
            expenseSplitDao.deleteAllByExpense(expense.expenseId)
            // Then delete the expense itself
            expenseDao.deleteExpense(expense)
        }
    }

    fun getTotalExpensesForTrip(tripId: Long): LiveData<Double?> {
        return expenseDao.getTotalExpensesForTrip(tripId)
    }

    suspend fun getTotalExpensesForTripSync(tripId: Long): Double =
        expenseDao.getTotalExpensesForTripSync(tripId) ?: 0.0

    suspend fun getTotalPaidByPerson(tripId: Long, personId: Long): Double =
        expenseDao.getTotalPaidByPerson(tripId, personId) ?: 0.0

    fun searchExpenses(tripId: Long, query: String): LiveData<List<Expense>> =
        expenseDao.searchExpenses(tripId, query)

    // ExpenseSplit operations
    fun getSplitsByExpense(expenseId: Long): LiveData<List<ExpenseSplit>> =
        expenseSplitDao.getSplitsByExpense(expenseId)

    suspend fun getSplitsByExpenseSync(expenseId: Long): List<ExpenseSplit> =
        expenseSplitDao.getSplitsByExpenseSync(expenseId)

    suspend fun insertExpenseSplit(split: ExpenseSplit): Long = expenseSplitDao.insert(split)

    suspend fun insertExpenseSplits(splits: List<ExpenseSplit>) = expenseSplitDao.insertAll(splits)

    suspend fun deleteAllSplitsByExpense(expenseId: Long) = expenseSplitDao.deleteAllByExpense(expenseId)

    suspend fun getTotalSplitForPersonInTrip(tripId: Long, personId: Long): Double =
        expenseSplitDao.getTotalSplitForPersonInTrip(tripId, personId) ?: 0.0

    /**
     * Insert a complete expense with its splits in a transaction
     */
    suspend fun insertExpenseWithSplits(expense: Expense, splits: List<ExpenseSplit>): Long {
        val expenseId = expenseDao.insert(expense)
        val splitsWithId = splits.map { it.copy(expenseId = expenseId) }
        expenseSplitDao.insertAll(splitsWithId)
        return expenseId
    }

    /**
     * Update an expense and its splits in a transaction
     */
    suspend fun updateExpenseWithSplits(expense: Expense, splits: List<ExpenseSplit>) {
        expenseDao.update(expense)
        expenseSplitDao.deleteAllByExpense(expense.expenseId)
        expenseSplitDao.insertAll(splits)
    }

    /**
     * Delete an expense and all its splits
     */
    suspend fun deleteExpenseWithSplits(expense: Expense) {
        expenseSplitDao.deleteAllByExpense(expenseId = expense.expenseId)
        expenseDao.deleteExpense(expense)
    }

    /**
     * Calculate balance for a person in a trip
     * Returns: (amount paid by person) - (amount person owes)
     */
    suspend fun calculatePersonBalance(tripId: Long, personId: Long): Double {
        val totalPaid = getTotalPaidByPerson(tripId, personId)
        val totalOwed = getTotalSplitForPersonInTrip(tripId, personId)
        return totalPaid - totalOwed
    }

    /**
     * Get all balances for people in a trip
     * Returns map of personId to balance amount
     */
    suspend fun getAllBalancesForTrip(tripId: Long): Map<Long, Double> {
        val people = getPeopleByTripSync(tripId)
        return people.associate { person ->
            person.personId to calculatePersonBalance(tripId, person.personId)
        }
    }
    // SettlementPayment operations
    suspend fun insertSettlementPayment(payment: SettlementPayment): Long {
        return settlementPaymentDao.insert(payment)
    }

    fun getPaymentsByTrip(tripId: Long): LiveData<List<SettlementPayment>> {
        return settlementPaymentDao.getPaymentsByTrip(tripId)
    }

    suspend fun getPaymentsByTripSync(tripId: Long): List<SettlementPayment> {
        return settlementPaymentDao.getPaymentsByTripSync(tripId)
    }

    suspend fun getTotalPaidBetween(tripId: Long, fromPersonId: Long, toPersonId: Long): Double {
        return settlementPaymentDao.getTotalPaidBetween(tripId, fromPersonId, toPersonId)
    }

    suspend fun checkPaymentOrReminder(
        tripId: Long,
        fromPersonId: Long,
        toPersonId: Long,
        isReminder: Boolean
    ): SettlementPayment? {
        return settlementPaymentDao.checkPaymentOrReminder(tripId, fromPersonId, toPersonId, isReminder)
    }

    suspend fun deleteRemindersBetween(tripId: Long, fromPersonId: Long, toPersonId: Long) {
        settlementPaymentDao.deleteRemindersBetween(tripId, fromPersonId, toPersonId)
    }

    /**
     * Calculate adjusted balance for a person considering settlement payments
     * Formula:
     * - If person owes (negative balance): add back what they paid
     * - If person is owed (positive balance): subtract what they received
     */
    suspend fun calculateAdjustedPersonBalance(tripId: Long, personId: Long): Double {
        val baseBalance = calculatePersonBalance(tripId, personId)

        val payments = getPaymentsByTripSync(tripId)

        // Get payments this person made (they paid off their debt)
        val paymentsMade = payments
            .filter { it.fromPersonId == personId && !it.isReminderSent }
            .sumOf { it.amount }

        // Get payments this person received (their debt was paid to them)
        val paymentsReceived = payments
            .filter { it.toPersonId == personId && !it.isReminderSent }
            .sumOf { it.amount }

        // Adjust balance:
        // If person owes money (negative balance), add back payments they made
        // If person is owed money (positive balance), subtract payments they received
        return when {
            baseBalance < 0 -> baseBalance + paymentsMade  // Person owes, so reduce debt
            baseBalance > 0 -> baseBalance - paymentsReceived  // Person is owed, so reduce receivable
            else -> 0.0
        }
    }

    /**
     * Get all adjusted balances for people in a trip
     * This accounts for settlement payments
     */
    suspend fun getAllAdjustedBalancesForTrip(tripId: Long): Map<Long, Double> {
        val people = getPeopleByTripSync(tripId)
        return people.associate { person ->
            person.personId to calculateAdjustedPersonBalance(tripId, person.personId)
        }
    }
}