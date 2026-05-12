package com.example.roktodaan.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.roktodaan.databinding.ItemEmergencyRequestBinding
import com.example.roktodaan.models.EmergencyRequest

class EmergencyAdapter(
    private var requestList: List<EmergencyRequest>,
    private val isManagementPage: Boolean = false,
    private val onEditClick: ((EmergencyRequest) -> Unit)? = null,
    private val onDeleteClick: ((EmergencyRequest) -> Unit)? = null
) : RecyclerView.Adapter<EmergencyAdapter.EmergencyViewHolder>() {

    class EmergencyViewHolder(val binding: ItemEmergencyRequestBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EmergencyViewHolder {
        val binding = ItemEmergencyRequestBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return EmergencyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EmergencyViewHolder, position: Int) {
        val request = requestList[position]
        holder.binding.apply {
            tvRequesterName.text = request.name
            tvBloodType.text = request.bloodType
            tvAge.text = "Patient Age: ${request.age ?: "N/A"}"
            tvNeededDate.text = "Needed Date: ${request.neededDate ?: "N/A"}"
            tvHospital.text = "Hospital: ${request.hospitalName}"
            tvLocation.text = "Location: ${request.location}"
            tvReason.text = "Reason: ${request.reason}"
            tvMobile.text = "Mobile: ${request.mobileNumber}"

            if (isManagementPage) {
                layoutActions.visibility = View.VISIBLE
                btnEdit.setOnClickListener { onEditClick?.invoke(request) }
                btnDelete.setOnClickListener { onDeleteClick?.invoke(request) }
            } else {
                layoutActions.visibility = View.GONE
            }
        }
    }

    override fun getItemCount(): Int = requestList.size

    fun updateList(newList: List<EmergencyRequest>) {
        requestList = newList
        notifyDataSetChanged()
    }
}