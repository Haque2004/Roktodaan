package com.example.roktodaan.activities

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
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

        binding.btnRegister.setOnClickListener {
            registerUser()
        }

        binding.tvLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerUser() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val role = if (binding.rbDonor.isChecked) "Donor" else "Receiver"

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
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