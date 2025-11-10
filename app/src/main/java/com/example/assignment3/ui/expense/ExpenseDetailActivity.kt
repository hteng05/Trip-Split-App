package com.example.assignment3.ui.expense

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.assignment3.R
import com.example.assignment3.adapter.SplitDetailAdapter
import com.example.assignment3.data.entity.Expense
import com.example.assignment3.databinding.ActivityExpenseDetailBinding
import com.example.assignment3.utils.Currency
import com.example.assignment3.utils.DateUtils
import com.example.assignment3.utils.ExpenseCategory
import com.example.assignment3.viewmodel.TripViewModel

/**
 * Activity for viewing expense details
 */
class ExpenseDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExpenseDetailBinding
    private val viewModel: TripViewModel by viewModels()

    private var expenseId: Long = -1
    private lateinit var adapter: SplitDetailAdapter

    // Store the expense for deletion
    private var currentExpense: Expense? = null

    companion object {
        const val EXTRA_EXPENSE_ID = "extra_expense_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExpenseDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        expenseId = intent.getLongExtra(EXTRA_EXPENSE_ID, -1)
        if (expenseId == -1L) {
            finish()
            return
        }

        setupToolbar()
        setupRecyclerView()
        setupButtons()
        loadExpenseDetail()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        adapter = SplitDetailAdapter()
        binding.recyclerSplits.adapter = adapter
        binding.recyclerSplits.layoutManager = LinearLayoutManager(this)
    }

    private fun setupButtons() {
        binding.btnEdit.setOnClickListener {
            navigateToEditExpense()
        }

        binding.btnDelete.setOnClickListener {
            showDeleteConfirmation()
        }
    }

    private fun navigateToEditExpense() {
        val intent = Intent(this, AddEditExpenseActivity::class.java)
        intent.putExtra(AddEditExpenseActivity.EXTRA_EXPENSE_ID, expenseId)
        startActivity(intent)
        // Finish this activity so when user saves/cancels, they go back to the list
        finish()
    }

    private fun loadExpenseDetail() {
        viewModel.getExpenseWithSplits(expenseId).observe(this) { expenseWithSplits ->
            expenseWithSplits?.let {
                val expense = it.expense
                val payer = it.payer
                val splits = it.splits

                // Set title
                binding.textTitle.text = expense.title

                // Set category
                val category = ExpenseCategory.fromDisplayName(expense.category)
                binding.textCategory.text = category.displayName
                binding.textCategory.setBackgroundColor(category.getColor())

                // Set amount
                // Get currency from trip
                viewModel.getTripById(expense.tripId).observe(this) { trip ->
                    trip?.let { t ->
                        val currency = Currency.fromCode(t.currency)
                        binding.textAmount.text = currency.formatSimple(expense.amount)
                    }
                }

                // Set date
                binding.textDate.text = DateUtils.formatDate(expense.date)

                // Set paid by
                binding.textPaidBy.text = payer.name

                // Set receipt
                if (expense.receiptUri != null && expense.receiptUri.isNotEmpty()) {
                    binding.cardReceipt.visibility = View.VISIBLE
                    binding.textNoReceipt.visibility = View.GONE

                    // Load image using Glide
                    Glide.with(this)
                        .load(Uri.parse(expense.receiptUri))
                        .centerCrop()
                        .placeholder(R.drawable.ic_image)
                        .error(R.drawable.ic_image)
                        .into(binding.imageReceipt)

                    // Make image clickable to view full size
                    binding.imageReceipt.setOnClickListener {
                        showFullSizeImage(Uri.parse(expense.receiptUri))
                    }
                } else {
                    binding.cardReceipt.visibility = View.GONE
                    binding.textNoReceipt.visibility = View.VISIBLE
                }

                // Load splits with person names
                viewModel.getPeopleByTrip(expense.tripId).observe(this) { people ->
                    val peopleMap = people.associate { person -> person.personId to person.name }
                    val splitDetails = splits.map { split ->
                        Pair(peopleMap[split.personId] ?: "Unknown", split.splitAmount)
                    }
                    adapter.submitList(splitDetails)
                }
            }
        }
    }

    private fun showFullSizeImage(uri: Uri) {
        // Create a dialog to show full-size image
        val dialog = AlertDialog.Builder(this)
            .setView(R.layout.dialog_full_image)
            .create()

        dialog.show()

        val imageView = dialog.findViewById<android.widget.ImageView>(R.id.image_full)
        imageView?.let {
            Glide.with(this)
                .load(uri)
                .into(it)

            it.setOnClickListener {
                dialog.dismiss()
            }
        }
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_expense)
            .setMessage(R.string.delete_expense_confirm)
            .setPositiveButton(R.string.yes) { _, _ ->
                deleteExpense()
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun deleteExpense() {
        // Observe the expense to get current value, then delete
        viewModel.getExpenseWithSplits(expenseId).observe(this) { expenseWithSplits ->
            expenseWithSplits?.let {
                // Remove observer immediately to prevent multiple calls
                viewModel.getExpenseWithSplits(expenseId).removeObservers(this)

                // Delete the expense
                viewModel.deleteExpense(it.expense) {
                    Toast.makeText(
                        this,
                        R.string.expense_deleted,
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
        }
    }
}
