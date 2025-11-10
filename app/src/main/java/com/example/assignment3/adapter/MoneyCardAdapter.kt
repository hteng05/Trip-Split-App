package com.example.assignment3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.assignment3.R
import com.example.assignment3.databinding.ItemMoneyDetailBinding
import com.example.assignment3.utils.Settlement

class MoneyCardAdapter(
    private val section: Section,
    private val onTripDetailClick: (Settlement, Long) -> Unit,
    private val onPrimaryClick: (Settlement, Long) -> Unit,       // send reminder (TO_RECEIVE) or mark as paid (TO_PAY)
    private val onSecondaryClick: ((Settlement, Long) -> Unit)? = null
) : RecyclerView.Adapter<MoneyCardAdapter.MoneyViewHolder>() {

    enum class Section { TO_PAY, TO_RECEIVE }

    data class MoneyItem(
        val settlement: Settlement,
        val tripId: Long,
        val tripTitle: String,
        val tripEmoji: String = "🏖️"
    )

    private var items: List<MoneyItem> = emptyList()

    fun submitList(list: List<MoneyItem>) {
        items = list
        notifyDataSetChanged()
    }

    inner class MoneyViewHolder(val binding: ItemMoneyDetailBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: MoneyItem) = with(binding) {
            val s = item.settlement
            textTripTitle.text = item.tripTitle
            textDescription.text = if (s.currentUserOwes) "You owe ${s.toPersonName}" else "${s.fromPersonName} owes you"
            textAmount.text = String.format("₫%,.0f", s.amount)

            btnTripDetail.setOnClickListener { onTripDetailClick(s, item.tripId) }

            // Reset visibilities
            btnSecondaryAction.visibility = View.GONE
            btnSecondaryAction.isEnabled = true
            btnPrimaryAction.isEnabled = true

            if (s.isPaymentMarked) {
                // Already paid state: single disabled green chip
                btnPrimaryAction.text = root.context.getString(R.string.already_paid)
                btnPrimaryAction.setIconResource(R.drawable.ic_check)
                btnPrimaryAction.backgroundTintList =
                    ContextCompat.getColorStateList(root.context, R.color.balance_positive)
                btnPrimaryAction.setTextColor(ContextCompat.getColor(root.context, R.color.white))
                btnPrimaryAction.iconTint = ContextCompat.getColorStateList(root.context, R.color.white)
                btnPrimaryAction.isEnabled = false

                // Hide secondary when already paid
                btnSecondaryAction.visibility = View.GONE
                btnSecondaryAction.isEnabled = false
            } else {
                when (section) {
                    Section.TO_PAY -> {
                        // Primary = Mark as paid
                        btnPrimaryAction.text = root.context.getString(R.string.mark_as_paid)
                        btnPrimaryAction.setIconResource(R.drawable.ic_check)
                        btnPrimaryAction.backgroundTintList =
                            ContextCompat.getColorStateList(root.context, R.color.primary)
                        btnPrimaryAction.setTextColor(ContextCompat.getColor(root.context, R.color.white))
                        btnPrimaryAction.iconTint = ContextCompat.getColorStateList(root.context, R.color.white)
                        btnPrimaryAction.setOnClickListener { onPrimaryClick(s, item.tripId) }

                        // No secondary in TO_PAY
                        btnSecondaryAction.visibility = View.GONE
                    }
                    Section.TO_RECEIVE -> {
                        // Primary = Send reminder (keep current)
                        btnPrimaryAction.text = root.context.getString(R.string.send_reminder)
                        btnPrimaryAction.setIconResource(R.drawable.ic_money)
                        btnPrimaryAction.backgroundTintList =
                            ContextCompat.getColorStateList(root.context, R.color.primary)
                        btnPrimaryAction.setTextColor(ContextCompat.getColor(root.context, R.color.white))
                        btnPrimaryAction.iconTint = ContextCompat.getColorStateList(root.context, R.color.white)
                        btnPrimaryAction.setOnClickListener { onPrimaryClick(s, item.tripId) }

                        // Secondary = Mark as paid (new)
                        btnSecondaryAction.visibility = View.VISIBLE
                        btnSecondaryAction.text = root.context.getString(R.string.mark_as_paid)
                        btnSecondaryAction.setIconResource(R.drawable.ic_check)
                        btnSecondaryAction.iconTint = ContextCompat.getColorStateList(root.context, R.color.primary)
                        btnSecondaryAction.setOnClickListener {
                            onSecondaryClick?.invoke(s, item.tripId)
                        }
                    }
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoneyViewHolder {
        val binding = ItemMoneyDetailBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MoneyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MoneyViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size
}