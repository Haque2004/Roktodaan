package com.example.roktodaan.activities

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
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
                showRecoverPasswordDialog()
            } else {
                beginRecovery(email)
            }
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun showRecoverPasswordDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Recover Password")
        builder.setMessage("Enter your email to receive a password reset link.")

        val linearLayout = LinearLayout(this)
        linearLayout.orientation = LinearLayout.VERTICAL
        linearLayout.setPadding(60, 20, 60, 0)

        val etEmail = EditText(this)
        etEmail.hint = "Email"
        etEmail.inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        linearLayout.addView(etEmail)
        builder.setView(linearLayout)

        builder.setPositiveButton("Send") { _, _ ->
            val email = etEmail.text.toString().trim()
            if (email.isNotEmpty()) {
                beginRecovery(email)
            } else {
                Toast.makeText(this, "Please enter a valid email", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun beginRecovery(email: String) {
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                showMessage("A password reset link has been sent to $email. Please check your inbox.")
            }
            .addOnFailureListener {
                showError(it.message.toString())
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