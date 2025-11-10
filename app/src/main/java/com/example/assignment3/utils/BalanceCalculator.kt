package com.example.assignment3.utils

/**
 * Represents a balance between two people
 */
data class PersonBalance(
    val personId: Long,
    val personName: String,
    val balance: Double, // Positive = receiving, Negative = owes
    val isCurrentUser: Boolean = false
)

/**
 * Represents a settlement transaction (who owes whom)
 */
data class Settlement(
    val fromPersonId: Long,
    val fromPersonName: String,
    val toPersonId: Long,
    val toPersonName: String,
    val amount: Double,
    val involvesCurrentUser: Boolean = false,
    val currentUserOwes: Boolean = false,  // true if current user owes, false if they receive
    val isPaymentMarked: Boolean = false,  // true if "Mark as Paid" was clicked
    val isReminderSent: Boolean = false    // true if "Send Reminder" was clicked
)

/**
 * Utility class to calculate optimal settlements for a trip
 */
object BalanceCalculator {
    /**
     * Calculate optimal settlements to minimize number of transactions
     * Uses a greedy algorithm
     *
     * @param balances Map of personId to their balance (paid - owed)
     * @param people Map of personId to Person names
     * @param currentUserId ID of the current user
     * @return List of settlements showing who should pay whom
     */
    fun calculateSettlements(
        balances: Map<Long, Double>,
        people: Map<Long, String>,
        currentUserId: Long? = null
    ): List<Settlement> {
        val settlements = mutableListOf<Settlement>()

        // Separate creditors (positive balance) and debtors (negative balance)
        val creditors = balances.filter { it.value > 0.01 } // Small threshold for floating point
            .map { it.key to it.value }
            .toMutableList()
            .sortedByDescending { it.second }

        val debtors = balances.filter { it.value < -0.01 }
            .map { it.key to -it.value } // Convert to positive amounts owed
            .toMutableList()
            .sortedByDescending { it.second }

        val creditorQueue = creditors.toMutableList()
        val debtorQueue = debtors.toMutableList()

        // Greedy matching: match largest creditor with largest debtor
        while (creditorQueue.isNotEmpty() && debtorQueue.isNotEmpty()) {
            val (creditorId, creditorAmount) = creditorQueue.removeAt(0)
            val (debtorId, debtorAmount) = debtorQueue.removeAt(0)

            val settlementAmount = minOf(creditorAmount, debtorAmount)

            val involvesCurrentUser = currentUserId != null &&
                    (debtorId == currentUserId || creditorId == currentUserId)
            val currentUserOwes = currentUserId != null && debtorId == currentUserId

            settlements.add(
                Settlement(
                    fromPersonId = debtorId,
                    fromPersonName = people[debtorId] ?: "Unknown",
                    toPersonId = creditorId,
                    toPersonName = people[creditorId] ?: "Unknown",
                    amount = settlementAmount,
                    involvesCurrentUser = involvesCurrentUser,
                    currentUserOwes = currentUserOwes
                )
            )

            // Re-add if there's remaining balance
            val remainingCreditor = creditorAmount - settlementAmount
            if (remainingCreditor > 0.01) {
                creditorQueue.add(0, creditorId to remainingCreditor)
            }

            val remainingDebtor = debtorAmount - settlementAmount
            if (remainingDebtor > 0.01) {
                debtorQueue.add(0, debtorId to remainingDebtor)
            }
        }

        return settlements
    }

    /**
     * Create PersonBalance objects from balance map
     */
    fun createPersonBalances(
        balances: Map<Long, Double>,
        people: Map<Long, String>,
        currentUserId: Long?
    ): List<PersonBalance> {
        return balances.map { (personId, balance) ->
            PersonBalance(
                personId = personId,
                personName = people[personId] ?: "Unknown",
                balance = balance,
                isCurrentUser = personId == currentUserId
            )
        }.sortedByDescending { it.balance } // Sort by balance descending
    }
}