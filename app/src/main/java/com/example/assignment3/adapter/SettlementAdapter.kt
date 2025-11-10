package com.example.assignment3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.assignment3.R
import com.example.assignment3.databinding.ItemSettlementBinding
import com.example.assignment3.utils.Settlement

/**
 * Adapter for displaying settlement transactions with action buttons
 */
class SettlementAdapter(
    private val onMarkAsPaidClick: (Settlement) -> Unit = {},
    private val onRequestPaymentClick: (Settlement) -> Unit = {}
) : ListAdapter<Settlement, SettlementAdapter.SettlementViewHolder>(SettlementDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SettlementViewHolder {
        val binding = ItemSettlementBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SettlementViewHolder(binding, onMarkAsPaidClick, onRequestPaymentClick)
    }

    override fun onBindViewHolder(holder: SettlementViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class SettlementViewHolder(
        private val binding: ItemSettlementBinding,
        private val onMarkAsPaidClick: (Settlement) -> Unit,
        private val onRequestPaymentClick: (Settlement) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(settlement: Settlement) {
            binding.apply {
                // Set avatars
                val fromInitials = settlement.fromPersonName.take(2).uppercase()
                val toInitials = settlement.toPersonName.take(2).uppercase()
                textFromAvatar.text = fromInitials
                textToAvatar.text = toInitials

                // Set amount
                textAmount.text = "₫${String.format("%,.0f", settlement.amount)}"

                // Set description based on who is involved
                textDescription.text = when {
                    settlement.involvesCurrentUser && settlement.currentUserOwes -> {
                        // Current user owes someone
                        root.context.getString(
                            R.string.you_owe_person,
                            settlement.toPersonName,
                            "₫${String.format("%,.0f", settlement.amount)}"
                        )
                    }
                    settlement.involvesCurrentUser && !settlement.currentUserOwes -> {
                        // Someone owes current user
                        root.context.getString(
                            R.string.person_owes_you,
                            settlement.fromPersonName,
                            "₫${String.format("%,.0f", settlement.amount)}"
                        )
                    }
                    else -> {
                        // Between other people
                        root.context.getString(
                            R.string.person_owes_person,
                            settlement.fromPersonName,
                            settlement.toPersonName,
                            "₫${String.format("%,.0f", settlement.amount)}"
                        )
                    }
                }

                // Show/hide and configure buttons based on who owes
                if (settlement.involvesCurrentUser) {
                    if (settlement.currentUserOwes) {
                        // Current user owes - show single "Mark as Paid" button
                        btnAction.visibility = View.VISIBLE
                        layoutTwoButtons.visibility = View.GONE

                        btnAction.text = root.context.getString(R.string.mark_as_paid)
                        btnAction.setIconResource(R.drawable.ic_check)
                        btnAction.backgroundTintList = ContextCompat.getColorStateList(root.context, R.color.primary)
                        btnAction.setTextColor(ContextCompat.getColor(root.context, R.color.white))
                        btnAction.iconTint = ContextCompat.getColorStateList(root.context, R.color.white)
                        btnAction.isEnabled = true
                        btnAction.setOnClickListener {
                            onMarkAsPaidClick(settlement)
                        }
                    } else {
                        // Someone owes current user - show two buttons
                        btnAction.visibility = View.GONE
                        layoutTwoButtons.visibility = View.VISIBLE

                        // Configure Send Reminder button
                        if (settlement.isReminderSent) {
                            btnSendReminder.text = root.context.getString(R.string.already_sent_reminder)
                            btnSendReminder.setIconResource(R.drawable.ic_check)
                            btnSendReminder.setTextColor(ContextCompat.getColor(root.context, R.color.balance_positive))
                            btnSendReminder.setIconTintResource(R.color.balance_positive)
                            btnSendReminder.strokeColor = ContextCompat.getColorStateList(root.context, R.color.balance_positive)
                        } else {
                            btnSendReminder.text = root.context.getString(R.string.send_reminder)
                            btnSendReminder.setIconResource(R.drawable.ic_money)
                            btnSendReminder.setTextColor(ContextCompat.getColor(root.context, R.color.primary))
                            btnSendReminder.setIconTintResource(R.color.primary)
                            btnSendReminder.strokeColor = ContextCompat.getColorStateList(root.context, R.color.primary)
                        }
                        btnSendReminder.setOnClickListener {
                            onRequestPaymentClick(settlement)
                        }

                        // Configure Mark as Paid button (for when they pay you)
                        btnMarkPaidReceiver.text = root.context.getString(R.string.mark_as_paid)
                        btnMarkPaidReceiver.setIconResource(R.drawable.ic_check)
                        btnMarkPaidReceiver.setOnClickListener {
                            onMarkAsPaidClick(settlement)
                        }
                    }
                } else {
                    // Between other people - no buttons
                    btnAction.visibility = View.GONE
                    layoutTwoButtons.visibility = View.GONE
                }
            }
        }
    }

    private class SettlementDiffCallback : DiffUtil.ItemCallback<Settlement>() {
        override fun areItemsTheSame(oldItem: Settlement, newItem: Settlement): Boolean {
            return oldItem.fromPersonId == newItem.fromPersonId &&
                    oldItem.toPersonId == newItem.toPersonId
        }

        override fun areContentsTheSame(oldItem: Settlement, newItem: Settlement): Boolean {
            return oldItem == newItem
        }
    }
}