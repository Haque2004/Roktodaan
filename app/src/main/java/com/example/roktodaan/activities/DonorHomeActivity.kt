package com.example.roktodaan.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roktodaan.R
import com.example.roktodaan.adapters.EmergencyAdapter
import com.example.roktodaan.databinding.ActivityDonorHomeBinding
import com.example.roktodaan.models.DonorPost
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
        setupBloodTypeDropdown()

        binding.btnPost.setOnClickListener {
            postInfo()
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
        finishAffinity() // Clear all activities from stack
    }

    private fun setupBloodTypeDropdown() {
        val bloodTypes = resources.getStringArray(R.array.blood_types)
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, bloodTypes)
        binding.actBloodType.setAdapter(adapter)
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

    private fun postInfo() {
        val bloodType = binding.actBloodType.text.toString().trim()
        val mobile = binding.etMobile.text.toString().trim()
        val ageStr = binding.etAge.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
        val location = binding.etLocation.text.toString().trim()

        // Validation
        if (bloodType.isEmpty()) {
            binding.actBloodType.error = "Select blood type"
            return
        }
        if (mobile.length != 11) {
            binding.etMobile.error = "Mobile number must be 11 digits"
            return
        }
        val age = ageStr.toIntOrNull()
        if (age == null || age !in 1..99) {
            binding.etAge.error = "Age must be between 1 and 99"
            return
        }
        if (address.isEmpty()) {
            binding.etAddress.error = "Address is required"
            return
        }
        if (location.isEmpty()) {
            binding.etLocation.error = "Location is required"
            return
        }

        val uid = auth.currentUser?.uid ?: return
        val database = FirebaseDatabase.getInstance(dbUrl).getReference("posts")
        
        binding.btnPost.isEnabled = false

        FirebaseDatabase.getInstance(dbUrl).getReference("users").child(uid).get()
            .addOnSuccessListener { snapshot ->
                val name = snapshot.child("name").value.toString()
                val postId = database.push().key ?: return@addOnSuccessListener

                val post = DonorPost(
                    postId = postId,
                    uid = uid,
                    name = name,
                    age = age,
                    bloodType = bloodType,
                    mobileNumber = mobile,
                    address = address,
                    location = location,
                    timestamp = System.currentTimeMillis()
                )

                database.child(postId).setValue(post)
                    .addOnSuccessListener {
                        binding.btnPost.isEnabled = true
                        Toast.makeText(this, "Info posted successfully", Toast.LENGTH_SHORT).show()
                        clearFields()
                    }
                    .addOnFailureListener {
                        binding.btnPost.isEnabled = true
                        Toast.makeText(this, "Failed to post: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                binding.btnPost.isEnabled = true
                Toast.makeText(this, "Failed to fetch user data", Toast.LENGTH_SHORT).show()
            }
    }

    private fun clearFields() {
        binding.actBloodType.text?.clear()
        binding.etMobile.text?.clear()
        binding.etAge.text?.clear()
        binding.etAddress.text?.clear()
        binding.etLocation.text?.clear()
    }
}