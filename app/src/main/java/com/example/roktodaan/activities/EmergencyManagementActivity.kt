package com.example.roktodaan.activities

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roktodaan.adapters.EmergencyAdapter
import com.example.roktodaan.databinding.ActivityEmergencyManagementBinding
import com.example.roktodaan.databinding.DialogAddEmergencyRequestBinding
import com.example.roktodaan.models.EmergencyRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class EmergencyManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmergencyManagementBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var adapter: EmergencyAdapter
    private val myRequests = mutableListOf<EmergencyRequest>()
    private val dbUrl = "https://roktodaandb-default-rtdb.asia-southeast1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmergencyManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        fetchMyRequests()

        binding.fabAddRequest.setOnClickListener {
            showAddEditDialog(null)
        }
    }

    private fun setupRecyclerView() {
        adapter = EmergencyAdapter(
            myRequests,
            isManagementPage = true,
            onEditClick = { request -> showAddEditDialog(request) },
            onDeleteClick = { request -> deleteRequest(request) }
        )
        binding.rvMyRequests.layoutManager = LinearLayoutManager(this)
        binding.rvMyRequests.adapter = adapter
    }

    private fun fetchMyRequests() {
        val uid = auth.currentUser?.uid ?: return
        val database = FirebaseDatabase.getInstance(dbUrl).getReference("emergency_requests")
        
        database.orderByChild("uid").equalTo(uid).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                myRequests.clear()
                for (requestSnapshot in snapshot.children) {
                    val request = requestSnapshot.getValue(EmergencyRequest::class.java)
                    if (request != null) {
                        myRequests.add(request)
                    }
                }
                adapter.updateList(myRequests)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@EmergencyManagementActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun showAddEditDialog(request: EmergencyRequest?) {
        val dialogBinding = DialogAddEmergencyRequestBinding.inflate(LayoutInflater.from(this))
        val builder = AlertDialog.Builder(this)
        builder.setView(dialogBinding.root)
        
        val isEdit = request != null
        builder.setTitle(if (isEdit) "Edit Request" else "New Emergency Request")

        if (isEdit) {
            dialogBinding.etBloodType.setText(request?.bloodType)
            dialogBinding.etMobile.setText(request?.mobileNumber)
            dialogBinding.etLocation.setText(request?.location)
            dialogBinding.etHospital.setText(request?.hospitalName)
            dialogBinding.etReason.setText(request?.reason)
        }

        val dialog = builder.create()

        dialogBinding.btnSubmit.setOnClickListener {
            val bloodType = dialogBinding.etBloodType.text.toString().trim()
            val mobile = dialogBinding.etMobile.text.toString().trim()
            val location = dialogBinding.etLocation.text.toString().trim()
            val hospital = dialogBinding.etHospital.text.toString().trim()
            val reason = dialogBinding.etReason.text.toString().trim()

            if (bloodType.isEmpty() || mobile.isEmpty() || location.isEmpty() || hospital.isEmpty() || reason.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            val database = FirebaseDatabase.getInstance(dbUrl).getReference("emergency_requests")
            
            val requestId = request?.requestId ?: database.push().key ?: return@setOnClickListener

            // Fetch name again or pass it
            FirebaseDatabase.getInstance(dbUrl).getReference("users").child(uid).get()
                .addOnSuccessListener { userSnapshot ->
                    val name = userSnapshot.child("name").value.toString()
                    
                    val newRequest = EmergencyRequest(
                        requestId = requestId,
                        uid = uid,
                        name = name,
                        bloodType = bloodType,
                        mobileNumber = mobile,
                        location = location,
                        hospitalName = hospital,
                        reason = reason,
                        timestamp = request?.timestamp ?: System.currentTimeMillis()
                    )

                    database.child(requestId).setValue(newRequest)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Request ${if (isEdit) "updated" else "posted"}", Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                }
        }

        dialog.show()
    }

    private fun deleteRequest(request: EmergencyRequest) {
        AlertDialog.Builder(this)
            .setTitle("Delete Request")
            .setMessage("Are you sure you want to delete this emergency request?")
            .setPositiveButton("Delete") { _, _ ->
                val database = FirebaseDatabase.getInstance(dbUrl).getReference("emergency_requests")
                request.requestId?.let {
                    database.child(it).removeValue()
                        .addOnSuccessListener {
                            Toast.makeText(this, "Request deleted", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}