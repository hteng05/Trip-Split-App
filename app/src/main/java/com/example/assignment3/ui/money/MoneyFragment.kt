package com.example.assignment3.ui.money

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.viewpager2.widget.ViewPager2
import com.example.assignment3.R
import com.example.assignment3.adapter.MoneyCardAdapter
import com.example.assignment3.databinding.FragmentMoneyBinding
import com.example.assignment3.ui.trip.TripDetailActivity
import com.example.assignment3.utils.BalanceCalculator
import com.example.assignment3.utils.Currency
import com.example.assignment3.utils.Settlement
import com.example.assignment3.viewmodel.TripViewModel
import com.google.android.material.tabs.TabLayout

class MoneyFragment : Fragment() {

    private var _binding: FragmentMoneyBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TripViewModel by viewModels()

    private lateinit var toPayAdapter: MoneyCardAdapter
    private lateinit var toReceiveAdapter: MoneyCardAdapter

    private var currentFilter = FilterType.NOT_PAID

    enum class FilterType { NOT_PAID, ALREADY_PAID }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMoneyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTabs()
        setupAdapters()
        setupPagination()
        loadMoneyData()
    }

    private fun setupTabs() {
        // listen for tab changes
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentFilter = when (tab?.position) {
                    1 -> FilterType.ALREADY_PAID
                    else -> FilterType.NOT_PAID
                }
                loadMoneyData()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
        binding.tabLayout.getTabAt(0)?.select()
    }

    private fun setupAdapters() {
        toPayAdapter = MoneyCardAdapter(
            section = MoneyCardAdapter.Section.TO_PAY,
            onTripDetailClick = { _, tripId -> navigateToTripDetail(tripId) },
            onPrimaryClick = { settlement, tripId -> handleMarkAsPaid(settlement, tripId) }
        )

        toReceiveAdapter = MoneyCardAdapter(
            section = MoneyCardAdapter.Section.TO_RECEIVE,
            onTripDetailClick = { _, tripId -> navigateToTripDetail(tripId) },
            onPrimaryClick = { settlement, tripId -> handleSendReminder(settlement, tripId) },
            onSecondaryClick = { settlement, tripId -> handleMarkAsPaid(settlement, tripId) } // "Mark as paid" button in To Receive
        )

        binding.viewpagerToPay.adapter = toPayAdapter
        binding.viewpagerToReceive.adapter = toReceiveAdapter
    }

    private fun setupPagination() {
        // To Pay pagination
        binding.btnPrevToPay.setOnClickListener {
            val current = binding.viewpagerToPay.currentItem
            if (current > 0) binding.viewpagerToPay.currentItem = current - 1
        }
        binding.btnNextToPay.setOnClickListener {
            val current = binding.viewpagerToPay.currentItem
            if (current < (toPayAdapter.itemCount - 1)) binding.viewpagerToPay.currentItem = current + 1
        }

        // To Receive pagination
        binding.btnPrevToReceive.setOnClickListener {
            val current = binding.viewpagerToReceive.currentItem
            if (current > 0) binding.viewpagerToReceive.currentItem = current - 1
        }
        binding.btnNextToReceive.setOnClickListener {
            val current = binding.viewpagerToReceive.currentItem
            if (current < (toReceiveAdapter.itemCount - 1)) binding.viewpagerToReceive.currentItem = current + 1
        }

        // Update button visibility on page change
        binding.viewpagerToPay.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = updatePaginationButtons()
        })
        binding.viewpagerToReceive.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = updatePaginationButtons()
        })
    }

    private fun updatePaginationButtons() {
        // To Pay
        binding.btnPrevToPay.isEnabled = binding.viewpagerToPay.currentItem > 0
        binding.btnNextToPay.isEnabled = binding.viewpagerToPay.currentItem < (toPayAdapter.itemCount - 1)
        // To Receive
        binding.btnPrevToReceive.isEnabled = binding.viewpagerToReceive.currentItem > 0
        binding.btnNextToReceive.isEnabled = binding.viewpagerToReceive.currentItem < (toReceiveAdapter.itemCount - 1)
    }

    private fun loadMoneyData() {
        viewModel.allTrips.observe(viewLifecycleOwner) { trips ->
            val toPayItems = mutableListOf<MoneyCardAdapter.MoneyItem>()
            val toReceiveItems = mutableListOf<MoneyCardAdapter.MoneyItem>()

            var tripsProcessed = 0
            if (trips.isEmpty()) { showEmptyState(); return@observe }

            trips.forEach { trip ->
                viewModel.getPeopleByTrip(trip.tripId).observe(viewLifecycleOwner) { people ->
                    val peopleMap = people.associate { it.personId to it.name }
                    val currentUserId = people.find { it.isCurrentUser }?.personId

                    viewModel.getPaymentsByTrip(trip.tripId).observe(viewLifecycleOwner) { payments ->
                        if (currentUserId == null) {
                            tripsProcessed++
                            if (tripsProcessed == trips.size) updateUI(toPayItems, toReceiveItems)
                            return@observe
                        }

                        when (currentFilter) {
                            FilterType.NOT_PAID -> {
                                // Use ADJUSTED balances to show what's STILL outstanding.
                                // Do NOT filter by payments anymore (payments already netted out).
                                viewModel.getAllAdjustedBalancesForTrip(trip.tripId) { balances ->
                                    val settlements = BalanceCalculator.calculateSettlements(
                                        balances, peopleMap, currentUserId
                                    )
                                    settlements.forEach { s ->
                                        if (s.involvesCurrentUser) {
                                            val item = MoneyCardAdapter.MoneyItem(
                                                settlement = s,
                                                tripId = trip.tripId,
                                                tripTitle = trip.title,
                                                tripEmoji = trip.emoji
                                            )
                                            if (s.currentUserOwes) toPayItems.add(item) else toReceiveItems.add(item)
                                        }
                                    }
                                    tripsProcessed++
                                    if (tripsProcessed == trips.size) updateUI(toPayItems, toReceiveItems)
                                }
                            }

                            FilterType.ALREADY_PAID -> {
                                // Build from recorded payments (exclude reminders)
                                val realPayments = payments.filter { !it.isReminderSent }
                                realPayments.forEach { p ->
                                    val fromName = peopleMap[p.fromPersonId] ?: "Unknown"
                                    val toName = peopleMap[p.toPersonId] ?: "Unknown"

                                    val s = Settlement(
                                        fromPersonId = p.fromPersonId,
                                        fromPersonName = fromName,
                                        toPersonId = p.toPersonId,
                                        toPersonName = toName,
                                        amount = p.amount,
                                        involvesCurrentUser = (p.fromPersonId == currentUserId || p.toPersonId == currentUserId),
                                        currentUserOwes = (p.fromPersonId == currentUserId),
                                        isPaymentMarked = true,
                                        isReminderSent = false
                                    )

                                    if (s.involvesCurrentUser) {
                                        val item = MoneyCardAdapter.MoneyItem(
                                            settlement = s,
                                            tripId = trip.tripId,
                                            tripTitle = trip.title,
                                            tripEmoji = trip.emoji
                                        )
                                        if (s.currentUserOwes) toPayItems.add(item) else toReceiveItems.add(item)
                                    }
                                }
                                tripsProcessed++
                                if (tripsProcessed == trips.size) updateUI(toPayItems, toReceiveItems)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun updateUI(
        toPayItems: List<MoneyCardAdapter.MoneyItem>,
        toReceiveItems: List<MoneyCardAdapter.MoneyItem>
    ) {
        // To Pay
        if (toPayItems.isEmpty()) {
            binding.textEmptyToPay.visibility = View.VISIBLE
            binding.layoutToPayPager.visibility = View.GONE
        } else {
            binding.textEmptyToPay.visibility = View.GONE
            binding.layoutToPayPager.visibility = View.VISIBLE
            toPayAdapter.submitList(toPayItems)
        }

        // To Receive
        if (toReceiveItems.isEmpty()) {
            binding.textEmptyToReceive.visibility = View.VISIBLE
            binding.layoutToReceivePager.visibility = View.GONE
        } else {
            binding.textEmptyToReceive.visibility = View.GONE
            binding.layoutToReceivePager.visibility = View.VISIBLE
            toReceiveAdapter.submitList(toReceiveItems)
        }

        updatePaginationButtons()
    }

    private fun showEmptyState() {
        binding.textEmptyToPay.visibility = View.VISIBLE
        binding.layoutToPayPager.visibility = View.GONE
        binding.textEmptyToReceive.visibility = View.VISIBLE
        binding.layoutToReceivePager.visibility = View.GONE
    }

    private fun handleMarkAsPaid(settlement: Settlement, tripId: Long) {
        if (settlement.isPaymentMarked) {
            Toast.makeText(requireContext(), R.string.already_paid, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.mark_as_paid)
            .setMessage(
                getString(
                    R.string.mark_as_paid_confirm,
                    settlement.fromPersonName,
                    Currency.fromCode(viewModel.getTripById(tripId).value?.currency ?: "VND")
                        .formatSimple(settlement.amount)
                )
            )
            .setPositiveButton(R.string.yes) { _, _ ->
                val payment = com.example.assignment3.data.entity.SettlementPayment(
                    tripId = tripId,
                    fromPersonId = settlement.fromPersonId,
                    toPersonId = settlement.toPersonId,
                    amount = settlement.amount,
                    isReminderSent = false
                )
                viewModel.insertSettlementPayment(payment) { loadMoneyData() }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun handleSendReminder(settlement: Settlement, tripId: Long) {
        // 1) Always offer Email/SMS
        showShareOptionsDialog(settlement, tripId)

        // 2) Record a single reminder entry if not already sent
        viewModel.getPaymentsByTrip(tripId).observe(viewLifecycleOwner) { payments ->
            val alreadySent = payments.any {
                it.isReminderSent &&
                        it.fromPersonId == settlement.fromPersonId &&
                        it.toPersonId == settlement.toPersonId
            }
            if (!alreadySent) {
                val reminderPayment = com.example.assignment3.data.entity.SettlementPayment(
                    tripId = tripId,
                    fromPersonId = settlement.fromPersonId,
                    toPersonId = settlement.toPersonId,
                    amount = settlement.amount,
                    isReminderSent = true
                )
                viewModel.insertSettlementPayment(reminderPayment) { loadMoneyData() }
            }
        }
    }

    private fun showShareOptionsDialog(settlement: Settlement, tripId: Long) {
        val options = arrayOf("Email", "SMS")
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.send_reminder_to, settlement.fromPersonName))
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> prepareAndShareViaEmail(settlement, tripId)
                    1 -> prepareAndShareViaSMS(settlement, tripId)
                }
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun prepareAndShareViaEmail(settlement: Settlement, tripId: Long) {
        viewModel.getTripById(tripId).observe(viewLifecycleOwner) { trip ->
            trip?.let {
                val currency = Currency.fromCode(trip.currency)
                val formattedAmount = currency.formatSimple(settlement.amount)
                val message = buildReminderMessage(trip.title, formattedAmount, settlement.fromPersonName)
                shareViaEmail(message, settlement.fromPersonName)
            }
        }
    }

    private fun prepareAndShareViaSMS(settlement: Settlement, tripId: Long) {
        viewModel.getTripById(tripId).observe(viewLifecycleOwner) { trip ->
            trip?.let {
                val currency = Currency.fromCode(trip.currency)
                val formattedAmount = currency.formatSimple(settlement.amount)
                val message = buildShortReminderMessage(trip.title, formattedAmount, settlement.fromPersonName)
                shareViaSMS(message)
            }
        }
    }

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

    private fun buildShortReminderMessage(
        tripName: String,
        amount: String,
        payerName: String
    ): String = "Hey $payerName! Reminder: You owe me $amount from our \"$tripName\" trip. Please settle when you can. Thanks! 😊"

    private fun shareViaEmail(message: String, personName: String) {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = android.net.Uri.parse("mailto:")
            putExtra(Intent.EXTRA_SUBJECT, "Payment Reminder - TripSplit")
            putExtra(Intent.EXTRA_TEXT, message)
        }
        try {
            startActivity(Intent.createChooser(emailIntent, getString(R.string.send_email_to, personName)))
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.no_email_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareViaSMS(message: String) {
        val smsIntent = Intent(Intent.ACTION_VIEW).apply {
            data = android.net.Uri.parse("sms:")
            putExtra("sms_body", message)
        }
        try {
            startActivity(smsIntent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.no_sms_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun navigateToTripDetail(tripId: Long) {
        val intent = Intent(requireContext(), TripDetailActivity::class.java)
        intent.putExtra(TripDetailActivity.EXTRA_TRIP_ID, tripId)
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
