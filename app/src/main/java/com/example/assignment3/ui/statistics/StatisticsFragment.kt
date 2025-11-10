package com.example.assignment3.ui.statistics

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.assignment3.databinding.FragmentStatisticsBinding
import com.example.assignment3.utils.Currency
import com.example.assignment3.viewmodel.TripViewModel
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import com.github.mikephil.charting.utils.ColorTemplate

class StatisticsFragment : Fragment() {

    private var _binding: FragmentStatisticsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TripViewModel by viewModels()

    private var tripId: Long = -1

    companion object {
        private const val ARG_TRIP_ID = "arg_trip_id"

        fun newInstance(tripId: Long): StatisticsFragment {
            val fragment = StatisticsFragment()
            val args = Bundle()
            args.putLong(ARG_TRIP_ID, tripId)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tripId = arguments?.getLong(ARG_TRIP_ID) ?: -1
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatisticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupCharts()
        loadStatistics()
    }

    private fun setupCharts() {
        setupPieChart(binding.pieChartCategories)
        setupBarChart(binding.barChartSpenders)
    }

    private fun setupPieChart(chart: PieChart) {
        chart.apply {
            setUsePercentValues(true)
            description.isEnabled = false
            setExtraOffsets(5f, 10f, 5f, 5f)
            dragDecelerationFrictionCoef = 0.95f
            isDrawHoleEnabled = true
            setHoleColor(Color.WHITE)
            setTransparentCircleColor(Color.WHITE)
            setTransparentCircleAlpha(110)
            holeRadius = 58f
            transparentCircleRadius = 61f
            setDrawCenterText(true)
            centerText = "Categories"
            rotationAngle = 0f
            isRotationEnabled = true
            isHighlightPerTapEnabled = true
            animateY(1400, Easing.EaseInOutQuad)

            legend.apply {
                verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
                horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                orientation = Legend.LegendOrientation.HORIZONTAL
                setDrawInside(false)
                xEntrySpace = 7f
                yEntrySpace = 0f
                yOffset = 10f
            }

            setEntryLabelColor(Color.BLACK)
            setEntryLabelTextSize(12f)

            setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                override fun onValueSelected(e: Entry?, h: Highlight?) {
                    (e as? PieEntry)?.let { centerText = it.label }
                }
                override fun onNothingSelected() { centerText = "Categories" }
            })
        }
    }

    private fun setupBarChart(chart: BarChart) {
        chart.apply {
            description.isEnabled = false
            setMaxVisibleValueCount(60)
            setPinchZoom(false)
            setDrawBarShadow(false)
            setDrawGridBackground(false)
            animateY(1400, Easing.EaseInOutQuad)

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                labelCount = 7
            }
            axisLeft.apply {
                setDrawGridLines(false)
                axisMinimum = 0f
            }
            axisRight.isEnabled = false

            legend.apply {
                verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
                horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                orientation = Legend.LegendOrientation.HORIZONTAL
                setDrawInside(false)
                form = Legend.LegendForm.SQUARE
                formSize = 9f
                textSize = 11f
                xEntrySpace = 4f
            }
        }
    }

    private fun loadStatistics() {
        viewModel.getTripById(tripId).observe(viewLifecycleOwner) { trip ->
            trip?.let {
                val currency = Currency.fromCode(it.currency)
                viewModel.getExpensesWithPayerByTrip(tripId).observe(viewLifecycleOwner) { expenses ->
                    if (expenses.isEmpty()) {
                        showEmptyState(currency)
                    } else {
                        hideEmptyState()
                        calculateAndDisplayStatistics(expenses, currency)
                    }
                }
            }
        }
    }

    private fun calculateAndDisplayStatistics(
        expenses: List<com.example.assignment3.data.entity.ExpenseWithPayer>,
        currency: Currency
    ) {
        // Total spent
        val totalSpent = expenses.sumOf { it.expense.amount }
        binding.textTotalSpent.text = currency.formatSimple(totalSpent)

        // Average per person
        viewModel.getPeopleByTrip(tripId).observe(viewLifecycleOwner) { people ->
            binding.textAverage.text = if (people.isNotEmpty())
                currency.formatSimple(totalSpent / people.size)
            else
                currency.formatSimple(0.0)

            // bar chart by person
            createSpenderBarChart(expenses, people.map { it.name })
        }

        // Pie chart by category
        val categoryBreakdown = expenses
            .groupBy { it.expense.category }
            .mapValues { entry -> entry.value.sumOf { it.expense.amount } }
            .toList()
            .sortedByDescending { it.second }

        createCategoryPieChart(categoryBreakdown as List<Pair<String, Double>>)
    }

    private fun createCategoryPieChart(categories: List<Pair<String, Double>>) {
        val entries = ArrayList<PieEntry>()
        categories.forEach { (category, amount) -> entries.add(PieEntry(amount.toFloat(), category)) }

        val dataSet = PieDataSet(entries, "").apply {
            sliceSpace = 3f
            selectionShift = 5f
            colors = arrayListOf(
                Color.parseColor("#FF6B6B"),
                Color.parseColor("#4ECDC4"),
                Color.parseColor("#45B7D1"),
                Color.parseColor("#FFA07A"),
                Color.parseColor("#98D8C8"),
                Color.parseColor("#F7DC6F"),
                Color.parseColor("#BB8FCE"),
                Color.parseColor("#85C1E2")
            )
            valueTextSize = 12f
            valueTextColor = Color.WHITE
        }

        val data = PieData(dataSet).apply {
            setValueFormatter(PercentFormatter(binding.pieChartCategories))
            setValueTextSize(11f)
            setValueTextColor(Color.WHITE)
            setDrawValues(true)
        }

        binding.pieChartCategories.apply {
            this.data = data
            setDrawEntryLabels(false)
            highlightValues(null)
            invalidate()
        }
    }

    private fun createSpenderBarChart(
        expenses: List<com.example.assignment3.data.entity.ExpenseWithPayer>,
        peopleNames: List<String>
    ) {
        val spenderData = expenses
            .groupBy { it.payer.personId }
            .mapValues { entry ->
                Pair(entry.value.first().payer.name, entry.value.sumOf { it.expense.amount }.toFloat())
            }
            .values
            .sortedByDescending { it.second }

        val entries = ArrayList<BarEntry>()
        val labels = ArrayList<String>()
        spenderData.forEachIndexed { index, (name, amount) ->
            entries.add(BarEntry(index.toFloat(), amount))
            labels.add(name)
        }

        val dataSet = BarDataSet(entries, "Amount Spent").apply {
            colors = ColorTemplate.MATERIAL_COLORS.toList()
            valueTextSize = 12f
            valueTextColor = Color.BLACK
        }

        val data = BarData(dataSet).apply { barWidth = 0.9f }

        binding.barChartSpenders.apply {
            this.data = data
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.labelCount = labels.size
            invalidate()
        }
    }

    private fun showEmptyState(currency: Currency) {
        binding.layoutEmpty.visibility = View.VISIBLE
        binding.textTotalSpent.text = currency.formatSimple(0.0)
        binding.textAverage.text = currency.formatSimple(0.0)
    }

    private fun hideEmptyState() {
        binding.layoutEmpty.visibility = View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
