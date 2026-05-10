package com.example.roktodaan.activities

import android.os.Bundle
import android.util.Log
import android.util.Patterns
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
        
        // Using the correct region-specific database URL as identified from logs
        val dbUrl = "https://roktodaandb-default-rtdb.asia-southeast1.firebasedatabase.app"
        database = FirebaseDatabase.getInstance(dbUrl)

        setupBloodTypeDropdown()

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
        val bloodType = binding.actBloodType.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val role = if (binding.rbDonor.isChecked) "Donor" else "Receiver"

        // Validation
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
        val age = ageStr.toIntOrNull()
        if (age == null || age !in 1..99) {
            binding.etAge.error = "Age must be between 1 and 99"
            return
        }
        if (bloodType.isEmpty()) {
            binding.actBloodType.error = "Select blood type"
            return
        }
        if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            return
        }

        // Show a loading message or disable button to prevent multiple clicks
        binding.btnRegister.isEnabled = false

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val uid = auth.currentUser!!.uid
                val userMap = mapOf(
                    "uid" to uid,
                    "name" to name,
                    "email" to email,
                    "mobile" to mobile,
                    "age" to age,
                    "bloodType" to bloodType,
                    "role" to role
                )

                Log.d("RegisterActivity", "User created in Auth, saving to Database...")

                database.getReference("users")
                    .child(uid)
                    .setValue(userMap)
                    .addOnSuccessListener {
                        Log.d("RegisterActivity", "Data saved successfully")
                        Toast.makeText(this, "Register successful", Toast.LENGTH_SHORT).show()
                        
                        // Sign out because Firebase auto-logs in after account creation
                        // and we want them to log in through the Login page as requested.
                        auth.signOut() 
                        
                        finish() // This returns the user to LoginActivity
                    }
                    .addOnFailureListener { e ->
                        binding.btnRegister.isEnabled = true
                        Log.e("RegisterActivity", "Database Error: ${e.message}")
                        showError("Database Error: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                binding.btnRegister.isEnabled = true
                Log.e("RegisterActivity", "Auth Error: ${e.message}")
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