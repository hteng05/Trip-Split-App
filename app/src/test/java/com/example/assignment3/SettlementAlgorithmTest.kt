package com.example.assignment3

import com.example.assignment3.investigation.SettlementPerformanceTester
import com.example.assignment3.utils.BalanceCalculator
import com.example.assignment3.utils.BalanceCalculatorGraph
import kotlin.system.measureTimeMillis

/**
 * Unit tests for Settlement Algorithm Investigation
 * Tests both Greedy and Graph-based algorithms
 */
class SettlementAlgorithmTest {

    @Test
    fun `both algorithms produce valid settlements for simple case`() {
        // Arrange
        val balances = mapOf(
            1L to 100.0,
            2L to -100.0
        )
        val people = mapOf(
            1L to "Alice",
            2L to "Bob"
        )

        // Act
        val greedyResult = BalanceCalculator.calculateSettlements(balances, people)
        val graphResult = BalanceCalculatorGraph.calculateSettlements(balances, people)

        // Assert
        assertEquals(1, greedyResult.size)
        assertEquals(1, graphResult.size)

        assertEquals(100.0, greedyResult[0].amount, 0.01)
        assertEquals(100.0, graphResult[0].amount, 0.01)
    }

    @Test
    fun `both algorithms handle complex scenarios correctly`() {
        // Arrange
        val balances = mapOf(
            1L to 150.0,   // Alice is owed 150
            2L to 50.0,    // Bob is owed 50
            3L to -80.0,   // Charlie owes 80
            4L to -70.0,   // David owes 70
            5L to -50.0    // Eve owes 50
        )
        val people = mapOf(
            1L to "Alice",
            2L to "Bob",
            3L to "Charlie",
            4L to "David",
            5L to "Eve"
        )

        // Act
        val greedyResult = BalanceCalculator.calculateSettlements(balances, people)
        val graphResult = BalanceCalculatorGraph.calculateSettlements(balances, people)

        // Assert - Both should settle all debts
        val greedyTotal = greedyResult.sumOf { it.amount }
        val graphTotal = graphResult.sumOf { it.amount }

        assertEquals(200.0, greedyTotal, 0.01) // Total debt to settle
        assertEquals(200.0, graphTotal, 0.01)
    }

    @Test
    fun `greedy algorithm performance for small groups`() {
        // Arrange
        val (balances, people) = SettlementPerformanceTester.generateTestData(
            5,
            SettlementPerformanceTester.BalanceDistribution.UNIFORM
        )

        // Act & Assert
        val time = measureTimeMillis {
            repeat(1000) {
                BalanceCalculator.calculateSettlements(balances, people)
            }
        }

        // Should complete 1000 iterations in reasonable time
        assertTrue("Greedy took too long: ${time}ms", time < 1000)
    }

    @Test
    fun `graph algorithm performance for small groups`() {
        // Arrange
        val (balances, people) = SettlementPerformanceTester.generateTestData(
            5,
            SettlementPerformanceTester.BalanceDistribution.UNIFORM
        )

        // Act & Assert
        val time = measureTimeMillis {
            repeat(1000) {
                BalanceCalculatorGraph.calculateSettlements(balances, people)
            }
        }

        // Should complete 1000 iterations in reasonable time
        assertTrue("Graph took too long: ${time}ms", time < 1000)
    }

    @Test
    fun `algorithms produce same number of transactions for uniform distribution`() {
        // Arrange
        val (balances, people) = SettlementPerformanceTester.generateTestData(
            10,
            SettlementPerformanceTester.BalanceDistribution.UNIFORM
        )

        // Act
        val greedyResult = BalanceCalculator.calculateSettlements(balances, people)
        val graphResult = BalanceCalculatorGraph.calculateSettlements(balances, people)

        // Assert
        assertEquals(
            "Transaction counts should be similar for uniform distribution",
            greedyResult.size,
            graphResult.size
        )
    }

    @Test
    fun `test data generator creates balanced scenarios`() {
        // Test UNIFORM distribution
        val (uniformBalances, _) = SettlementPerformanceTester.generateTestData(
            10,
            SettlementPerformanceTester.BalanceDistribution.UNIFORM
        )

        val uniformSum = uniformBalances.values.sum()
        assertEquals("Uniform balances should sum to zero", 0.0, uniformSum, 0.01)

        // Test SKEWED distribution
        val (skewedBalances, _) = SettlementPerformanceTester.generateTestData(
            10,
            SettlementPerformanceTester.BalanceDistribution.SKEWED
        )

        val skewedSum = skewedBalances.values.sum()
        assertEquals("Skewed balances should sum to zero", 0.0, skewedSum, 0.01)

        // Test COMPLEX distribution
        val (complexBalances, _) = SettlementPerformanceTester.generateTestData(
            10,
            SettlementPerformanceTester.BalanceDistribution.COMPLEX
        )

        val complexSum = complexBalances.values.sum()
        assertEquals("Complex balances should sum to zero", 0.0, complexSum, 0.01)
    }

    @Test
    fun `performance scales with group size`() {
        val sizes = listOf(3, 5, 10, 20)
        val greedyTimes = mutableListOf<Long>()
        val graphTimes = mutableListOf<Long>()

        sizes.forEach { size ->
            val (balances, people) = SettlementPerformanceTester.generateTestData(
                size,
                SettlementPerformanceTester.BalanceDistribution.COMPLEX
            )

            val greedyTime = measureTimeMillis {
                repeat(100) {
                    BalanceCalculator.calculateSettlements(balances, people)
                }
            }
            greedyTimes.add(greedyTime)

            val graphTime = measureTimeMillis {
                repeat(100) {
                    BalanceCalculatorGraph.calculateSettlements(balances, people)
                }
            }
            graphTimes.add(graphTime)
        }

        // Times should generally increase with group size
        assertTrue("Greedy time should increase with size",
            greedyTimes.last() >= greedyTimes.first())
        assertTrue("Graph time should increase with size",
            graphTimes.last() >= graphTimes.first())
    }

    @Test
    fun `both algorithms handle edge case of all balanced`() {
        // Arrange - Everyone has zero balance
        val balances = mapOf(
            1L to 0.0,
            2L to 0.0,
            3L to 0.0
        )
        val people = mapOf(
            1L to "Alice",
            2L to "Bob",
            3L to "Charlie"
        )

        // Act
        val greedyResult = BalanceCalculator.calculateSettlements(balances, people)
        val graphResult = BalanceCalculatorGraph.calculateSettlements(balances, people)

        // Assert - Should produce no settlements
        assertEquals(0, greedyResult.size)
        assertEquals(0, graphResult.size)
    }

    @Test
    fun `both algorithms handle one person owes everyone`() {
        // Arrange
        val balances = mapOf(
            1L to 100.0,
            2L to 100.0,
            3L to 100.0,
            4L to -300.0  // One person owes everyone
        )
        val people = mapOf(
            1L to "Alice",
            2L to "Bob",
            3L to "Charlie",
            4L to "David"
        )

        // Act
        val greedyResult = BalanceCalculator.calculateSettlements(balances, people)
        val graphResult = BalanceCalculatorGraph.calculateSettlements(balances, people)

        // Assert
        assertEquals(3, greedyResult.size)  // Should have 3 transactions
        assertEquals(3, graphResult.size)

        // All transactions should be from person 4
        assertTrue(greedyResult.all { it.fromPersonId == 4L })
        assertTrue(graphResult.all { it.fromPersonId == 4L })
    }

    @Test
    fun `comprehensive test runner produces valid results`() {
        // Act
        val results = SettlementPerformanceTester.runComprehensiveTests()

        // Assert
        assertTrue("Should have results", results.isNotEmpty())

        // Check that we have results for different group sizes
        val groupSizes = results.map { it.groupSize }.distinct()
        assertTrue("Should test multiple group sizes", groupSizes.size >= 3)

        // Check that both algorithms were tested
        val algorithms = results.map { it.algorithmName }.distinct()
        assertTrue("Should test both algorithms", algorithms.size >= 2)

        // All results should have valid data
        results.forEach { result ->
            assertTrue("Execution time should be positive", result.executionTimeMs >= 0)
            assertTrue("Memory should be non-negative", result.memoryUsedBytes >= 0)
            assertTrue("Transactions should be non-negative", result.numberOfTransactions >= 0)
        }
    }

    @Test
    fun `CSV export format is correct`() {
        // Arrange
        val mockResults = listOf(
            SettlementPerformanceTester.PerformanceResult(
                algorithmName = "Test Algorithm",
                groupSize = 5,
                executionTimeMs = 10,
                memoryUsedBytes = 1024,
                numberOfTransactions = 3,
                iterations = 100
            )
        )

        // Act
        val csv = SettlementPerformanceTester.formatResultsAsCSV(mockResults)

        // Assert
        assertTrue("Should have header", csv.contains("Algorithm,Group Size"))
        assertTrue("Should have data", csv.contains("Test Algorithm,5,10,1024,3,100"))
    }
}