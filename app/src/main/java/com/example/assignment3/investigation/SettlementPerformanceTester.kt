package com.example.assignment3.investigation

import android.os.SystemClock
import com.example.assignment3.utils.BalanceCalculator
import com.example.assignment3.utils.BalanceCalculatorGraph
import kotlin.system.measureTimeMillis

/**
 * Performance testing framework for comparing settlement algorithms
 * Used for Assignment 3 Investigation
 */
object SettlementPerformanceTester {

    data class PerformanceResult(
        val algorithmName: String,
        val groupSize: Int,
        val executionTimeMs: Long,
        val memoryUsedBytes: Long,
        val numberOfTransactions: Int,
        val iterations: Int
    )

    data class TestScenario(
        val name: String,
        val groupSize: Int,
        val balanceDistribution: BalanceDistribution
    )

    enum class BalanceDistribution {
        UNIFORM,        // Everyone owes/is owed similar amounts
        SKEWED,         // One person paid most, others owe
        COMPLEX         // Multiple creditors and debtors with varying amounts
    }

    /**
     * Run comprehensive performance tests comparing both algorithms
     */
    fun runComprehensiveTests(): List<PerformanceResult> {
        val results = mutableListOf<PerformanceResult>()

        // Test scenarios with increasing complexity
        val scenarios = listOf(
            TestScenario("Small Group - Uniform", 3, BalanceDistribution.UNIFORM),
            TestScenario("Small Group - Skewed", 3, BalanceDistribution.SKEWED),
            TestScenario("Medium Group - Uniform", 5, BalanceDistribution.UNIFORM),
            TestScenario("Medium Group - Complex", 5, BalanceDistribution.COMPLEX),
            TestScenario("Medium Group - Skewed", 5, BalanceDistribution.SKEWED),
            TestScenario("Large Group - Uniform", 10, BalanceDistribution.UNIFORM),
            TestScenario("Large Group - Complex", 10, BalanceDistribution.COMPLEX),
            TestScenario("Very Large Group - Uniform", 20, BalanceDistribution.UNIFORM),
            TestScenario("Very Large Group - Complex", 20, BalanceDistribution.COMPLEX),
            TestScenario("Extreme Group - Uniform", 50, BalanceDistribution.UNIFORM),
            TestScenario("Extreme Group - Complex", 50, BalanceDistribution.COMPLEX)
        )

        scenarios.forEach { scenario ->
            // Test Greedy Algorithm
            results.add(testAlgorithm(
                algorithmName = "Greedy",
                scenario = scenario,
                useGraph = false
            ))

            // Test Graph Algorithm
            results.add(testAlgorithm(
                algorithmName = "Graph-Based",
                scenario = scenario,
                useGraph = true
            ))
        }

        return results
    }

    /**
     * Test a single algorithm with a specific scenario
     */
    private fun testAlgorithm(
        algorithmName: String,
        scenario: TestScenario,
        useGraph: Boolean,
        iterations: Int = 100 // Run multiple times for accuracy
    ): PerformanceResult {
        val (balances, people) = generateTestData(
            scenario.groupSize,
            scenario.balanceDistribution
        )

        // Warm up JVM
        repeat(10) {
            if (useGraph) {
                BalanceCalculatorGraph.calculateSettlements(balances, people)
            } else {
                BalanceCalculator.calculateSettlements(balances, people)
            }
        }

        // Force garbage collection before test
        System.gc()
        Thread.sleep(100)

        val memoryBefore = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()

        var totalTransactions = 0
        val executionTime = measureTimeMillis {
            repeat(iterations) {
                val settlements = if (useGraph) {
                    BalanceCalculatorGraph.calculateSettlements(balances, people)
                } else {
                    BalanceCalculator.calculateSettlements(balances, people)
                }
                totalTransactions = settlements.size
            }
        }

        val memoryAfter = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()
        val memoryUsed = memoryAfter - memoryBefore

        return PerformanceResult(
            algorithmName = "$algorithmName - ${scenario.name}",
            groupSize = scenario.groupSize,
            executionTimeMs = executionTime / iterations, // Average time
            memoryUsedBytes = memoryUsed / iterations,
            numberOfTransactions = totalTransactions,
            iterations = iterations
        )
    }

    /**
     * Generate test data with specified balance distribution
     */
    fun generateTestData(
        groupSize: Int,
        distribution: BalanceDistribution
    ): Pair<Map<Long, Double>, Map<Long, String>> {
        val balances = mutableMapOf<Long, Double>()
        val people = mutableMapOf<Long, String>()

        // Generate people
        for (i in 1L..groupSize) {
            people[i] = "Person$i"
        }

        when (distribution) {
            BalanceDistribution.UNIFORM -> {
                // Half owe, half are owed, similar amounts
                val halfSize = groupSize / 2
                for (i in 1L..halfSize) {
                    balances[i] = 100.0 + (i * 10)  // Owed
                }
                for (i in (halfSize + 1)..groupSize) {
                    balances[i.toLong()] = -(100.0 + ((i - halfSize) * 10))  // Owes
                }
            }

            BalanceDistribution.SKEWED -> {
                // One person paid for everything, everyone else owes
                balances[1L] = (groupSize - 1) * 100.0  // One big creditor
                for (i in 2L..groupSize) {
                    balances[i] = -100.0  // Everyone owes the same
                }
            }

            BalanceDistribution.COMPLEX -> {
                // Multiple creditors and debtors with varying amounts
                var totalBalance = 0.0
                for (i in 1L until groupSize) {
                    val balance = (50..200).random() * if (i % 2 == 0L) 1.0 else -1.0
                    balances[i] = balance
                    totalBalance += balance
                }
                // Last person balances everything out
                balances[groupSize.toLong()] = -totalBalance
            }
        }

        // Ensure balances sum to approximately zero
        val sum = balances.values.sum()
        if (kotlin.math.abs(sum) > 0.01) {
            // Adjust first person's balance to make sum zero
            balances[1L] = (balances[1L] ?: 0.0) - sum
        }

        return Pair(balances, people)
    }

    /**
     * Format results as CSV for analysis
     */
    fun formatResultsAsCSV(results: List<PerformanceResult>): String {
        val sb = StringBuilder()
        sb.appendLine("Algorithm,Group Size,Execution Time (ms),Memory Used (bytes),Transactions,Iterations")

        results.forEach { result ->
            sb.appendLine(
                "${result.algorithmName},${result.groupSize},${result.executionTimeMs}," +
                        "${result.memoryUsedBytes},${result.numberOfTransactions},${result.iterations}"
            )
        }

        return sb.toString()
    }

    /**
     * Format results as readable report
     */
    fun formatResultsAsReport(results: List<PerformanceResult>): String {
        val sb = StringBuilder()
        sb.appendLine("=".repeat(80))
        sb.appendLine("SETTLEMENT ALGORITHM PERFORMANCE COMPARISON")
        sb.appendLine("=".repeat(80))
        sb.appendLine()

        val groupedBySize = results.groupBy { it.groupSize }

        groupedBySize.forEach { (size, sizeResults) ->
            sb.appendLine("GROUP SIZE: $size people")
            sb.appendLine("-".repeat(80))

            sizeResults.forEach { result ->
                sb.appendLine("  ${result.algorithmName}:")
                sb.appendLine("    Execution Time: ${result.executionTimeMs} ms")
                sb.appendLine("    Memory Used: ${formatBytes(result.memoryUsedBytes)}")
                sb.appendLine("    Transactions: ${result.numberOfTransactions}")
                sb.appendLine()
            }

            // Comparison
            if (sizeResults.size >= 2) {
                val greedy = sizeResults.find { it.algorithmName.contains("Greedy") }
                val graph = sizeResults.find { it.algorithmName.contains("Graph") }

                if (greedy != null && graph != null) {
                    val timeDiff = ((graph.executionTimeMs - greedy.executionTimeMs).toDouble() / greedy.executionTimeMs * 100)
                    val memDiff = ((graph.memoryUsedBytes - greedy.memoryUsedBytes).toDouble() / greedy.memoryUsedBytes * 100)

                    sb.appendLine("  COMPARISON:")
                    sb.appendLine("    Graph is ${String.format("%.1f", timeDiff)}% ${if (timeDiff > 0) "slower" else "faster"} than Greedy")
                    sb.appendLine("    Graph uses ${String.format("%.1f", memDiff)}% ${if (memDiff > 0) "more" else "less"} memory than Greedy")

                    if (graph.numberOfTransactions < greedy.numberOfTransactions) {
                        sb.appendLine("    Graph produces ${greedy.numberOfTransactions - graph.numberOfTransactions} fewer transaction(s)")
                    } else if (graph.numberOfTransactions > greedy.numberOfTransactions) {
                        sb.appendLine("    Graph produces ${graph.numberOfTransactions - greedy.numberOfTransactions} more transaction(s)")
                    } else {
                        sb.appendLine("    Both produce the same number of transactions")
                    }
                }
            }

            sb.appendLine()
        }

        return sb.toString()
    }

    /**
     * Format bytes to human-readable format
     */
    private fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> "${bytes / (1024 * 1024)} MB"
        }
    }

    /**
     * Quick test for debugging
     */
    fun runQuickTest(): String {
        val (balances, people) = generateTestData(5, BalanceDistribution.COMPLEX)

        val greedyTime = measureTimeMillis {
            val settlements = BalanceCalculator.calculateSettlements(balances, people)
        }

        val graphTime = measureTimeMillis {
            val settlements = BalanceCalculatorGraph.calculateSettlements(balances, people)
        }

        return """
            Quick Test (5 people, complex distribution):
            Greedy: ${greedyTime}ms
            Graph: ${graphTime}ms
        """.trimIndent()
    }
}
