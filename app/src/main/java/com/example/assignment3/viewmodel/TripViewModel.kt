package com.example.assignment3.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.example.assignment3.data.database.TripSplitDatabase
import com.example.assignment3.data.entity.*
import com.example.assignment3.data.repository.TripRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.assignment3.ui.trip.AddEditTripActivity

/**
 * ViewModel for Trip-related operations
 */
class TripViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TripRepository

    val allTrips: LiveData<List<Trip>>

    init {
        val database = TripSplitDatabase.getDatabase(application)
        repository = TripRepository(
            database.tripDao(),
            database.personDao(),
            database.expenseDao(),
            database.expenseSplitDao(),
            database.settlementPaymentDao()
        )
        allTrips = repository.allTrips
    }

    // Trip operations
    fun getTripById(tripId: Long): LiveData<Trip?> = repository.getTripById(tripId)


    fun getTripWithPeople(tripId: Long): LiveData<TripWithPeople?> = repository.getTripWithPeople(tripId)

    fun insertTrip(trip: Trip, people: List<Person>, onComplete: (Long) -> Unit) = viewModelScope.launch {
        val tripId = repository.insertTrip(trip)
        val peopleWithTripId = people.map { it.copy(tripId = tripId) }
        repository.insertPeople(peopleWithTripId)
        onComplete(tripId)
    }

    fun deleteTripById(tripId: Long, onComplete: () -> Unit) = viewModelScope.launch {
        val trip = repository.getTripByIdSync(tripId) ?: return@launch
        repository.deleteTripCompletely(trip)
        withContext(Dispatchers.Main) { onComplete() }
    }


    fun updateTrip(trip: Trip, onComplete: () -> Unit = {}) = viewModelScope.launch {
        repository.updateTrip(trip)
        onComplete()
    }

    fun deleteTrip(trip: Trip, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteTripCompletely(trip)
                onComplete()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // NEW: Suspend function to update trip synchronously
    suspend fun updateTripSync(tripId: Long, title: String, emoji: String, currency: String) {
        withContext(Dispatchers.IO) {
            val trip = repository.getTripByIdSync(tripId) ?: return@withContext
            val updated = trip.copy(title = title, emoji = emoji, currency = currency)
            repository.updateTrip(updated)
        }
    }

    // NEW: Suspend function to update trip people without LiveData observers
    suspend fun updateTripPeople(tripId: Long, inputs: List<AddEditTripActivity.ParticipantInput>) {
        withContext(Dispatchers.IO) {
            // Fetch existing people synchronously
            val existingPeople = repository.getPeopleByTripSync(tripId)
            val byId = existingPeople.associateBy { it.personId }

            // Build desired list from UI (preserve isCurrentUser)
            val desired = inputs.mapIndexed { idx, slot ->
                val name = slot.editText.text.toString().trim()
                val isMe = slot.isCurrentUser || (idx == 0 && byId.values.none { it.isCurrentUser })
                if (slot.personId != null) {
                    // Update existing person
                    Person(personId = slot.personId!!, tripId = tripId, name = name, isCurrentUser = isMe)
                } else {
                    // Insert new person
                    Person(tripId = tripId, name = name, isCurrentUser = isMe)
                }
            }

            // Compute deletes = existing ids not present in desired ids
            val desiredIds = desired.mapNotNull { if (it.personId == 0L) null else it.personId }.toSet()
            val toDelete = existingPeople.filter { it.personId !in desiredIds }

            // Apply changes
            toDelete.forEach { p -> repository.deletePerson(p) }
            desired.forEach { p ->
                if (p.personId == 0L) {
                    repository.insertPerson(p)
                } else {
                    repository.updatePerson(p)
                }
            }
        }
    }

    // People operations
    fun getPeopleByTrip(tripId: Long): LiveData<List<Person>> = repository.getPeopleByTrip(tripId)

    fun insertPerson(person: Person, onComplete: (Long) -> Unit = {}) = viewModelScope.launch {
        val personId = repository.insertPerson(person)
        onComplete(personId)
    }

    fun updatePerson(person: Person, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.updatePerson(person)
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun deletePerson(person: Person, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deletePerson(person)
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    // Expense operations
    fun getExpensesByTrip(tripId: Long): LiveData<List<Expense>> = repository.getExpensesByTrip(tripId)

    fun getExpensesWithPayerByTrip(tripId: Long): LiveData<List<ExpenseWithPayer>> =
        repository.getExpensesWithPayerByTrip(tripId)

    fun getExpenseDetailsForTrip(tripId: Long): LiveData<List<ExpenseDetail>> =
        repository.getExpenseDetailsForTrip(tripId)

    fun getExpenseWithSplits(expenseId: Long): LiveData<ExpenseWithSplits?> {
        return repository.getExpenseWithSplits(expenseId)
    }

    fun getTotalExpensesForTrip(tripId: Long): LiveData<Double?> {
        return repository.getTotalExpensesForTrip(tripId)
    }

    fun insertExpenseWithSplits(
        expense: Expense,
        splits: List<ExpenseSplit>,
        onComplete: (Long) -> Unit = {}
    ) = viewModelScope.launch {
        val expenseId = repository.insertExpenseWithSplits(expense, splits)
        onComplete(expenseId)
    }

    fun updateExpenseWithSplits(
        expense: Expense,
        splits: List<ExpenseSplit>,
        onComplete: () -> Unit = {}
    ) = viewModelScope.launch {
        repository.updateExpenseWithSplits(expense, splits)
        onComplete()
    }

    fun deleteExpense(expense: Expense, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun searchExpenses(tripId: Long, query: String): LiveData<List<Expense>> =
        repository.searchExpenses(tripId, query)

    // Balance operations
    fun calculatePersonBalance(tripId: Long, personId: Long, onResult: (Double) -> Unit) =
        viewModelScope.launch {
            val balance = repository.calculatePersonBalance(tripId, personId)
            onResult(balance)
        }

    fun getAllBalancesForTrip(tripId: Long, onResult: (Map<Long, Double>) -> Unit) =
        viewModelScope.launch {
            val balances = repository.getAllBalancesForTrip(tripId)
            onResult(balances)
        }
    // Settlement Payment operations
    fun insertSettlementPayment(payment: SettlementPayment, onComplete: (Long) -> Unit = {}) = viewModelScope.launch {
        val paymentId = repository.insertSettlementPayment(payment)
        onComplete(paymentId)
    }

    fun getPaymentsByTrip(tripId: Long): LiveData<List<SettlementPayment>> {
        return repository.getPaymentsByTrip(tripId)
    }

    fun getAllAdjustedBalancesForTrip(tripId: Long, onResult: (Map<Long, Double>) -> Unit) =
        viewModelScope.launch {
            val balances = repository.getAllAdjustedBalancesForTrip(tripId)
            onResult(balances)
        }

    fun checkPaymentOrReminder(
        tripId: Long,
        fromPersonId: Long,
        toPersonId: Long,
        isReminder: Boolean,
        onResult: (SettlementPayment?) -> Unit
    ) = viewModelScope.launch {
        val payment = repository.checkPaymentOrReminder(tripId, fromPersonId, toPersonId, isReminder)
        onResult(payment)
    }

}