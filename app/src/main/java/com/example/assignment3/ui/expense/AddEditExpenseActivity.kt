package com.example.assignment3.ui.expense

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.example.assignment3.R
import com.example.assignment3.data.entity.Expense
import com.example.assignment3.data.entity.ExpenseSplit
import com.example.assignment3.data.entity.Person
import com.example.assignment3.databinding.ActivityAddEditExpenseBinding
import com.example.assignment3.databinding.ItemSplitParticipantBinding
import com.example.assignment3.utils.DateUtils
import com.example.assignment3.utils.ExpenseCategory
import com.example.assignment3.viewmodel.TripViewModel
import java.io.File
import java.util.*

class AddEditExpenseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditExpenseBinding
    private val viewModel: TripViewModel by viewModels()

    private var tripId: Long = -1
    private var editingExpenseId: Long? = null // null = create mode, non-null = edit mode
    private var selectedDate: Long = System.currentTimeMillis()
    private var selectedPayerId: Long = -1
    private var selectedCategory: String = ExpenseCategory.OTHER.displayName
    private var receiptUri: Uri? = null
    private var tempPhotoFile: File? = null

    private val people = mutableListOf<Person>()
    private val participantBindings = mutableListOf<ParticipantViewHolder>()

    private var isUpdatingFromCode = false // Flag to prevent infinite loops
    private var isLoadingComplete = false // Track if data loading is complete for edit mode

    // Data class to hold participant view information
    data class ParticipantViewHolder(
        val binding: ItemSplitParticipantBinding,
        val person: Person,
        var customAmount: Double = 0.0,
        var wasManuallyEdited: Boolean = false
    )

    companion object {
        const val EXTRA_TRIP_ID = "extra_trip_id"
        const val EXTRA_EXPENSE_ID = "extra_expense_id"
    }

    // Camera/Gallery launchers
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoFile != null) {
            receiptUri = Uri.fromFile(tempPhotoFile)
            displayReceipt()
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            receiptUri = it
            displayReceipt()
        }
    }

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            openCamera()
        } else {
            Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tripId = intent.getLongExtra(EXTRA_TRIP_ID, -1)
        editingExpenseId = intent.getLongExtra(EXTRA_EXPENSE_ID, -1L).takeIf { it > 0 }

        if (tripId == -1L && editingExpenseId == null) {
            finish()
            return
        }

        setupToolbar()
        setupDatePicker()
        setupCategorySpinner()
        setupSplitMethodRadio()
        setupReceiptButtons()
        setupSaveButton()
        setupAmountWatcher()

        // Check if this is EDIT mode
        if (editingExpenseId != null) {
            enterEditMode(editingExpenseId!!)
        } else {
            supportActionBar?.title = getString(R.string.add_expense)
            isLoadingComplete = true
            loadPeople()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupDatePicker() {
        binding.textDate.text = DateUtils.formatDate(selectedDate)
        binding.layoutDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = selectedDate

            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    selectedDate = calendar.timeInMillis
                    binding.textDate.text = DateUtils.formatDate(selectedDate)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun setupCategorySpinner() {
        val categories = ExpenseCategory.getAllDisplayNames()
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerCategory.adapter = adapter

        binding.spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedCategory = categories[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupSplitMethodRadio() {
        binding.radioGroupSplitMethod.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radio_equal -> {
                    switchToEqualSplit()
                }
                R.id.radio_custom -> {
                    switchToCustomSplit()
                }
            }
        }
    }

    private fun setupAmountWatcher() {
        binding.editAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdatingFromCode) {
                    calculateSplits()
                }
            }
        })
    }

    private fun setupReceiptButtons() {
        binding.btnTakePhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                openCamera()
            } else {
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        binding.btnChoosePhoto.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.btnRemovePhoto.setOnClickListener {
            receiptUri = null
            binding.imageReceipt.visibility = View.GONE
            binding.btnRemovePhoto.visibility = View.GONE
            binding.layoutReceiptButtons.visibility = View.VISIBLE
        }
    }

    private fun openCamera() {
        tempPhotoFile = File(
            getExternalFilesDir(null),
            "receipt_${System.currentTimeMillis()}.jpg"
        )
        val photoUri = FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            tempPhotoFile!!
        )
        takePictureLauncher.launch(photoUri)
    }

    private fun displayReceipt() {
        binding.imageReceipt.visibility = View.VISIBLE
        binding.btnRemovePhoto.visibility = View.VISIBLE
        binding.layoutReceiptButtons.visibility = View.GONE

        Glide.with(this)
            .load(receiptUri)
            .centerCrop()
            .into(binding.imageReceipt)
    }

    private fun setupSaveButton() {
        binding.btnSave.setOnClickListener {
            saveExpense()
        }
    }

    // ---------------- EDIT MODE ----------------

    private fun enterEditMode(expenseId: Long) {
        supportActionBar?.title = getString(R.string.edit_expense)

        // Load expense with splits - observe ONCE
        viewModel.getExpenseWithSplits(expenseId).observe(this) { expenseWithSplits ->
            if (expenseWithSplits == null || isLoadingComplete) return@observe

            val expense = expenseWithSplits.expense
            val splits = expenseWithSplits.splits

            // Set tripId from expense
            tripId = expense.tripId

            // Fill fields
            isUpdatingFromCode = true
            binding.editTitle.setText(expense.title)
            binding.editAmount.setText(expense.amount.toString())
            isUpdatingFromCode = false

            selectedDate = expense.date
            binding.textDate.text = DateUtils.formatDate(selectedDate)

            // Set category
            val categoryIndex = ExpenseCategory.values().indexOfFirst {
                it.displayName == expense.category
            }
            if (categoryIndex >= 0) {
                binding.spinnerCategory.setSelection(categoryIndex)
            }

            // Set receipt if exists
            if (!expense.receiptUri.isNullOrEmpty()) {
                receiptUri = Uri.parse(expense.receiptUri)
                displayReceipt()
            }

            // Load people and set splits
            viewModel.getPeopleByTrip(tripId).observe(this) { peopleList ->
                if (peopleList.isEmpty() || isLoadingComplete) return@observe

                people.clear()
                people.addAll(peopleList)

                // Setup payer spinner
                setupPayerSpinner()

                // Set selected payer
                val payerIndex = people.indexOfFirst { it.personId == expense.paidByPersonId }
                if (payerIndex >= 0) {
                    binding.spinnerPaidBy.setSelection(payerIndex)
                    selectedPayerId = expense.paidByPersonId
                }

                // Setup participant checkboxes with split amounts
                setupParticipantCheckboxesForEdit(splits)

                // Determine if it was equal split or custom
                val totalAmount = expense.amount
                val participantCount = splits.size
                val equalAmount = totalAmount / participantCount
                val isEqualSplit = splits.all {
                    Math.abs(it.splitAmount - equalAmount) < 0.02
                }

                if (isEqualSplit) {
                    binding.radioEqual.isChecked = true
                } else {
                    binding.radioCustom.isChecked = true
                }

                isLoadingComplete = true
            }
        }
    }

    private fun setupParticipantCheckboxesForEdit(splits: List<ExpenseSplit>) {
        binding.containerParticipants.removeAllViews()
        participantBindings.clear()

        people.forEach { person ->
            val itemBinding = ItemSplitParticipantBinding.inflate(
                layoutInflater,
                binding.containerParticipants,
                false
            )

            // Find this person's split amount
            val personSplit = splits.find { it.personId == person.personId }
            val splitAmount = personSplit?.splitAmount ?: 0.0
            val isChecked = personSplit != null

            val viewHolder = ParticipantViewHolder(
                itemBinding,
                person,
                customAmount = splitAmount,
                wasManuallyEdited = splitAmount > 0
            )
            participantBindings.add(viewHolder)

            itemBinding.checkboxParticipant.text = person.name
            itemBinding.checkboxParticipant.isChecked = isChecked

            // Set initial amount in custom field
            if (splitAmount > 0) {
                isUpdatingFromCode = true
                val formattedAmount = if (splitAmount % 1 == 0.0) {
                    String.format("%.0f", splitAmount)
                } else {
                    String.format("%.2f", splitAmount)
                }
                itemBinding.editCustomAmount.setText(formattedAmount)
                isUpdatingFromCode = false
            }

            // Checkbox listener
            itemBinding.checkboxParticipant.setOnCheckedChangeListener { _, _ ->
                calculateSplits()
            }

            // Custom amount listener
            itemBinding.editCustomAmount.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (!isUpdatingFromCode) {
                        val amount = s.toString().toDoubleOrNull() ?: 0.0
                        viewHolder.customAmount = amount
                        viewHolder.wasManuallyEdited = true
                        onCustomAmountChanged(viewHolder)
                    }
                }
            })

            binding.containerParticipants.addView(itemBinding.root)
        }

        calculateSplits()
    }

    // ---------------- CREATE MODE ----------------

    private fun loadPeople() {
        viewModel.getPeopleByTrip(tripId).observe(this) { peopleList ->
            people.clear()
            people.addAll(peopleList)
            setupPayerSpinner()
            setupParticipantCheckboxes()
        }
    }

    private fun setupPayerSpinner() {
        val names = people.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerPaidBy.adapter = adapter

        val currentUserIndex = people.indexOfFirst { it.isCurrentUser }
        if (currentUserIndex != -1 && selectedPayerId == -1L) {
            binding.spinnerPaidBy.setSelection(currentUserIndex)
            selectedPayerId = people[currentUserIndex].personId
        }

        binding.spinnerPaidBy.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedPayerId = people[position].personId
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupParticipantCheckboxes() {
        binding.containerParticipants.removeAllViews()
        participantBindings.clear()

        people.forEach { person ->
            val itemBinding = ItemSplitParticipantBinding.inflate(
                layoutInflater,
                binding.containerParticipants,
                false
            )

            val viewHolder = ParticipantViewHolder(itemBinding, person)
            participantBindings.add(viewHolder)

            itemBinding.checkboxParticipant.text = person.name
            itemBinding.checkboxParticipant.isChecked = true

            // Checkbox listener
            itemBinding.checkboxParticipant.setOnCheckedChangeListener { _, _ ->
                calculateSplits()
            }

            // Custom amount listener
            itemBinding.editCustomAmount.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (!isUpdatingFromCode) {
                        val amount = s.toString().toDoubleOrNull() ?: 0.0
                        viewHolder.customAmount = amount
                        viewHolder.wasManuallyEdited = true
                        onCustomAmountChanged(viewHolder)
                    }
                }
            })

            binding.containerParticipants.addView(itemBinding.root)
        }

        calculateSplits()
    }

    private fun switchToEqualSplit() {
        participantBindings.forEach { holder ->
            holder.binding.textSplitAmount.visibility = View.VISIBLE
            holder.binding.textInputCustomAmount.visibility = View.GONE
        }
        calculateSplits()
    }

    private fun switchToCustomSplit() {
        participantBindings.forEach { holder ->
            holder.binding.textSplitAmount.visibility = View.GONE
            holder.binding.textInputCustomAmount.visibility = View.VISIBLE
        }
        calculateSplits()
    }

    private fun calculateSplits() {
        if (binding.radioEqual.isChecked) {
            calculateEqualSplits()
        } else {
            // Custom split - just update display
            updateCustomSplitDisplay()
        }
    }

    private fun calculateEqualSplits() {
        val totalAmountStr = binding.editAmount.text.toString()
        val totalAmount = totalAmountStr.toDoubleOrNull() ?: 0.0

        val selectedParticipants = participantBindings.filter {
            it.binding.checkboxParticipant.isChecked
        }

        if (selectedParticipants.isEmpty()) {
            participantBindings.forEach { it.binding.textSplitAmount.text = "₫0" }
            return
        }

        val splitAmount = totalAmount / selectedParticipants.size

        participantBindings.forEach { holder ->
            if (holder.binding.checkboxParticipant.isChecked) {
                // Show decimals if needed, otherwise show whole number
                val formattedAmount = if (splitAmount % 1 == 0.0) {
                    "₫${String.format("%,.0f", splitAmount)}"
                } else {
                    "₫${String.format("%,.2f", splitAmount)}"
                }
                holder.binding.textSplitAmount.text = formattedAmount
                holder.customAmount = splitAmount
            } else {
                holder.binding.textSplitAmount.text = "₫0"
                holder.customAmount = 0.0
            }
        }
    }

    private fun onCustomAmountChanged(changedHolder: ParticipantViewHolder) {
        val totalAmountStr = binding.editAmount.text.toString()
        var totalAmount = totalAmountStr.toDoubleOrNull() ?: 0.0

        // Get all checked participants
        val checkedParticipants = participantBindings.filter {
            it.binding.checkboxParticipant.isChecked
        }

        if (checkedParticipants.isEmpty()) return

        // Calculate sum of manually edited amounts
        val manuallyEditedSum = checkedParticipants
            .filter { it.wasManuallyEdited }
            .sumOf { it.customAmount }

        // Get participants that weren't manually edited
        val autoParticipants = checkedParticipants.filter { !it.wasManuallyEdited }

        if (totalAmount == 0.0) {
            // If no total amount, update total based on custom amounts
            totalAmount = checkedParticipants.sumOf { it.customAmount }
            isUpdatingFromCode = true
            // Format with decimals if needed
            val formattedTotal = if (totalAmount % 1 == 0.0) {
                String.format("%.0f", totalAmount)
            } else {
                String.format("%.2f", totalAmount)
            }
            binding.editAmount.setText(formattedTotal)
            isUpdatingFromCode = false
        } else {
            // Distribute remaining amount among auto participants
            val remainingAmount = totalAmount - manuallyEditedSum

            if (autoParticipants.isNotEmpty() && remainingAmount >= 0) {
                val splitAmount = remainingAmount / autoParticipants.size

                isUpdatingFromCode = true
                autoParticipants.forEach { holder ->
                    holder.customAmount = splitAmount
                    // Format with decimals if needed
                    val formattedAmount = if (splitAmount % 1 == 0.0) {
                        String.format("%.0f", splitAmount)
                    } else {
                        String.format("%.2f", splitAmount)
                    }
                    holder.binding.editCustomAmount.setText(formattedAmount)
                }
                isUpdatingFromCode = false
            }
        }

        updateCustomSplitDisplay()
    }

    private fun updateCustomSplitDisplay() {
        // Just ensure all values are visible
        participantBindings.forEach { holder ->
            if (!holder.wasManuallyEdited && holder.binding.checkboxParticipant.isChecked) {
                val currentText = holder.binding.editCustomAmount.text.toString()
                if (currentText.isEmpty() || currentText.toDoubleOrNull() == 0.0) {
                    // Keep it empty or zero
                }
            }
        }
    }

    private fun saveExpense() {
        // Prevent multiple saves
        if (!isLoadingComplete && editingExpenseId != null) {
            Toast.makeText(this, "Loading expense data...", Toast.LENGTH_SHORT).show()
            return
        }

        val title = binding.editTitle.text.toString().trim()
        val amountStr = binding.editAmount.text.toString().trim()

        if (title.isEmpty()) {
            binding.textInputTitle.error = getString(R.string.error_required_field)
            return
        }

        if (amountStr.isEmpty()) {
            binding.textInputAmount.error = getString(R.string.error_required_field)
            return
        }

        val amount = amountStr.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            binding.textInputAmount.error = getString(R.string.error_invalid_amount)
            return
        }

        if (selectedPayerId == -1L) {
            Toast.makeText(this, R.string.error_select_payer, Toast.LENGTH_SHORT).show()
            return
        }

        // Get selected participants and their split amounts
        val selectedParticipants = participantBindings.filter {
            it.binding.checkboxParticipant.isChecked
        }

        if (selectedParticipants.isEmpty()) {
            Toast.makeText(this, R.string.error_select_participants, Toast.LENGTH_SHORT).show()
            return
        }

        // Validate total splits equal expense amount (allow small rounding difference)
        val totalSplits = selectedParticipants.sumOf { it.customAmount }
        if (Math.abs(totalSplits - amount) > 0.02) { // Allow 0.02 difference for rounding
            val formattedTotalSplits = if (totalSplits % 1 == 0.0) {
                String.format("%,.0f", totalSplits)
            } else {
                String.format("%,.2f", totalSplits)
            }
            val formattedAmount = if (amount % 1 == 0.0) {
                String.format("%,.0f", amount)
            } else {
                String.format("%,.2f", amount)
            }
            Toast.makeText(
                this,
                "Split amounts (₫$formattedTotalSplits) must equal total expense (₫$formattedAmount)",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val expenseId = editingExpenseId
        if (expenseId == null) {
            // CREATE MODE
            createExpense(title, amount, selectedParticipants)
        } else {
            // EDIT MODE
            updateExpense(expenseId, title, amount, selectedParticipants)
        }
    }

    private fun createExpense(
        title: String,
        amount: Double,
        selectedParticipants: List<ParticipantViewHolder>
    ) {
        // Create expense
        val expense = Expense(
            tripId = tripId,
            title = title,
            category = selectedCategory,
            amount = amount,
            paidByPersonId = selectedPayerId,
            date = selectedDate,
            receiptUri = receiptUri?.toString()
        )

        // Create splits
        val splits = selectedParticipants.map { holder ->
            ExpenseSplit(
                expenseId = 0,
                personId = holder.person.personId,
                splitAmount = holder.customAmount
            )
        }

        // Save to database
        viewModel.insertExpenseWithSplits(expense, splits) {
            Toast.makeText(this, R.string.expense_added, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun updateExpense(
        expenseId: Long,
        title: String,
        amount: Double,
        selectedParticipants: List<ParticipantViewHolder>
    ) {
        // Update expense
        val expense = Expense(
            expenseId = expenseId,
            tripId = tripId,
            title = title,
            category = selectedCategory,
            amount = amount,
            paidByPersonId = selectedPayerId,
            date = selectedDate,
            receiptUri = receiptUri?.toString()
        )

        // Create new splits
        val splits = selectedParticipants.map { holder ->
            ExpenseSplit(
                expenseId = expenseId,
                personId = holder.person.personId,
                splitAmount = holder.customAmount
            )
        }

        // Update in database
        viewModel.updateExpenseWithSplits(expense, splits) {
            Toast.makeText(this, R.string.expense_updated, Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
