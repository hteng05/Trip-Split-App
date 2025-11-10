package com.example.assignment3.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.assignment3.R
import com.example.assignment3.adapter.TripAdapter
import com.example.assignment3.data.entity.Trip
import com.example.assignment3.databinding.FragmentHomeBinding
import com.example.assignment3.ui.trip.AddEditTripActivity
import com.example.assignment3.ui.trip.TripDetailActivity
import com.example.assignment3.utils.Currency
import com.example.assignment3.viewmodel.TripViewModel
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import com.example.assignment3.investigation.InvestigationActivity

/**
 * Home Fragment - Shows list of trips with Ongoing/Finished tabs
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TripViewModel by viewModels()
    private lateinit var adapter: TripAdapter

    private var currentTab = TabType.ONGOING

    enum class TabType {
        ONGOING, FINISHED
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupTabs()
        setupFab()
        observeTrips()
    }

    private fun setupRecyclerView() {
        adapter = TripAdapter(
            onTripClick = { trip ->
                openTripDetail(trip)
            },
            onEditClick = { trip ->
                editTrip(trip)
            },
            onDeleteClick = { trip ->
                showDeleteConfirmation(trip)
            },
            onMarkFinishedClick = { trip ->
                toggleTripFinished(trip)
            }
        )

        binding.recyclerTrips.adapter = adapter
        binding.recyclerTrips.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> {
                        currentTab = TabType.ONGOING
                        updateEmptyState()
                    }
                    1 -> {
                        currentTab = TabType.FINISHED
                        updateEmptyState()
                    }
                }
                // Re-observe trips to filter by current tab
                observeTrips()
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupFab() {
        binding.btnAddFirstTrip.setOnClickListener {
            val intent = Intent(requireContext(), AddEditTripActivity::class.java)
            startActivity(intent)
        }
        binding.btnDebugInvestigation.setOnClickListener {
            startActivity(Intent(requireContext(), InvestigationActivity::class.java))
        }
    }

    private fun observeTrips() {
        viewModel.allTrips.observe(viewLifecycleOwner) { allTrips ->
            // Filter trips based on current tab
            val trips = when (currentTab) {
                TabType.ONGOING -> allTrips.filter { !it.isFinished }
                TabType.FINISHED -> allTrips.filter { it.isFinished }
            }

            if (trips.isEmpty()) {
                binding.recyclerTrips.visibility = View.GONE
                binding.layoutEmpty.visibility = View.VISIBLE
                updateEmptyState()
            } else {
                binding.recyclerTrips.visibility = View.VISIBLE
                binding.layoutEmpty.visibility = View.GONE

                // Load trip stats for each trip
                val tripWithStats = mutableListOf<TripAdapter.TripWithStats>()

                trips.forEach { trip ->
                    viewModel.getTotalExpensesForTrip(trip.tripId).observe(viewLifecycleOwner) { total ->
                        viewModel.getAllAdjustedBalancesForTrip(trip.tripId) { balances ->
                            val allSettled = balances.all { kotlin.math.abs(it.value) < 0.01 }

                            val balanceStatus: String
                            val balanceColor: Int

                            if (total == null || total == 0.0) {
                                balanceStatus = getString(R.string.no_expenses)
                                balanceColor = R.color.text_primary
                            } else if (allSettled) {
                                balanceStatus = getString(R.string.settled)
                                balanceColor = R.color.balance_positive
                            } else {
                                // Find current user's balance
                                viewModel.getPeopleByTrip(trip.tripId).observe(viewLifecycleOwner) { people ->
                                    val currentUser = people.find { it.isCurrentUser }
                                    val myBalance = currentUser?.let { balances[it.personId] } ?: 0.0

                                    val (status, color) = when {
                                        myBalance > 0.01 -> {
                                            val currency = Currency.fromCode(trip.currency)
                                            Pair(
                                                "+${currency.formatSimple(myBalance)} to receive",
                                                R.color.balance_positive
                                            )
                                        }
                                        myBalance < -0.01 -> {
                                            val currency = Currency.fromCode(trip.currency)
                                            Pair(
                                                "${currency.formatSimple(kotlin.math.abs(myBalance))} to pay",
                                                R.color.balance_negative
                                            )
                                        }
                                        else -> {
                                            Pair(getString(R.string.settled), R.color.balance_positive)
                                        }
                                    }

                                    val stats = TripAdapter.TripWithStats(
                                        trip = trip,
                                        totalExpenses = total ?: 0.0,
                                        balanceStatus = status,
                                        balanceColor = color
                                    )

                                    tripWithStats.removeAll { it.trip.tripId == trip.tripId }
                                    tripWithStats.add(stats)
                                    adapter.submitList(tripWithStats.sortedByDescending { it.trip.createdDate })
                                }
                                return@getAllAdjustedBalancesForTrip
                            }

                            val stats = TripAdapter.TripWithStats(
                                trip = trip,
                                totalExpenses = total ?: 0.0,
                                balanceStatus = balanceStatus,
                                balanceColor = balanceColor
                            )

                            tripWithStats.removeAll { it.trip.tripId == trip.tripId }
                            tripWithStats.add(stats)
                            adapter.submitList(tripWithStats.sortedByDescending { it.trip.createdDate })
                        }
                    }
                }
            }
        }
    }

    private fun updateEmptyState() {
        when (currentTab) {
            TabType.ONGOING -> {
                binding.textEmptyTitle.text = getString(R.string.no_ongoing_trips)
                binding.textEmptySubtitle.text = getString(R.string.create_first_trip)
                binding.btnAddFirstTrip.visibility = View.VISIBLE
            }
            TabType.FINISHED -> {
                binding.textEmptyTitle.text = getString(R.string.no_finished_trips)
                binding.textEmptySubtitle.text = getString(R.string.mark_trips_finished)
                binding.btnAddFirstTrip.visibility = View.GONE
            }
        }
    }

    private fun toggleTripFinished(trip: Trip) {
        val updatedTrip = trip.copy(isFinished = !trip.isFinished)
        viewModel.updateTrip(updatedTrip) {
            val message = if (updatedTrip.isFinished) {
                getString(R.string.trip_marked_finished, trip.title)
            } else {
                getString(R.string.trip_marked_ongoing, trip.title)
            }
            Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun openTripDetail(trip: Trip) {
        val intent = Intent(requireContext(), TripDetailActivity::class.java)
        intent.putExtra(TripDetailActivity.EXTRA_TRIP_ID, trip.tripId)
        startActivity(intent)
    }

    private fun editTrip(trip: Trip) {
        val intent = Intent(requireContext(), AddEditTripActivity::class.java)
        intent.putExtra(AddEditTripActivity.EXTRA_TRIP_ID, trip.tripId)
        startActivity(intent)
    }

    private fun showDeleteConfirmation(trip: Trip) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_trip)
            .setMessage(getString(R.string.delete_trip_confirm, trip.title))
            .setPositiveButton(R.string.delete) { _, _ ->
                deleteTrip(trip)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun deleteTrip(trip: Trip) {
        viewModel.deleteTrip(trip) {
            Snackbar.make(
                binding.root,
                getString(R.string.trip_deleted, trip.title),
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}