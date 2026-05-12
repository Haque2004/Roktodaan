package com.example.roktodaan.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roktodaan.databinding.ItemPostBinding
import com.example.roktodaan.models.DonorPost

class PostAdapter(private var postList: List<DonorPost>) :
    RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

    // Track which items are expanded
    private val expandedPositions = mutableSetOf<Int>()

    class PostViewHolder(val binding: ItemPostBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val binding = ItemPostBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PostViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = postList[position]
        holder.binding.apply {
            tvDonorName.text = post.name
            tvBloodType.text = post.bloodType
            
            // Set details
            tvAge.text = "Age: ${post.age ?: "N/A"}"
            tvWeight.text = "Weight: ${post.weight ?: "N/A"} kg"
            tvMobile.text = "Mobile: ${post.mobileNumber}"
            tvLocation.text = "Location: ${post.location}"
            tvAddress.text = "Address: ${post.address}"

            // Toggle visibility based on expansion state
            val isExpanded = expandedPositions.contains(position)
            llDetails.visibility = if (isExpanded) View.VISIBLE else View.GONE

            // Click listener to expand/collapse
            llItemRoot.setOnClickListener {
                if (isExpanded) {
                    expandedPositions.remove(position)
                } else {
                    expandedPositions.add(position)
                }
                notifyItemChanged(position)
            }
        }
    }

    override fun getItemCount(): Int = postList.size

    fun updateList(newList: List<DonorPost>) {
        postList = newList
        expandedPositions.clear() // Reset state when list changes
        notifyDataSetChanged()
    }
}