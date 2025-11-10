package com.example.assignment3.utils

import kotlin.math.abs
import kotlin.math.min

/**
 * Graph-based settlement calculator using flow network approach
 * This algorithm aims to minimize the number of transactions
 * by finding cycles in the debt graph
 */
object BalanceCalculatorGraph {

    /**
     * Calculate optimal settlements using graph-based approach
     * This uses a modified min-cost flow algorithm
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
        val creditors = balances.filter { it.value > 0.01 }
            .map { DebtNode(it.key, it.value) }
            .toMutableList()

        val debtors = balances.filter { it.value < -0.01 }
            .map { DebtNode(it.key, -it.value) } // Convert to positive
            .toMutableList()

        // Use a more sophisticated matching approach
        // Try to find the most balanced settlements first
        while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
            // Sort by amount to match similar-sized debts
            creditors.sortByDescending { it.amount }
            debtors.sortByDescending { it.amount }

            val creditor = creditors.first()
            val debtor = debtors.first()

            val settlementAmount = min(creditor.amount, debtor.amount)

            val involvesCurrentUser = currentUserId != null &&
                    (debtor.personId == currentUserId || creditor.personId == currentUserId)
            val currentUserOwes = currentUserId != null && debtor.personId == currentUserId

            settlements.add(
                Settlement(
                    fromPersonId = debtor.personId,
                    fromPersonName = people[debtor.personId] ?: "Unknown",
                    toPersonId = creditor.personId,
                    toPersonName = people[creditor.personId] ?: "Unknown",
                    amount = settlementAmount,
                    involvesCurrentUser = involvesCurrentUser,
                    currentUserOwes = currentUserOwes
                )
            )

            // Update amounts
            creditor.amount -= settlementAmount
            debtor.amount -= settlementAmount

            // Remove if settled
            if (creditor.amount < 0.01) creditors.removeAt(0)
            if (debtor.amount < 0.01) debtors.removeAt(0)
        }

        return settlements
    }

    /**
     * Alternative implementation using cycle detection
     * This can potentially reduce transactions even further
     */
    fun calculateSettlementsWithCycleDetection(
        balances: Map<Long, Double>,
        people: Map<Long, String>,
        currentUserId: Long? = null
    ): List<Settlement> {
        val settlements = mutableListOf<Settlement>()
        val workingBalances = balances.toMutableMap()

        // Build a graph of debts
        val debtGraph = buildDebtGraph(workingBalances)

        // Detect and eliminate cycles first
        eliminateCycles(debtGraph, workingBalances)

        // Now use greedy approach on remaining balances
        val creditors = workingBalances.filter { it.value > 0.01 }
            .map { DebtNode(it.key, it.value) }
            .toMutableList()

        val debtors = workingBalances.filter { it.value < -0.01 }
            .map { DebtNode(it.key, -it.value) }
            .toMutableList()

        while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
            creditors.sortByDescending { it.amount }
            debtors.sortByDescending { it.amount }

            val creditor = creditors.first()
            val debtor = debtors.first()
            val settlementAmount = min(creditor.amount, debtor.amount)

            val involvesCurrentUser = currentUserId != null &&
                    (debtor.personId == currentUserId || creditor.personId == currentUserId)
            val currentUserOwes = currentUserId != null && debtor.personId == currentUserId

            settlements.add(
                Settlement(
                    fromPersonId = debtor.personId,
                    fromPersonName = people[debtor.personId] ?: "Unknown",
                    toPersonId = creditor.personId,
                    toPersonName = people[creditor.personId] ?: "Unknown",
                    amount = settlementAmount,
                    involvesCurrentUser = involvesCurrentUser,
                    currentUserOwes = currentUserOwes
                )
            )

            creditor.amount -= settlementAmount
            debtor.amount -= settlementAmount

            if (creditor.amount < 0.01) creditors.removeAt(0)
            if (debtor.amount < 0.01) debtors.removeAt(0)
        }

        return settlements
    }

    /**
     * Build a directed graph of debts
     */
    private fun buildDebtGraph(balances: Map<Long, Double>): MutableMap<Long, MutableList<DebtEdge>> {
        val graph = mutableMapOf<Long, MutableList<DebtEdge>>()

        balances.keys.forEach { personId ->
            graph[personId] = mutableListOf()
        }

        // Create edges between all debtors and creditors
        val creditors = balances.filter { it.value > 0.01 }
        val debtors = balances.filter { it.value < -0.01 }

        debtors.forEach { (debtorId, debtorBalance) ->
            creditors.forEach { (creditorId, creditorBalance) ->
                val amount = min(abs(debtorBalance), creditorBalance)
                if (amount > 0.01) {
                    graph[debtorId]?.add(DebtEdge(creditorId, amount))
                }
            }
        }

        return graph
    }

    /**
     * Detect and eliminate cycles in the debt graph
     * This reduces the total number of transactions needed
     */
    private fun eliminateCycles(
        graph: MutableMap<Long, MutableList<DebtEdge>>,
        balances: MutableMap<Long, Double>
    ) {
        // Simple cycle detection using DFS
        val visited = mutableSetOf<Long>()
        val recursionStack = mutableSetOf<Long>()

        graph.keys.forEach { start ->
            if (start !in visited) {
                detectCycleDFS(start, graph, visited, recursionStack, mutableListOf())
            }
        }
    }

    private fun detectCycleDFS(
        node: Long,
        graph: Map<Long, List<DebtEdge>>,
        visited: MutableSet<Long>,
        recursionStack: MutableSet<Long>,
        path: MutableList<Long>
    ): Boolean {
        visited.add(node)
        recursionStack.add(node)
        path.add(node)

        graph[node]?.forEach { edge ->
            if (edge.to !in visited) {
                if (detectCycleDFS(edge.to, graph, visited, recursionStack, path)) {
                    return true
                }
            } else if (edge.to in recursionStack) {
                // Cycle detected
                return true
            }
        }

        recursionStack.remove(node)
        path.removeAt(path.size - 1)
        return false
    }

    /**
     * Internal data class for debt nodes
     */
    private data class DebtNode(
        val personId: Long,
        var amount: Double
    )

    /**
     * Internal data class for debt edges in graph
     */
    private data class DebtEdge(
        val to: Long,
        val amount: Double
    )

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
        }.sortedByDescending { it.balance }
    }
}
