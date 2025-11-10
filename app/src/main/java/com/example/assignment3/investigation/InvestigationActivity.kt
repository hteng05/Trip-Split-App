package com.example.assignment3.investigation

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.assignment3.databinding.ActivityInvestigationBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Investigation Activity for Algorithm Performance Testing
 * Assignment 3 - Comparing Greedy vs Graph-based Settlement Algorithms
 */
class InvestigationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInvestigationBinding
    private var testResults: List<SettlementPerformanceTester.PerformanceResult> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInvestigationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupButtons()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Algorithm Performance Investigation"
            setDisplayHomeAsUpEnabled(true)
        }
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupButtons() {
        binding.btnRunTests.setOnClickListener {
            runTests()
        }

        binding.btnExportCsv.setOnClickListener {
            exportResults()
        }

        binding.btnQuickTest.setOnClickListener {
            runQuickTest()
        }
    }

    private fun runTests() {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnRunTests.isEnabled = false
        binding.textResults.text = "Running comprehensive tests...\nThis may take a few seconds."

        lifecycleScope.launch {
            val results = withContext(Dispatchers.Default) {
                SettlementPerformanceTester.runComprehensiveTests()
            }

            testResults = results
            val report = SettlementPerformanceTester.formatResultsAsReport(results)

            binding.progressBar.visibility = View.GONE
            binding.btnRunTests.isEnabled = true
            binding.btnExportCsv.isEnabled = true
            binding.textResults.text = report
            binding.scrollView.post {
                binding.scrollView.scrollTo(0, 0)
            }
        }
    }

    private fun runQuickTest() {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnQuickTest.isEnabled = false

        lifecycleScope.launch {
            val result = withContext(Dispatchers.Default) {
                SettlementPerformanceTester.runQuickTest()
            }

            binding.progressBar.visibility = View.GONE
            binding.btnQuickTest.isEnabled = true
            binding.textResults.text = result
        }
    }

    private fun exportResults() {
        if (testResults.isEmpty()) {
            binding.textResults.text = "No results to export. Please run tests first."
            return
        }

        lifecycleScope.launch {
            val csv = withContext(Dispatchers.Default) {
                SettlementPerformanceTester.formatResultsAsCSV(testResults)
            }

            // Save to file
            val fileName = "settlement_performance_${System.currentTimeMillis()}.csv"
            try {
                val file = java.io.File(getExternalFilesDir(null), fileName)
                file.writeText(csv)

                binding.textResults.text = """
                    Results exported successfully!
                    
                    File: $fileName
                    Location: ${file.absolutePath}
                    
                    You can now open this file in Excel or Google Sheets for analysis.
                    
                    ${SettlementPerformanceTester.formatResultsAsReport(testResults)}
                """.trimIndent()
            } catch (e: Exception) {
                binding.textResults.text = "Error exporting: ${e.message}"
            }
        }
    }
}
