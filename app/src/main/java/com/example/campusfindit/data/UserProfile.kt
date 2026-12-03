package com.example.campusfindit.data

import android.net.Uri

data class UserProfile(
    val fullName: String = "",
    val regNo: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val passwordMasked: String = "••••••••",
    val profileImageUri: Uri? = null,
    val profileImageUrl: String? = null,
    val profileImageBase64: String? = null
)

object RegNoValidator {
    fun isValid(regNo: String): Boolean {
        val trimmed = regNo.trim()
        return trimmed.all { it.isDigit() } && (trimmed.length == 5 || trimmed.length == 8)
    }

    fun getErrorMessage(regNo: String): String? {
        val trimmed = regNo.trim()
        if (trimmed.isEmpty()) {
            return "Registration number is required"
        }
        if (!trimmed.all { it.isDigit() }) {
            return "Registration number must contain digits only"
        }
        if (trimmed.length != 5 && trimmed.length != 8) {
            return "Registration number must be 5 or 8 digits long"
        }
        return null
    }
}
