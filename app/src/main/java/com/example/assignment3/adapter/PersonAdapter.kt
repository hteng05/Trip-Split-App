package com.example.assignment3.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.assignment3.data.entity.Person
import com.example.assignment3.databinding.ItemPersonBinding

/**
 * Adapter for displaying people in RecyclerView
 */
class PersonAdapter(
    private val onEditClick: (Person) -> Unit,
    private val onDeleteClick: (Person) -> Unit
) : ListAdapter<Person, PersonAdapter.PersonViewHolder>(PersonDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PersonViewHolder {
        val binding = ItemPersonBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PersonViewHolder(binding, onEditClick, onDeleteClick)
    }

    override fun onBindViewHolder(holder: PersonViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class PersonViewHolder(
        private val binding: ItemPersonBinding,
        private val onEditClick: (Person) -> Unit,
        private val onDeleteClick: (Person) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(person: Person) {
            binding.apply {
                // Set avatar (first 2 letters of name)
                val initials = person.name.take(2).uppercase()
                textAvatar.text = initials

                // Set name
                textName.text = person.name

                // Show "Me" badge if current user
                badgeMe.visibility = if (person.isCurrentUser) View.VISIBLE else View.GONE

                // Set click listeners
                btnEdit.setOnClickListener {
                    onEditClick(person)
                }

                btnDelete.setOnClickListener {
                    onDeleteClick(person)
                }
            }
        }
    }

    private class PersonDiffCallback : DiffUtil.ItemCallback<Person>() {
        override fun areItemsTheSame(oldItem: Person, newItem: Person): Boolean {
            return oldItem.personId == newItem.personId
        }

        override fun areContentsTheSame(oldItem: Person, newItem: Person): Boolean {
            return oldItem == newItem
        }
    }
}