package com.example.assignment3.ui.trip

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.assignment3.R
import com.example.assignment3.data.entity.Person
import com.example.assignment3.data.entity.Trip
import com.example.assignment3.databinding.ActivityAddEditTripBinding
import com.example.assignment3.utils.DateUtils
import com.example.assignment3.viewmodel.TripViewModel
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

/**
 * Activity for creating or editing a trip
 */
class AddEditTripActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TRIP_ID = "extra_trip_id"
    }

    private lateinit var binding: ActivityAddEditTripBinding
    private val viewModel: TripViewModel by viewModels()

    private var editingTripId: Long? = null
    private var selectedEmoji = "🏖️"
    private var isLoadingComplete = false // Track if data loading is complete

    // Keep track of participant input views AND their existing IDs (for update)
    data class ParticipantInput(
        val layout: TextInputLayout,
        val editText: TextInputEditText,
        var personId: Long? = null,          // null = new person
        var isCurrentUser: Boolean = false
    )
    private val participantInputs = mutableListOf<ParticipantInput>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditTripBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupEmojiPicker()
        setupCurrency()
        setupParticipants()
        setupButtons()

        // Check if this is EDIT mode
        editingTripId = intent.getLongExtra(EXTRA_TRIP_ID, -1L).takeIf { it > 0 }
        if (editingTripId != null) {
            enterEditMode(editingTripId!!)
        } else {
            supportActionBar?.title = getString(R.string.create_trip)
            isLoadingComplete = true
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupEmojiPicker() {
        binding.textSelectedEmoji.text = selectedEmoji
        binding.cardEmoji.setOnClickListener { showEmojiPicker() }
    }

    private val emojis = arrayOf("🏖️","✈️","🏔️","🏝️","🚗","🍔","🎉","🎊","🏨","🍕","🎭","🎪","🏰","🗼","🎢")
    private fun showEmojiPicker() {
        AlertDialog.Builder(this)
            .setTitle(R.string.select_emoji)
            .setItems(emojis) { _, which ->
                selectedEmoji = emojis[which]
                binding.textSelectedEmoji.text = selectedEmoji
            }.show()
    }

    private fun setupCurrency() {
        binding.radioVnd.isChecked = true
    }

    private fun setupParticipants() {
        // two default inputs exist in XML; register them
        participantInputs += ParticipantInput(
            layout = binding.containerParticipants.getChildAt(0) as TextInputLayout,
            editText = binding.editParticipant1,
            isCurrentUser = true
        )
        participantInputs += ParticipantInput(
            layout = binding.containerParticipants.getChildAt(1) as TextInputLayout,
            editText = binding.editParticipant2
        )
        binding.editParticipant1.setText("Me")
    }

    private fun setupButtons() {
        binding.btnAddParticipant.setOnClickListener { addParticipantField() }
        binding.btnSave.setOnClickListener { saveTrip() }
    }

    private fun addParticipantField(person: Person? = null) {
        val til = layoutInflater.inflate(
            R.layout.item_participant_input,
            binding.containerParticipants,
            false
        ) as TextInputLayout
        val et = til.editText as TextInputEditText
        if (person != null) et.setText(person.name)
        binding.containerParticipants.addView(til)
        participantInputs += ParticipantInput(
            layout = til,
            editText = et,
            personId = person?.personId,
            isCurrentUser = person?.isCurrentUser == true
        )
    }

    // ---------------- EDIT MODE ----------------

    private fun enterEditMode(tripId: Long) {
        supportActionBar?.title = getString(R.string.edit_trip)

        // Load trip, fill fields - observe ONCE
        viewModel.getTripById(tripId).observe(this) { trip ->
            if (trip == null || isLoadingComplete) return@observe
            selectedEmoji = trip.emoji
            binding.textSelectedEmoji.text = trip.emoji
            binding.editTitle.setText(trip.title)
            if (trip.currency == "AUD") binding.radioAud.isChecked = true else binding.radioVnd.isChecked = true
        }

        // Load people, populate inputs (first two existing boxes reused, add more if needed) - observe ONCE
        viewModel.getPeopleByTrip(tripId).observe(this) { people ->
            if (people.isNullOrEmpty() || isLoadingComplete) return@observe

            // Ensure we have enough input rows
            while (participantInputs.size < people.size) addParticipantField()

            // Fill by index
            people.forEachIndexed { idx, p ->
                val slot = participantInputs[idx]
                slot.editText.setText(p.name)
                slot.personId = p.personId
                slot.isCurrentUser = p.isCurrentUser
                // Mark current user visually (optional: show trailing check icon)
                if (p.isCurrentUser) slot.editText.setCompoundDrawablesWithIntrinsicBounds(0,0,R.drawable.ic_check,0)
            }

            // Mark loading as complete to prevent re-observation
            isLoadingComplete = true
        }
    }

    // ---------------- SAVE ----------------

    private fun saveTrip() {
        // Prevent multiple saves
        if (!isLoadingComplete && editingTripId != null) {
            Toast.makeText(this, "Loading trip data...", Toast.LENGTH_SHORT).show()
            return
        }

        val title = binding.editTitle.text.toString().trim()
        if (title.isEmpty()) {
            binding.textInputTitle.error = getString(R.string.error_required_field)
            return
        }
        val currency = if (binding.radioAud.isChecked) "AUD" else "VND"

        // Collect participants (non-empty)
        val inputs = participantInputs.mapNotNull { slot ->
            val name = slot.editText.text.toString().trim()
            if (name.isEmpty()) null else slot
        }
        if (inputs.size < 2) {
            Toast.makeText(this, R.string.minimum_participants, Toast.LENGTH_SHORT).show()
            return
        }

        val tripId = editingTripId
        if (tripId == null) {
            // CREATE
            val newTrip = Trip(title = title, emoji = selectedEmoji, currency = currency, createdDate = DateUtils.now())
            val people = inputs.mapIndexed { idx, slot ->
                Person(tripId = 0, name = slot.editText.text.toString().trim(), isCurrentUser = if (idx == 0) true else slot.isCurrentUser)
            }
            viewModel.insertTrip(newTrip, people) {
                Toast.makeText(this, R.string.trip_created, Toast.LENGTH_SHORT).show()
                finish()
            }
        } else {
            // EDIT → update trip and people using suspend functions (NO OBSERVERS!)
            lifecycleScope.launch {
                try {
                    // Update trip details
                    viewModel.updateTripSync(tripId, title, selectedEmoji, currency)

                    // Update people
                    viewModel.updateTripPeople(tripId, inputs)

                    Toast.makeText(this@AddEditTripActivity, R.string.trip_updated, Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this@AddEditTripActivity, "Error updating trip", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}