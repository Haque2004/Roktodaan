package com.example.roktodaan.models

data class EmergencyRequest(
    val requestId: String? = null,
    val uid: String? = null,
    val name: String? = null,
    val age: Int? = null,
    val bloodType: String? = null,
    val mobileNumber: String? = null,
    val location: String? = null,
    val hospitalName: String? = null,
    val reason: String? = null,
    val neededDate: String? = null,
    val timestamp: Long? = null
)