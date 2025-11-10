package com.example.assignment3.ui.trip

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.assignment3.R
import com.example.assignment3.databinding.ActivityTripDetailBinding
import com.example.assignment3.ui.balance.BalancesFragment
import com.example.assignment3.ui.expense.ExpensesFragment
import com.example.assignment3.ui.people.PeopleFragment
import com.example.assignment3.ui.statistics.StatisticsFragment
import com.example.assignment3.viewmodel.TripViewModel
import com.google.android.material.tabs.TabLayoutMediator

class TripDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTripDetailBinding
    private val viewModel: TripViewModel by viewModels()

    private var tripId: Long = -1
    private var tripTitle: String = ""

    companion object {
        const val EXTRA_TRIP_ID = "extra_trip_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTripDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get trip ID from intent
        tripId = intent.getLongExtra(EXTRA_TRIP_ID, -1)
        if (tripId == -1L) {
            finish()
            return
        }

        setupToolbar()
        setupTabs()
        observeTrip()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    // TripDetailActivity.kt
    private fun showPopupMenu(view: View) {
        val popup = PopupMenu(this, view)
        popup.menuInflater.inflate(R.menu.menu_trip_options, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_edit -> {
                    val i = Intent(this, AddEditTripActivity::class.java)
                    i.putExtra(AddEditTripActivity.EXTRA_TRIP_ID, tripId)
                    startActivity(i)
                    true
                }
                R.id.action_delete -> { showDeleteConfirmation(); true }
                else -> false
            }
        }
        popup.show()
    }


    private fun setupTabs() {
        val adapter = TripDetailPagerAdapter(this, tripId)
        binding.viewPager.adapter = adapter

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> getString(R.string.tab_expenses)
                1 -> getString(R.string.tab_balances)
                2 -> getString(R.string.tab_people)
                3 -> getString(R.string.tab_statistics)
                else -> ""
            }
        }.attach()
    }

    private fun observeTrip() {
        viewModel.getTripById(tripId).observe(this) { trip ->
            trip?.let {
                tripTitle = it.title
                supportActionBar?.title = "${it.emoji} ${it.title}"
            }
        }
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_trip)
            .setMessage(getString(R.string.delete_trip_confirm_message, tripTitle))
            .setPositiveButton(R.string.delete) { _, _ ->
                deleteTripAndFinish()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun deleteTripAndFinish() {
        viewModel.deleteTripById(tripId) {
            Toast.makeText(this, getString(R.string.trip_deleted_success, tripTitle), Toast.LENGTH_LONG).show()
            finish()
        }
    }


    private class TripDetailPagerAdapter(
        activity: AppCompatActivity,
        private val tripId: Long
    ) : FragmentStateAdapter(activity) {

        override fun getItemCount(): Int = 4

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> ExpensesFragment.newInstance(tripId)
                1 -> BalancesFragment.newInstance(tripId)
                2 -> PeopleFragment.newInstance(tripId)
                3 -> StatisticsFragment.newInstance(tripId)
                else -> throw IllegalStateException("Invalid position: $position")
            }
        }
    }
}