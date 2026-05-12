package com.example.roktodaan.activities

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roktodaan.R
import com.example.roktodaan.adapters.EmergencyAdapter
import com.example.roktodaan.databinding.ActivityEmergencyManagementBinding
import com.example.roktodaan.databinding.DialogAddEmergencyRequestBinding
import com.example.roktodaan.models.EmergencyRequest
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.Calendar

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

        binding.btnBack.setOnClickListener {
            onBackPressed()
        }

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
                myRequests.sortByDescending { it.timestamp }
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
        
        // Setup Blood Type Dropdown
        val bloodTypes = resources.getStringArray(R.array.blood_types)
        val bloodAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, bloodTypes)
        dialogBinding.actBloodType.setAdapter(bloodAdapter)

        // Setup Date Picker
        dialogBinding.etDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePickerDialog = DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
                val date = String.format("%02d-%02d-%d", selectedDay, selectedMonth + 1, selectedYear)
                dialogBinding.etDate.setText(date)
            }, year, month, day)
            
            datePickerDialog.datePicker.minDate = System.currentTimeMillis() - 1000
            datePickerDialog.show()
        }

        if (isEdit) {
            dialogBinding.actBloodType.setText(request?.bloodType, false)
            dialogBinding.etMobile.setText(request?.mobileNumber)
            dialogBinding.etLocation.setText(request?.location)
            dialogBinding.etHospital.setText(request?.hospitalName)
            dialogBinding.etReason.setText(request?.reason)
            dialogBinding.etAge.setText(request?.age?.toString())
            dialogBinding.etDate.setText(request?.neededDate)
        }

        val dialog = builder.create()

        dialogBinding.btnSubmit.setOnClickListener {
            val bloodType = dialogBinding.actBloodType.text.toString().trim()
            val mobile = dialogBinding.etMobile.text.toString().trim()
            val location = dialogBinding.etLocation.text.toString().trim()
            val hospital = dialogBinding.etHospital.text.toString().trim()
            val reason = dialogBinding.etReason.text.toString().trim()
            val ageStr = dialogBinding.etAge.text.toString().trim()
            val neededDate = dialogBinding.etDate.text.toString().trim()

            // Validation
            if (bloodType.isEmpty()) {
                dialogBinding.actBloodType.error = "Select blood type"
                return@setOnClickListener
            }
            if (mobile.length != 11) {
                dialogBinding.etMobile.error = "Mobile number must be 11 digits"
                return@setOnClickListener
            }
            
            val age = ageStr.toIntOrNull()

            if (neededDate.isEmpty()) {
                dialogBinding.etDate.error = "Date required"
                return@setOnClickListener
            }
            if (hospital.isEmpty()) {
                dialogBinding.etHospital.error = "Hospital name required"
                return@setOnClickListener
            }
            if (location.isEmpty()) {
                dialogBinding.etLocation.error = "Location required"
                return@setOnClickListener
            }
            if (reason.isEmpty()) {
                dialogBinding.etReason.error = "Reason required"
                return@setOnClickListener
            }

            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            val database = FirebaseDatabase.getInstance(dbUrl).getReference("emergency_requests")
            
            val requestId = request?.requestId ?: database.push().key ?: return@setOnClickListener

            dialogBinding.btnSubmit.isEnabled = false

            FirebaseDatabase.getInstance(dbUrl).getReference("users").child(uid).get()
                .addOnSuccessListener { userSnapshot ->
                    val name = userSnapshot.child("name").value.toString()
                    
                    val newRequest = EmergencyRequest(
                        requestId = requestId,
                        uid = uid,
                        name = name,
                        age = age,
                        bloodType = bloodType,
                        mobileNumber = mobile,
                        location = location,
                        hospitalName = hospital,
                        reason = reason,
                        neededDate = neededDate,
                        timestamp = request?.timestamp ?: System.currentTimeMillis()
                    )

                    database.child(requestId).setValue(newRequest)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Request ${if (isEdit) "updated" else "posted"}", Toast.LENGTH_SHORT).show()
                            dialog.dismiss()
                        }
                        .addOnFailureListener {
                            dialogBinding.btnSubmit.isEnabled = true
                            Toast.makeText(this, "Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    dialogBinding.btnSubmit.isEnabled = true
                    Toast.makeText(this, "Failed to fetch user data", Toast.LENGTH_SHORT).show()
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