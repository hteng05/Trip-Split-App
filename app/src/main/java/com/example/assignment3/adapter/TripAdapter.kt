package com.example.assignment3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.assignment3.R
import com.example.assignment3.data.entity.Trip
import com.example.assignment3.databinding.ItemTripBinding
import com.example.assignment3.utils.Currency
import com.example.assignment3.utils.DateUtils

/**
 * Adapter for displaying trips with menu options
 */
class TripAdapter(
    private val onTripClick: (Trip) -> Unit,
    private val onEditClick: (Trip) -> Unit,
    private val onDeleteClick: (Trip) -> Unit,
    private val onMarkFinishedClick: (Trip) -> Unit
) : ListAdapter<TripAdapter.TripWithStats, TripAdapter.TripViewHolder>(TripDiffCallback()) {

    data class TripWithStats(
        val trip: Trip,
        val totalExpenses: Double = 0.0,
        val balanceStatus: String = "Settled",
        val balanceColor: Int = R.color.balance_positive
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TripViewHolder {
        val binding = ItemTripBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TripViewHolder(binding, onTripClick, onEditClick, onDeleteClick, onMarkFinishedClick)
    }

    override fun onBindViewHolder(holder: TripViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class TripViewHolder(
        private val binding: ItemTripBinding,
        private val onTripClick: (Trip) -> Unit,
        private val onEditClick: (Trip) -> Unit,
        private val onDeleteClick: (Trip) -> Unit,
        private val onMarkFinishedClick: (Trip) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(tripWithStats: TripWithStats) {
            val trip = tripWithStats.trip
            val currency = Currency.fromCode(trip.currency)

            binding.apply {
                // Set trip icon (emoji)
                textTripIcon.text = trip.emoji

                // Set trip name (title)
                textTripName.text = trip.title

                // Set currency
                textCurrency.text = trip.currency

                // Set total amount
                textTotal.text = root.context.getString(
                    R.string.total_amount,
                    currency.formatSimple(tripWithStats.totalExpenses)
                )

                // Set balance status
                textBalance.text = tripWithStats.balanceStatus
                textBalance.setTextColor(
                    root.context.getColor(tripWithStats.balanceColor)
                )

                // Set created date (createdDate)
                textCreatedDate.text = root.context.getString(
                    R.string.created_date,
                    DateUtils.formatDate(trip.createdDate)
                )

                // Click on card to open trip
                root.setOnClickListener {
                    onTripClick(trip)
                }

                // Menu button
                btnMenu.setOnClickListener { view ->
                    showPopupMenu(view, trip)
                }
            }
        }

        private fun showPopupMenu(view: View, trip: Trip) {
            val popupMenu = PopupMenu(view.context, view)
            popupMenu.menuInflater.inflate(R.menu.menu_trip_options, popupMenu.menu)

            // Update the "Mark as Finished" menu item text based on current state
            val markFinishedItem = popupMenu.menu.findItem(R.id.action_mark_finished)
            if (trip.isFinished) {
                markFinishedItem.title = view.context.getString(R.string.mark_as_ongoing)
            } else {
                markFinishedItem.title = view.context.getString(R.string.mark_as_finished)
            }

            popupMenu.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.action_mark_finished -> {
                        onMarkFinishedClick(trip)
                        true
                    }
                    R.id.action_edit -> {
                        onEditClick(trip)
                        true
                    }
                    R.id.action_delete -> {
                        onDeleteClick(trip)
                        true
                    }
                    else -> false
                }
            }

            popupMenu.show()
        }
    }

    private class TripDiffCallback : DiffUtil.ItemCallback<TripWithStats>() {
        override fun areItemsTheSame(oldItem: TripWithStats, newItem: TripWithStats): Boolean {
            return oldItem.trip.tripId == newItem.trip.tripId
        }

        override fun areContentsTheSame(oldItem: TripWithStats, newItem: TripWithStats): Boolean {
            return oldItem == newItem
        }
    }
}