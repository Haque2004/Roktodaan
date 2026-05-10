package com.example.roktodaan.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roktodaan.databinding.ItemPostBinding
import com.example.roktodaan.models.DonorPost

class PostAdapter(private var postList: List<DonorPost>) :
    RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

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
            tvAge.text = "Age: ${post.age ?: "N/A"}"
            tvMobile.text = "Mobile: ${post.mobileNumber}"
            tvLocation.text = "Location: ${post.location}"
            tvAddress.text = "Address: ${post.address}"
        }
    }

    override fun getItemCount(): Int = postList.size

    fun updateList(newList: List<DonorPost>) {
        postList = newList
        notifyDataSetChanged()
    }
}