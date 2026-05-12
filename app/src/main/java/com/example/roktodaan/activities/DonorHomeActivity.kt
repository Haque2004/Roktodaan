package com.example.roktodaan.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roktodaan.adapters.EmergencyAdapter
import com.example.roktodaan.databinding.ActivityDonorHomeBinding
import com.example.roktodaan.models.EmergencyRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class DonorHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDonorHomeBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var emergencyAdapter: EmergencyAdapter
    private val emergencyList = mutableListOf<EmergencyRequest>()
    private val dbUrl = "https://roktodaandb-default-rtdb.asia-southeast1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDonorHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        fetchEmergencyRequests()

        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            logoutUser()
        }

        binding.btnAiAssistant.setOnClickListener {
            startActivity(Intent(this, AiAssistantActivity::class.java))
        }
    }

    private fun logoutUser() {
        auth.signOut()
        startActivity(Intent(this, LoginActivity::class.java))
        finishAffinity()
    }

    private fun setupRecyclerView() {
        emergencyAdapter = EmergencyAdapter(mutableListOf(), isManagementPage = false)
        binding.rvEmergencyRequests.apply {
            layoutManager = LinearLayoutManager(this@DonorHomeActivity)
            adapter = emergencyAdapter
            setHasFixedSize(false)
            isNestedScrollingEnabled = false
        }
    }

    private fun fetchEmergencyRequests() {
        val database = FirebaseDatabase.getInstance(dbUrl).getReference("emergency_requests")
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                emergencyList.clear()
                for (requestSnapshot in snapshot.children) {
                    val request = requestSnapshot.getValue(EmergencyRequest::class.java)
                    if (request != null) {
                        emergencyList.add(request)
                    }
                }
                emergencyList.sortByDescending { it.timestamp }
                emergencyAdapter.updateList(emergencyList)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@DonorHomeActivity, "Failed to load requests", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
