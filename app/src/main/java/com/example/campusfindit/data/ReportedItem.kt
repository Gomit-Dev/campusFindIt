package com.example.campusfindit.data

data class ReportedItem(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val userRegNo: String = "",
    val userPhoneNumber: String = "",
    val type: String = "LOST", // "LOST" or "FOUND"
    val title: String = "",
    val itemType: String = "", // Category e.g. Electronics, Cards/ID, Keys, etc.
    val location: String = "",
    val description: String = "",
    val imageBase64: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "ACTIVE"
)
