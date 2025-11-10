package com.example.assignment3.ui.people

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.assignment3.R
import com.example.assignment3.adapter.PersonAdapter
import com.example.assignment3.data.entity.Person
import com.example.assignment3.databinding.FragmentPeopleBinding
import com.example.assignment3.viewmodel.TripViewModel

/**
 * People Fragment - Manage trip participants
 */
class PeopleFragment : Fragment() {

    private var _binding: FragmentPeopleBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TripViewModel by viewModels()
    private lateinit var adapter: PersonAdapter

    private var tripId: Long = -1

    companion object {
        private const val ARG_TRIP_ID = "arg_trip_id"

        fun newInstance(tripId: Long): PeopleFragment {
            val fragment = PeopleFragment()
            val args = Bundle()
            args.putLong(ARG_TRIP_ID, tripId)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tripId = arguments?.getLong(ARG_TRIP_ID) ?: -1
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPeopleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupFab()
        observePeople()
    }

    private fun setupRecyclerView() {
        adapter = PersonAdapter(
            onEditClick = { person ->
                showEditPersonDialog(person)
            },
            onDeleteClick = { person ->
                showDeleteConfirmation(person)
            }
        )

        binding.recyclerPeople.adapter = adapter
        binding.recyclerPeople.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun setupFab() {
        binding.fabAddPerson.setOnClickListener {
            showAddPersonDialog()
        }
    }

    private fun observePeople() {
        viewModel.getPeopleByTrip(tripId).observe(viewLifecycleOwner) { people ->
            if (people.isEmpty()) {
                binding.recyclerPeople.visibility = View.GONE
                binding.layoutEmpty.visibility = View.VISIBLE
            } else {
                binding.recyclerPeople.visibility = View.VISIBLE
                binding.layoutEmpty.visibility = View.GONE
                adapter.submitList(people)
            }
        }
    }

    private fun showAddPersonDialog() {
        val input = EditText(requireContext())
        input.hint = getString(R.string.person_name)
        input.setPadding(50, 30, 50, 30)

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.add_person)
            .setView(input)
            .setPositiveButton(R.string.add) { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    val person = Person(
                        tripId = tripId,
                        name = name,
                        isCurrentUser = false
                    )
                    viewModel.insertPerson(person) {
                        Toast.makeText(
                            requireContext(),
                            R.string.person_added,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        requireContext(),
                        R.string.error_required_field,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showEditPersonDialog(person: Person) {
        val input = EditText(requireContext())
        input.setText(person.name)
        input.hint = getString(R.string.person_name)
        input.setPadding(50, 30, 50, 30)

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.edit_person)
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    val updatedPerson = person.copy(name = name)
                    viewModel.updatePerson(updatedPerson) {
                        Toast.makeText(
                            requireContext(),
                            R.string.person_updated,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        requireContext(),
                        R.string.error_required_field,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showDeleteConfirmation(person: Person) {
        if (person.isCurrentUser) {
            Toast.makeText(
                requireContext(),
                R.string.cannot_delete_current_user,
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_person)
            .setMessage(getString(R.string.delete_person_confirm, person.name))
            .setPositiveButton(R.string.yes) { _, _ ->
                // TODO: Check if person has expenses before deleting
                viewModel.deletePerson(person) {
                    Toast.makeText(
                        requireContext(),
                        R.string.person_deleted,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}