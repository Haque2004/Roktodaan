package com.example.roktodaan.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.roktodaan.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    
    // Correct region-specific database URL
    private val dbUrl = "https://roktodaandb-default-rtdb.asia-southeast1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.btnLogin.setOnClickListener {
            loginUser()
        }

        binding.tvForgotPassword.setOnClickListener {

            val email = binding.etEmail.text.toString().trim()

            if (email.isEmpty()) {
                showError("Enter email first")
                return@setOnClickListener
            }

            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener {
                    showMessage("Password reset email sent")
                }
                .addOnFailureListener {
                    showError(it.message.toString())
                }
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun loginUser() {

        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (email.isEmpty()) {
            showError("Email is required")
            return
        }

        if (password.isEmpty()) {
            showError("Password is required")
            return
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {

                val uid = auth.currentUser!!.uid

                FirebaseDatabase.getInstance(dbUrl)
                    .getReference("users")
                    .child(uid)
                    .get()
                    .addOnSuccessListener { snapshot ->

                        if (snapshot.exists()) {
                            val role = snapshot.child("role").value.toString()

                            if (role == "Donor") {
                                startActivity(Intent(this, DonorHomeActivity::class.java))
                            } else {
                                startActivity(Intent(this, ReceiverHomeActivity::class.java))
                            }
                            finish()
                        } else {
                            showError("User record not found in database.")
                        }
                    }
                    .addOnFailureListener {
                        showError("Database Error: ${it.message}")
                    }
            }
            .addOnFailureListener {
                showError(it.message.toString())
            }
    }
    private fun showError(message: String) {

        AlertDialog.Builder(this)
            .setTitle("Error")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showMessage(message: String) {

        AlertDialog.Builder(this)
            .setTitle("Success")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}