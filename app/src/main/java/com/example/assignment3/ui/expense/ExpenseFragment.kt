package com.example.assignment3.ui.expense

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.assignment3.R
import com.example.assignment3.adapter.ExpenseAdapter
import com.example.assignment3.data.entity.ExpenseWithPayer
import com.example.assignment3.databinding.DialogFilterExpensesBinding
import com.example.assignment3.databinding.FragmentExpensesBinding
import com.example.assignment3.utils.Currency
import com.example.assignment3.utils.DateUtils
import com.example.assignment3.utils.ExpenseCategory
import com.example.assignment3.utils.ExpenseFilter
import com.example.assignment3.viewmodel.TripViewModel
import com.google.android.material.chip.Chip

class ExpensesFragment : Fragment() {

    private var _binding: FragmentExpensesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TripViewModel by viewModels()
    private lateinit var adapter: ExpenseAdapter

    private var tripId: Long = -1
    private var allExpenses: List<ExpenseWithPayer> = emptyList()
    private var currentFilter = ExpenseFilter()
    private var searchQuery: String = ""

    companion object {
        private const val ARG_TRIP_ID = "arg_trip_id"

        fun newInstance(tripId: Long): ExpensesFragment {
            val fragment = ExpensesFragment()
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
        _binding = FragmentExpensesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupFab()
        setupSearch()
        setupFilter()
        observeExpenses()
        observeTrip()
    }

    private fun setupRecyclerView() {
        adapter = ExpenseAdapter { expenseWithPayer ->
            val intent = Intent(requireContext(), ExpenseDetailActivity::class.java)
            intent.putExtra(ExpenseDetailActivity.EXTRA_EXPENSE_ID, expenseWithPayer.expense.expenseId)
            startActivity(intent)
        }

        binding.recyclerExpenses.adapter = adapter
        binding.recyclerExpenses.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun setupFab() {
        binding.fabAddExpense.setOnClickListener {
            navigateToAddExpense()
        }

        binding.btnAddFirstExpense.setOnClickListener {
            navigateToAddExpense()
        }
    }

    private fun setupSearch() {
        binding.editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s.toString().trim()
                applyFiltersAndSearch()
            }
        })
    }

    private fun setupFilter() {
        binding.btnFilter.setOnClickListener {
            showFilterDialog()
        }
    }

    private fun navigateToAddExpense() {
        val intent = Intent(requireContext(), AddEditExpenseActivity::class.java)
        intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, tripId)
        startActivity(intent)
    }

    private fun observeExpenses() {
        viewModel.getExpensesWithPayerByTrip(tripId).observe(viewLifecycleOwner) { expenses ->
            allExpenses = expenses

            if (expenses.isEmpty()) {
                // No expenses - hide everything except empty state
                binding.layoutSearchFilter.visibility = View.GONE
                binding.circularProgress.visibility = View.GONE
                binding.recyclerExpenses.visibility = View.GONE
                binding.layoutEmpty.visibility = View.VISIBLE
                binding.layoutNoResults.visibility = View.GONE
                binding.fabAddExpense.visibility = View.GONE
            } else {
                // Has expenses - show search/filter, circular progress, and list
                binding.layoutSearchFilter.visibility = View.VISIBLE
                binding.circularProgress.visibility = View.VISIBLE
                binding.layoutEmpty.visibility = View.GONE
                binding.fabAddExpense.visibility = View.VISIBLE

                applyFiltersAndSearch()
            }
        }
    }

    private fun applyFiltersAndSearch() {
        var filteredExpenses = allExpenses

        // Apply category filter
        if (currentFilter.categories.isNotEmpty()) {
            filteredExpenses = filteredExpenses.filter {
                currentFilter.categories.contains(it.expense.category)
            }
        }

        // Apply payer filter
        if (currentFilter.payers.isNotEmpty()) {
            filteredExpenses = filteredExpenses.filter {
                currentFilter.payers.contains(it.expense.paidByPersonId)
            }
        }

        // Apply amount range filter
        if (currentFilter.minAmount != null) {
            filteredExpenses = filteredExpenses.filter {
                it.expense.amount >= currentFilter.minAmount!!
            }
        }
        if (currentFilter.maxAmount != null) {
            filteredExpenses = filteredExpenses.filter {
                it.expense.amount <= currentFilter.maxAmount!!
            }
        }

        // Apply search query
        if (searchQuery.isNotEmpty()) {
            filteredExpenses = filteredExpenses.filter {
                it.expense.title.contains(searchQuery, ignoreCase = true) ||
                        it.expense.category?.contains(searchQuery, ignoreCase = true) == true ||
                        it.payer.name.contains(searchQuery, ignoreCase = true)
            }
        }

        // Show results
        if (filteredExpenses.isEmpty()) {
            binding.recyclerExpenses.visibility = View.GONE
            binding.layoutNoResults.visibility = View.VISIBLE
        } else {
            binding.recyclerExpenses.visibility = View.VISIBLE
            binding.layoutNoResults.visibility = View.GONE

            val itemsWithHeaders = createExpenseListWithHeaders(filteredExpenses)
            adapter.submitList(itemsWithHeaders)
        }

        updateFilterChips()
    }

    private fun createExpenseListWithHeaders(expenses: List<ExpenseWithPayer>): List<ExpenseListItem> {
        val items = mutableListOf<ExpenseListItem>()

        val groupedByDate = expenses.groupBy { expense ->
            DateUtils.getDateKey(expense.expense.date)
        }.toSortedMap(reverseOrder())

        groupedByDate.forEach { (dateKey, expensesForDate) ->
            val dateString = DateUtils.getRelativeDateForGrouping(dateKey)
            items.add(ExpenseListItem.DateHeader(dateString, dateKey))

            expensesForDate.forEach { expense ->
                items.add(ExpenseListItem.ExpenseItem(expense))
            }
        }

        return items
    }

    private fun showFilterDialog() {
        val dialogBinding = DialogFilterExpensesBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .create()

        // Setup category chips
        ExpenseCategory.values().forEach { category ->
            val chip = Chip(requireContext())
            chip.text = category.displayName
            chip.isCheckable = true
            chip.isChecked = currentFilter.categories.contains(category.displayName)
            dialogBinding.chipGroupCategories.addView(chip)
        }

        // Setup payer chips
        viewModel.getPeopleByTrip(tripId).observe(viewLifecycleOwner) { people ->
            dialogBinding.chipGroupPayers.removeAllViews()
            people.forEach { person ->
                val chip = Chip(requireContext())
                chip.text = person.name
                chip.isCheckable = true
                chip.isChecked = currentFilter.payers.contains(person.personId)
                chip.tag = person.personId
                dialogBinding.chipGroupPayers.addView(chip)
            }
        }

        // Set current amount range
        currentFilter.minAmount?.let {
            dialogBinding.editMinAmount.setText(it.toString())
        }
        currentFilter.maxAmount?.let {
            dialogBinding.editMaxAmount.setText(it.toString())
        }

        // Clear button
        dialogBinding.btnClear.setOnClickListener {
            currentFilter = ExpenseFilter()
            applyFiltersAndSearch()
            dialog.dismiss()
            Toast.makeText(
                requireContext(),
                R.string.filters_cleared,
                Toast.LENGTH_SHORT
            ).show()
        }

        // Apply button
        dialogBinding.btnApply.setOnClickListener {
            // Get selected categories
            val selectedCategories = mutableSetOf<String>()
            for (i in 0 until dialogBinding.chipGroupCategories.childCount) {
                val chip = dialogBinding.chipGroupCategories.getChildAt(i) as Chip
                if (chip.isChecked) {
                    selectedCategories.add(chip.text.toString())
                }
            }

            // Get selected payers
            val selectedPayers = mutableSetOf<Long>()
            for (i in 0 until dialogBinding.chipGroupPayers.childCount) {
                val chip = dialogBinding.chipGroupPayers.getChildAt(i) as Chip
                if (chip.isChecked) {
                    selectedPayers.add(chip.tag as Long)
                }
            }

            // Get amount range
            val minAmount = dialogBinding.editMinAmount.text.toString().toDoubleOrNull()
            val maxAmount = dialogBinding.editMaxAmount.text.toString().toDoubleOrNull()

            currentFilter = ExpenseFilter(
                categories = selectedCategories,
                payers = selectedPayers,
                minAmount = minAmount,
                maxAmount = maxAmount
            )

            applyFiltersAndSearch()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateFilterChips() {
        binding.chipGroupFilters.removeAllViews()

        if (currentFilter.isActive()) {
            binding.chipGroupFilters.visibility = View.VISIBLE

            // Add category chips
            currentFilter.categories.forEach { category ->
                addFilterChip(category) {
                    currentFilter = currentFilter.copy(
                        categories = currentFilter.categories - category
                    )
                    applyFiltersAndSearch()
                }
            }

            // Add payer chips
            viewModel.getPeopleByTrip(tripId).observe(viewLifecycleOwner) { people ->
                currentFilter.payers.forEach { payerId ->
                    val personName = people.find { it.personId == payerId }?.name ?: "Unknown"
                    addFilterChip("Paid by $personName") {
                        currentFilter = currentFilter.copy(
                            payers = currentFilter.payers - payerId
                        )
                        applyFiltersAndSearch()
                    }
                }
            }

            // Add amount range chip
            if (currentFilter.minAmount != null || currentFilter.maxAmount != null) {
                val rangeText = when {
                    currentFilter.minAmount != null && currentFilter.maxAmount != null ->
                        "₫${currentFilter.minAmount!!.toInt()} - ₫${currentFilter.maxAmount!!.toInt()}"
                    currentFilter.minAmount != null ->
                        "Min: ₫${currentFilter.minAmount!!.toInt()}"
                    else ->
                        "Max: ₫${currentFilter.maxAmount!!.toInt()}"
                }
                addFilterChip(rangeText) {
                    currentFilter = currentFilter.copy(minAmount = null, maxAmount = null)
                    applyFiltersAndSearch()
                }
            }
        } else {
            binding.chipGroupFilters.visibility = View.GONE
        }
    }

    private fun addFilterChip(text: String, onClose: () -> Unit) {
        val chip = Chip(requireContext())
        chip.text = text
        chip.isCloseIconVisible = true
        chip.setOnCloseIconClickListener {
            onClose()
        }
        binding.chipGroupFilters.addView(chip)
    }

    private fun observeTrip() {
        viewModel.getTripById(tripId).observe(viewLifecycleOwner) { trip ->
            trip?.let {
                val currency = Currency.fromCode(it.currency)

                viewModel.getTotalExpensesForTrip(tripId).observe(viewLifecycleOwner) { total ->
                    val totalExpenses = total ?: 0.0

                    viewModel.getPeopleByTrip(tripId).observe(viewLifecycleOwner) { people ->
                        val currentUser = people.find { person -> person.isCurrentUser }

                        if (currentUser != null) {
                            viewModel.getExpensesWithPayerByTrip(tripId).observe(viewLifecycleOwner) { expenses ->
                                val myExpenses = expenses
                                    .filter { it.payer.personId == currentUser.personId }
                                    .sumOf { it.expense.amount }

                                binding.circularProgress.setLabel("You've paid")
                                binding.circularProgress.setProgress(
                                    myExpenses,
                                    totalExpenses,
                                    currency.symbol
                                )

                                val percentage = if (totalExpenses > 0) myExpenses / totalExpenses else 0.0
                                val color = when {
                                    percentage < 0.3 -> Color.parseColor("#4CAF50")
                                    percentage < 0.6 -> Color.parseColor("#FF9800")
                                    else -> Color.parseColor("#F44336")
                                }
                                binding.circularProgress.setProgressColor(color)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}