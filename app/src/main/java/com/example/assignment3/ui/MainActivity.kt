package com.example.assignment3.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.assignment3.R
import com.example.assignment3.databinding.ActivityMainBinding
import com.example.assignment3.ui.home.HomeFragment
import com.example.assignment3.ui.money.MoneyFragment
import com.example.assignment3.ui.trip.AddEditTripActivity

/**
 * Main Activity with bottom navigation
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNavigation()
        setupFab()

        // Load initial fragment
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.navigation_money -> {
                    loadFragment(MoneyFragment())
                    true
                }
                R.id.navigation_placeholder -> {
                    // Do nothing - this is the placeholder for the FAB
                    false
                }
                else -> false
            }
        }

        // Disable the placeholder item
        binding.bottomNavigation.menu.findItem(R.id.navigation_placeholder)?.isEnabled = false
    }

    private fun setupFab() {
        binding.fabAdd.setOnClickListener {
            // Navigate to Add Trip screen
            val intent = Intent(this, AddEditTripActivity::class.java)
            startActivity(intent)
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}