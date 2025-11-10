package com.example.assignment3.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.assignment3.databinding.ItemSplitDetailBinding

/**
 * Adapter for displaying split details (person name and amount)
 */
class SplitDetailAdapter : ListAdapter<Pair<String, Double>, SplitDetailAdapter.SplitDetailViewHolder>(
    SplitDetailDiffCallback()
) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SplitDetailViewHolder {
        val binding = ItemSplitDetailBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SplitDetailViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SplitDetailViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class SplitDetailViewHolder(
        private val binding: ItemSplitDetailBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(split: Pair<String, Double>) {
            val (personName, amount) = split
            binding.apply {
                textPersonName.text = "$personName owes"
                textAmount.text = "₫${String.format("%,.0f", amount)}"
            }
        }
    }

    private class SplitDetailDiffCallback : DiffUtil.ItemCallback<Pair<String, Double>>() {
        override fun areItemsTheSame(
            oldItem: Pair<String, Double>,
            newItem: Pair<String, Double>
        ): Boolean {
            return oldItem.first == newItem.first
        }

        override fun areContentsTheSame(
            oldItem: Pair<String, Double>,
            newItem: Pair<String, Double>
        ): Boolean {
            return oldItem == newItem
        }
    }
}