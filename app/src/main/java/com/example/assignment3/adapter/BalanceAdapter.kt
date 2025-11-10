package com.example.assignment3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.assignment3.R
import com.example.assignment3.databinding.ItemBalanceBinding
import com.example.assignment3.utils.PersonBalance

/**
 * Adapter for displaying person balances
 */
class BalanceAdapter : ListAdapter<PersonBalance, BalanceAdapter.BalanceViewHolder>(BalanceDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BalanceViewHolder {
        val binding = ItemBalanceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BalanceViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BalanceViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class BalanceViewHolder(
        private val binding: ItemBalanceBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(personBalance: PersonBalance) {
            binding.apply {
                // Set avatar (first 2 letters of name)
                val initials = personBalance.personName.take(2).uppercase()
                textAvatar.text = initials

                // Set name
                textName.text = personBalance.personName

                // Show "Me" badge if current user
                badgeMe.visibility = if (personBalance.isCurrentUser) View.VISIBLE else View.GONE

                // Set balance
                val balanceText = if (personBalance.balance >= 0) {
                    "+₫${String.format("%,.0f", personBalance.balance)}"
                } else {
                    "₫${String.format("%,.0f", personBalance.balance)}"
                }
                textBalance.text = balanceText

                // Set color based on balance
                val color = when {
                    personBalance.balance > 0.01 -> root.context.getColor(R.color.balance_positive)
                    personBalance.balance < -0.01 -> root.context.getColor(R.color.balance_negative)
                    else -> root.context.getColor(R.color.balance_neutral)
                }
                textBalance.setTextColor(color)
            }
        }
    }

    private class BalanceDiffCallback : DiffUtil.ItemCallback<PersonBalance>() {
        override fun areItemsTheSame(oldItem: PersonBalance, newItem: PersonBalance): Boolean {
            return oldItem.personId == newItem.personId
        }

        override fun areContentsTheSame(oldItem: PersonBalance, newItem: PersonBalance): Boolean {
            return oldItem == newItem
        }
    }
}