package com.example.assignment3.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.assignment3.R
import com.example.assignment3.databinding.ItemDateHeaderBinding
import com.example.assignment3.databinding.ItemExpenseBinding
import com.example.assignment3.databinding.ItemSettlementExpenseBinding
import com.example.assignment3.ui.expense.ExpenseListItem
import com.example.assignment3.utils.Currency
import com.example.assignment3.utils.ExpenseCategory

class ExpenseAdapter(
    private val onExpenseClick: (com.example.assignment3.data.entity.ExpenseWithPayer) -> Unit
) : ListAdapter<ExpenseListItem, RecyclerView.ViewHolder>(ExpenseListItemDiffCallback()) {

    companion object {
        private const val VIEW_TYPE_HEADER = 0
        private const val VIEW_TYPE_EXPENSE = 1
        private const val VIEW_TYPE_SETTLEMENT = 2
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is ExpenseListItem.DateHeader -> VIEW_TYPE_HEADER
            is ExpenseListItem.ExpenseItem -> VIEW_TYPE_EXPENSE
            is ExpenseListItem.SettlementItem -> VIEW_TYPE_SETTLEMENT
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_HEADER -> {
                val binding = ItemDateHeaderBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
                DateHeaderViewHolder(binding)
            }
            VIEW_TYPE_EXPENSE -> {
                val binding = ItemExpenseBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
                ExpenseViewHolder(binding, onExpenseClick)
            }
            VIEW_TYPE_SETTLEMENT -> {
                val binding = ItemSettlementExpenseBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
                SettlementViewHolder(binding)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is ExpenseListItem.DateHeader -> (holder as DateHeaderViewHolder).bind(item)
            is ExpenseListItem.ExpenseItem -> (holder as ExpenseViewHolder).bind(item.expenseWithPayer)
            is ExpenseListItem.SettlementItem -> (holder as SettlementViewHolder).bind(item)
        }
    }

    class DateHeaderViewHolder(
        private val binding: ItemDateHeaderBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(header: ExpenseListItem.DateHeader) {
            binding.textDate.text = header.date
        }
    }

    class ExpenseViewHolder(
        private val binding: ItemExpenseBinding,
        private val onExpenseClick: (com.example.assignment3.data.entity.ExpenseWithPayer) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(expenseWithPayer: com.example.assignment3.data.entity.ExpenseWithPayer) {
            val expense = expenseWithPayer.expense
            val payer = expenseWithPayer.payer

            binding.apply {
                textTitle.text = expense.title

                val category = ExpenseCategory.fromDisplayName(expense.category)
                textCategory.text = category.displayName.uppercase()
                textCategory.setBackgroundColor(category.getColor())

                textPaidBy.text = root.context.getString(R.string.paid_by, payer.name)

                val currency = Currency.VND
                textAmount.text = currency.formatSimple(expense.amount)

                root.setOnClickListener {
                    onExpenseClick(expenseWithPayer)
                }
            }
        }
    }

    class SettlementViewHolder(
        private val binding: ItemSettlementExpenseBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ExpenseListItem.SettlementItem) {
            binding.apply {
                textTitle.text = "Payment Settled"
                textDescription.text = "${item.fromPersonName} paid ${item.toPersonName}"
                textAmount.text = "₫${String.format("%,.0f", item.payment.amount)}"
            }
        }
    }

    private class ExpenseListItemDiffCallback : DiffUtil.ItemCallback<ExpenseListItem>() {
        override fun areItemsTheSame(oldItem: ExpenseListItem, newItem: ExpenseListItem): Boolean {
            return when {
                oldItem is ExpenseListItem.DateHeader && newItem is ExpenseListItem.DateHeader ->
                    oldItem.timestamp == newItem.timestamp
                oldItem is ExpenseListItem.ExpenseItem && newItem is ExpenseListItem.ExpenseItem ->
                    oldItem.expenseWithPayer.expense.expenseId == newItem.expenseWithPayer.expense.expenseId
                oldItem is ExpenseListItem.SettlementItem && newItem is ExpenseListItem.SettlementItem ->
                    oldItem.payment.paymentId == newItem.payment.paymentId
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: ExpenseListItem, newItem: ExpenseListItem): Boolean {
            return oldItem == newItem
        }
    }
}