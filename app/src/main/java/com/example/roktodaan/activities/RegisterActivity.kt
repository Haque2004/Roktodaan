package com.example.roktodaan.activities

import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.roktodaan.R
import com.example.roktodaan.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        
        // Using the correct region-specific database URL
        val dbUrl = "https://roktodaandb-default-rtdb.asia-southeast1.firebasedatabase.app"
        database = FirebaseDatabase.getInstance(dbUrl)

        setupBloodTypeDropdown()

        // Hide age/weight if Receiver is selected initially
        updateFieldsVisibility()

        binding.rgRole.setOnCheckedChangeListener { _, _ ->
            updateFieldsVisibility()
        }

        binding.btnRegister.setOnClickListener {
            registerUser()
        }

        binding.tvLogin.setOnClickListener {
            finish()
        }

        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun updateFieldsVisibility() {
        // Toggle visibility of the entire donor fields layout (Age and Weight)
        binding.llDonorFields.visibility = if (binding.rbDonor.isChecked) View.VISIBLE else View.GONE
    }

    private fun setupBloodTypeDropdown() {
        val bloodTypes = resources.getStringArray(R.array.blood_types)
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, bloodTypes)
        binding.actBloodType.setAdapter(adapter)
    }

    private fun registerUser() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val mobile = binding.etMobile.text.toString().trim()
        val ageStr = binding.etAge.text.toString().trim()
        val weightStr = binding.etWeight.text.toString().trim()
        val bloodType = binding.actBloodType.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val role = if (binding.rbDonor.isChecked) "Donor" else "Receiver"

        // Common Validation
        if (name.isEmpty()) {
            binding.etName.error = "Name is required"
            return
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Valid email is required"
            return
        }
        if (mobile.length != 11) {
            binding.etMobile.error = "Mobile number must be 11 digits"
            return
        }
        
        var age: Int? = null
        var weight: Int? = null

        if (role == "Donor") {
            // Donor validation for Age and Weight
            age = ageStr.toIntOrNull()
            if (age == null) {
                binding.etAge.error = "Age is required"
                return
            }
            if (age < 18) {
                Toast.makeText(this, "Too young to donate", Toast.LENGTH_SHORT).show()
                return
            }
            if (age > 65) {
                Toast.makeText(this, "Too old to donate", Toast.LENGTH_SHORT).show()
                return
            }

            weight = weightStr.toIntOrNull()
            if (weight == null) {
                binding.etWeight.error = "Weight is required"
                return
            }
            if (weight < 50) {
                Toast.makeText(this, "Weight must be above 50 kg", Toast.LENGTH_SHORT).show()
                return
            }
        } else {
            // For Receiver, Age and Weight are not validated or required
            age = ageStr.toIntOrNull()
            weight = weightStr.toIntOrNull()
        }

        if (bloodType.isEmpty()) {
            binding.actBloodType.error = "Select blood type"
            return
        }
        if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            return
        }

        binding.btnRegister.isEnabled = false

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val uid = auth.currentUser!!.uid
                val userMap = mutableMapOf<String, Any?>(
                    "uid" to uid,
                    "name" to name,
                    "email" to email,
                    "mobile" to mobile,
                    "bloodType" to bloodType,
                    "role" to role
                )
                
                // Add age and weight only if provided
                age?.let { userMap["age"] = it }
                weight?.let { userMap["weight"] = it }

                database.getReference("users")
                    .child(uid)
                    .setValue(userMap)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Register successful", Toast.LENGTH_SHORT).show()
                        auth.signOut() 
                        finish()
                    }
                    .addOnFailureListener { e ->
                        binding.btnRegister.isEnabled = true
                        showError("Database Error: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                binding.btnRegister.isEnabled = true
                showError("Auth Error: ${e.message}")
            }
    }

    private fun showError(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Error")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}