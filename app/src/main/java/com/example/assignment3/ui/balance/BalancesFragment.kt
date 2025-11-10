package com.example.assignment3.ui.balance

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.assignment3.R
import com.example.assignment3.adapter.BalanceAdapter
import com.example.assignment3.adapter.SettlementAdapter
import com.example.assignment3.data.entity.SettlementPayment
import com.example.assignment3.databinding.FragmentBalancesBinding
import com.example.assignment3.ui.expense.AddEditExpenseActivity
import com.example.assignment3.utils.BalanceCalculator
import com.example.assignment3.utils.Currency
import com.example.assignment3.utils.PersonBalance
import com.example.assignment3.utils.Settlement
import com.example.assignment3.viewmodel.TripViewModel

/**
 * Balances Fragment - Shows individual balances and settlement plan with payment reminders
 */
class BalancesFragment : Fragment() {

    private var _binding: FragmentBalancesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TripViewModel by viewModels()
    private lateinit var balanceAdapter: BalanceAdapter
    private lateinit var settlementAdapter: SettlementAdapter

    private var tripId: Long = -1

    companion object {
        private const val ARG_TRIP_ID = "arg_trip_id"

        fun newInstance(tripId: Long): BalancesFragment {
            val fragment = BalancesFragment()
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
        _binding = FragmentBalancesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize visibility
        binding.textEmptySettlement.visibility = View.GONE
        binding.cardEmptySettlement.visibility = View.GONE
        binding.layoutAllSettled.visibility = View.GONE

        setupRecyclerViews()
        loadBalances()
    }

    private fun setupRecyclerViews() {
        balanceAdapter = BalanceAdapter()
        binding.recyclerBalances.adapter = balanceAdapter
        binding.recyclerBalances.layoutManager = LinearLayoutManager(requireContext())

        settlementAdapter = SettlementAdapter(
            onMarkAsPaidClick = { settlement ->
                handleMarkAsPaid(settlement)
            },
            onRequestPaymentClick = { settlement ->
                handleSendReminder(settlement)
            }
        )
        binding.recyclerSettlements.adapter = settlementAdapter
        binding.recyclerSettlements.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun loadBalances() {
        // First check if there are any expenses
        viewModel.getExpensesWithPayerByTrip(tripId).observe(viewLifecycleOwner) { expenses ->
            if (expenses.isEmpty()) {
                // No expenses - show empty state
                showEmptyState()
            } else {
                // Has expenses - calculate and show adjusted balances
                viewModel.getAllAdjustedBalancesForTrip(tripId) { balances ->
                    viewModel.getPeopleByTrip(tripId).observe(viewLifecycleOwner) { people ->
                        val peopleMap = people.associate { it.personId to it.name }
                        val currentUserId = people.find { it.isCurrentUser }?.personId
                        showBalancesWithExpenses(balances, peopleMap, currentUserId)
                    }
                }
            }
        }
    }

    private fun showEmptyState() {
        // Get people to show with 0 balance
        viewModel.getPeopleByTrip(tripId).observe(viewLifecycleOwner) { people ->
            val currentUserId = people.find { it.isCurrentUser }?.personId

            // Hide the "all settled" layout
            binding.layoutAllSettled.visibility = View.GONE

            // Show recycler views
            binding.recyclerBalances.visibility = View.VISIBLE
            binding.recyclerSettlements.visibility = View.VISIBLE

            // Create person balances with 0 for everyone
            val personBalances = people.map { person ->
                PersonBalance(
                    personId = person.personId,
                    personName = person.name,
                    balance = 0.0,
                    isCurrentUser = person.personId == currentUserId
                )
            }.sortedByDescending { it.isCurrentUser } // Current user first

            balanceAdapter.submitList(personBalances)

            // Show empty settlement message
            settlementAdapter.submitList(emptyList())

            // Show empty settlement message view
            binding.textEmptySettlement.visibility = View.VISIBLE
            binding.cardEmptySettlement.visibility = View.VISIBLE
            binding.cardEmptySettlement.setOnClickListener {
                navigateToAddExpense()
            }
        }
    }

    private fun showBalancesWithExpenses(
        balances: Map<Long, Double>,
        peopleMap: Map<Long, String>,
        currentUserId: Long?
    ) {
        // Create person balances
        val personBalances = BalanceCalculator.createPersonBalances(
            balances,
            peopleMap,
            currentUserId
        )

        // Calculate settlements with current user info
        val settlements = BalanceCalculator.calculateSettlements(balances, peopleMap, currentUserId)

        // Check payment/reminder status for each settlement
        checkSettlementStatuses(settlements)

        // Always show individual balances
        binding.recyclerBalances.visibility = View.VISIBLE
        balanceAdapter.submitList(personBalances)

        // Always show settlement plan (never hide it)
        binding.layoutAllSettled.visibility = View.GONE
        binding.recyclerSettlements.visibility = View.VISIBLE
        binding.textEmptySettlement.visibility = View.GONE
        binding.cardEmptySettlement.visibility = View.GONE
    }

    private fun checkSettlementStatuses(settlements: List<Settlement>) {
        // Settlements calculated from adjusted balances represent CURRENT debts
        // These are never "Already Paid" - if they were paid, they wouldn't appear
        // But we check if reminders were sent for this specific debt

        if (settlements.isEmpty()) {
            settlementAdapter.submitList(emptyList())
            return
        }

        val updatedSettlements = mutableListOf<Settlement>()
        var checked = 0

        settlements.forEach { settlement ->
            // Check if reminder was sent
            viewModel.checkPaymentOrReminder(
                tripId,
                settlement.fromPersonId,
                settlement.toPersonId,
                true // check for reminder
            ) { reminder ->
                val isReminderSent = reminder != null

                updatedSettlements.add(settlement.copy(
                    isPaymentMarked = false, // Current debts are never marked as paid
                    isReminderSent = isReminderSent
                ))

                checked++
                if (checked == settlements.size) {
                    settlementAdapter.submitList(updatedSettlements)
                }
            }
        }
    }

    /**
     * Handle send reminder - just marks it as sent, doesn't affect balances
     */
    private fun handleSendReminder(settlement: Settlement) {
        if (settlement.isReminderSent) {
            // Already sent, show options dialog
            showShareOptionsDialog(settlement)
        } else {
            // First time, show options and mark as sent
            showShareOptionsDialog(settlement)

            // Mark reminder as sent
            val reminderPayment = SettlementPayment(
                tripId = tripId,
                fromPersonId = settlement.fromPersonId,
                toPersonId = settlement.toPersonId,
                amount = settlement.amount,
                isReminderSent = true
            )

            viewModel.insertSettlementPayment(reminderPayment) {
                // Reload balances to update UI
                loadBalances()
            }
        }
    }

    /**
     * Show dialog with share options - SMS or Email only
     */
    private fun showShareOptionsDialog(settlement: Settlement) {
        val options = arrayOf("Email", "SMS")

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.send_reminder_to, settlement.fromPersonName))
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> prepareAndShareViaEmail(settlement)
                    1 -> prepareAndShareViaSMS(settlement)
                }
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /**
     * Prepare reminder message and share via Email
     */
    private fun prepareAndShareViaEmail(settlement: Settlement) {
        viewModel.getTripById(tripId).observe(viewLifecycleOwner) { trip ->
            trip?.let {
                val currency = Currency.fromCode(trip.currency)
                val formattedAmount = currency.formatSimple(settlement.amount)
                val message = buildReminderMessage(trip.title, formattedAmount, settlement.fromPersonName)

                shareViaEmail(message, settlement.fromPersonName)
            }
        }
    }

    /**
     * Prepare reminder message and share via SMS
     */
    private fun prepareAndShareViaSMS(settlement: Settlement) {
        viewModel.getTripById(tripId).observe(viewLifecycleOwner) { trip ->
            trip?.let {
                val currency = Currency.fromCode(trip.currency)
                val formattedAmount = currency.formatSimple(settlement.amount)
                val message = buildShortReminderMessage(trip.title, formattedAmount, settlement.fromPersonName)

                shareViaSMS(message)
            }
        }
    }

    /**
     * Build full reminder message (for Email)
     */
    private fun buildReminderMessage(
        tripName: String,
        amount: String,
        payerName: String
    ): String {
        return """
            Hey $payerName! 👋
            
            Just a friendly reminder about our recent trip "$tripName".
            
            According to the expense split, you owe me $amount.
            
            When you get a chance, could you please settle this amount? You can use:
            • Bank transfer
            • Cash
            • Mobile payment apps
            
            Let me know once it's done so I can mark it as paid in the app!
            
            Thanks! 😊
            
            Sent from TripSplit App
        """.trimIndent()
    }

    /**
     * Build short reminder message (for SMS)
     */
    private fun buildShortReminderMessage(
        tripName: String,
        amount: String,
        payerName: String
    ): String {
        return "Hey $payerName! Reminder: You owe me $amount from our \"$tripName\" trip. Please settle when you can. Thanks! 😊"
    }

    /**
     * Share via Email
     */
    private fun shareViaEmail(message: String, personName: String) {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = android.net.Uri.parse("mailto:")
            putExtra(Intent.EXTRA_SUBJECT, "Payment Reminder - TripSplit")
            putExtra(Intent.EXTRA_TEXT, message)
        }

        try {
            startActivity(Intent.createChooser(emailIntent, getString(R.string.send_email_to, personName)))
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                R.string.no_email_app,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Share via SMS
     */
    private fun shareViaSMS(message: String) {
        val smsIntent = Intent(Intent.ACTION_VIEW).apply {
            data = android.net.Uri.parse("sms:")
            putExtra("sms_body", message)
        }

        try {
            startActivity(smsIntent)
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                R.string.no_sms_app,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Handle mark as paid - records the payment and adjusts balances
     */
    private fun handleMarkAsPaid(settlement: Settlement) {
        if (settlement.isPaymentMarked) {
            Toast.makeText(
                requireContext(),
                "Already marked as paid",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.mark_as_paid)
            .setMessage(getString(
                R.string.mark_as_paid_confirm,
                settlement.fromPersonName,
                Currency.fromCode(
                    viewModel.getTripById(tripId).value?.currency ?: "VND"
                ).formatSimple(settlement.amount)
            ))
            .setPositiveButton(R.string.yes) { _, _ ->
                // Create settlement payment record
                val payment = SettlementPayment(
                    tripId = tripId,
                    fromPersonId = settlement.fromPersonId,
                    toPersonId = settlement.toPersonId,
                    amount = settlement.amount,
                    isReminderSent = false
                )

                viewModel.insertSettlementPayment(payment) {
                    Toast.makeText(
                        requireContext(),
                        R.string.mark_as_paid_success,
                        Toast.LENGTH_SHORT
                    ).show()

                    // Reload balances to show updated amounts
                    loadBalances()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /**
     * Navigate to Add Expense screen
     */
    private fun navigateToAddExpense() {
        val intent = Intent(requireContext(), AddEditExpenseActivity::class.java)
        intent.putExtra(AddEditExpenseActivity.EXTRA_TRIP_ID, tripId)
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}