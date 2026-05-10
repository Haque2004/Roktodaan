package com.example.roktodaan.activities

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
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
    private val dbUrl = "https://roktodaandb-default-rtdb.asia-southeast1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDonorHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        fetchEmergencyRequests()

        binding.btnPost.setOnClickListener {
            postInfo()
        }
    }

    private fun setupRecyclerView() {
        emergencyAdapter = EmergencyAdapter(mutableListOf(), isManagementPage = false)
        binding.rvEmergencyRequests.apply {
            layoutManager = LinearLayoutManager(this@DonorHomeActivity)
            adapter = emergencyAdapter
            setHasFixedSize(false) // Important when inside NestedScrollView
            isNestedScrollingEnabled = false // Disable independent scrolling
        }
    }

    private fun fetchEmergencyRequests() {
        val database = FirebaseDatabase.getInstance(dbUrl).getReference("emergency_requests")
        // Use addValueEventListener for real-time updates
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val emergencyList = mutableListOf<EmergencyRequest>()
                for (requestSnapshot in snapshot.children) {
                    val request = requestSnapshot.getValue(EmergencyRequest::class.java)
                    if (request != null) {
                        emergencyList.add(request)
                    }
                }
                // Sort by timestamp descending (newest first)
                emergencyList.sortByDescending { it.timestamp }
                
                Log.d("DonorHomeActivity", "Emergency requests fetched: ${emergencyList.size}")
                emergencyAdapter.updateList(emergencyList)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("DonorHomeActivity", "Error fetching requests: ${error.message}")
                Toast.makeText(this@DonorHomeActivity, "Failed to load requests", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun postInfo() {
        val bloodType = binding.etBloodType.text.toString().trim()
        val mobile = binding.etMobile.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
        val location = binding.etLocation.text.toString().trim()

        if (bloodType.isEmpty() || mobile.isEmpty() || address.isEmpty() || location.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val uid = auth.currentUser?.uid ?: return
        val database = FirebaseDatabase.getInstance(dbUrl).getReference("posts")
        
        // Show loading state
        binding.btnPost.isEnabled = false

        FirebaseDatabase.getInstance(dbUrl).getReference("users").child(uid).get()
            .addOnSuccessListener { snapshot ->
                val name = snapshot.child("name").value.toString()
                val postId = database.push().key ?: return@addOnSuccessListener

                val post = DonorPost(
                    postId = postId,
                    uid = uid,
                    name = name,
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
        binding.etBloodType.text?.clear()
        binding.etMobile.text?.clear()
        binding.etAddress.text?.clear()
        binding.etLocation.text?.clear()
    }
}