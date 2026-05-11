package com.example.roktodaan.activities

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.roktodaan.adapters.PostAdapter
import com.example.roktodaan.databinding.ActivityReceiverHomeBinding
import com.example.roktodaan.models.DonorPost
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ReceiverHomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReceiverHomeBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var adapter: PostAdapter
    private val fullList = mutableListOf<DonorPost>()
    private val dbUrl = "https://roktodaandb-default-rtdb.asia-southeast1.firebasedatabase.app"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReceiverHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        fetchPosts()

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnEmergencyManagement.setOnClickListener {
            startActivity(Intent(this, EmergencyManagementActivity::class.java))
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
        finishAffinity()
    }

    private fun setupRecyclerView() {
        adapter = PostAdapter(mutableListOf())
        binding.rvPosts.layoutManager = LinearLayoutManager(this)
        binding.rvPosts.adapter = adapter
    }

    private fun fetchPosts() {
        val database = FirebaseDatabase.getInstance(dbUrl).getReference("posts")
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                fullList.clear()
                for (postSnapshot in snapshot.children) {
                    val post = postSnapshot.getValue(DonorPost::class.java)
                    if (post != null) {
                        fullList.add(post)
                    }
                }
                adapter.updateList(fullList)
            }

            override fun onCancelled(error: DatabaseError) {
                // Handle error
            }
        })
    }

    private fun filter(query: String) {
        val filteredList = if (query.isEmpty()) {
            fullList
        } else {
            fullList.filter {
                it.bloodType?.contains(query, ignoreCase = true) == true
            }
        }
        adapter.updateList(filteredList)
    }
}