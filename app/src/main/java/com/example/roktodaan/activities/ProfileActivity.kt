package com.example.roktodaan.activities

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.roktodaan.R
import com.example.roktodaan.databinding.ActivityProfileBinding
import com.example.roktodaan.models.DonorPost
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var auth: FirebaseAuth
    private val dbUrl = "https://roktodaandb-default-rtdb.asia-southeast1.firebasedatabase.app"
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupBloodTypeDropdown()
        fetchExistingPost()

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnPost.setOnClickListener {
            updateDonationInfo()
        }

        binding.btnDelete.setOnClickListener {
            deletePost()
        }

        binding.btnChangePassword.setOnClickListener {
            changePassword()
        }
    }

    private fun setupBloodTypeDropdown() {
        val bloodTypes = resources.getStringArray(R.array.blood_types)
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, bloodTypes)
        binding.actBloodType.setAdapter(adapter)
    }

    private fun fetchExistingPost() {
        val uid = auth.currentUser?.uid ?: return
        val database = FirebaseDatabase.getInstance(dbUrl).getReference("posts")
        
        database.child(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val post = snapshot.getValue(DonorPost::class.java)
                if (post != null) {
                    isEditMode = true
                    binding.btnPost.text = "Update Info"
                    binding.btnDelete.visibility = View.VISIBLE
                    
                    binding.actBloodType.setText(post.bloodType, false)
                    binding.etMobile.setText(post.mobileNumber)
                    binding.etAge.setText(post.age?.toString())
                    binding.etWeight.setText(post.weight?.toString())
                    binding.etAddress.setText(post.address)
                    binding.etLocation.setText(post.location)
                } else {
                    isEditMode = false
                    binding.btnPost.text = "Post Info"
                    binding.btnDelete.visibility = View.GONE
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun updateDonationInfo() {
        val bloodType = binding.actBloodType.text.toString().trim()
        val mobile = binding.etMobile.text.toString().trim()
        val ageStr = binding.etAge.text.toString().trim()
        val weightStr = binding.etWeight.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
        val location = binding.etLocation.text.toString().trim()

        if (bloodType.isEmpty()) {
            binding.actBloodType.error = "Select blood type"
            return
        }
        if (mobile.length != 11) {
            binding.etMobile.error = "Mobile number must be 11 digits"
            return
        }
        val age = ageStr.toIntOrNull()
        if (age == null || age !in 18..65) {
            binding.etAge.error = "Valid age (18-65) required"
            return
        }
        val weight = weightStr.toIntOrNull()
        if (weight == null || weight < 50) {
            binding.etWeight.error = "Weight (min 50kg) required"
            return
        }
        if (address.isEmpty()) {
            binding.etAddress.error = "Address required"
            return
        }
        if (location.isEmpty()) {
            binding.etLocation.error = "Location required"
            return
        }

        val uid = auth.currentUser?.uid ?: return
        binding.btnPost.isEnabled = false

        FirebaseDatabase.getInstance(dbUrl).getReference("users").child(uid).get()
            .addOnSuccessListener { userSnapshot ->
                val name = userSnapshot.child("name").value.toString()
                
                val post = DonorPost(
                    postId = uid,
                    uid = uid,
                    name = name,
                    age = age,
                    weight = weight,
                    bloodType = bloodType,
                    mobileNumber = mobile,
                    address = address,
                    location = location,
                    timestamp = System.currentTimeMillis()
                )

                FirebaseDatabase.getInstance(dbUrl).getReference("posts").child(uid).setValue(post)
                    .addOnSuccessListener {
                        binding.btnPost.isEnabled = true
                        Toast.makeText(this, "Info updated successfully", Toast.LENGTH_SHORT).show()
                        isEditMode = true
                        binding.btnDelete.visibility = View.VISIBLE
                    }
                    .addOnFailureListener {
                        binding.btnPost.isEnabled = true
                        Toast.makeText(this, "Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }
    }

    private fun deletePost() {
        val uid = auth.currentUser?.uid ?: return
        FirebaseDatabase.getInstance(dbUrl).getReference("posts").child(uid).removeValue()
            .addOnSuccessListener {
                Toast.makeText(this, "Post deleted", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    private fun changePassword() {
        val newPassword = binding.etNewPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        if (newPassword.isEmpty() || newPassword.length < 6) {
            binding.etNewPassword.error = "Password must be at least 6 characters"
            return
        }
        if (newPassword != confirmPassword) {
            binding.etConfirmPassword.error = "Passwords do not match"
            return
        }

        val user = auth.currentUser
        user?.updatePassword(newPassword)
            ?.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Password updated successfully", Toast.LENGTH_SHORT).show()
                    binding.etNewPassword.text?.clear()
                    binding.etConfirmPassword.text?.clear()
                } else {
                    Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }
}
