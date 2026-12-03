package com.example.campusfindit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.io.ByteArrayOutputStream

object UserRepository {

    fun decodeAndRotateBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val inputStream1 = context.contentResolver.openInputStream(uri) ?: return null
            val bitmap = BitmapFactory.decodeStream(inputStream1) ?: return null
            inputStream1.close()

            var rotationDegrees = 0f
            try {
                val inputStream2 = context.contentResolver.openInputStream(uri)
                if (inputStream2 != null) {
                    val exif = ExifInterface(inputStream2)
                    val orientation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                    inputStream2.close()

                    rotationDegrees = when (orientation) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                }
            } catch (e: Exception) {
                // Fallback to original bitmap if EXIF reading fails
            }

            if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                val rotatedBitmap = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
                )
                if (rotatedBitmap != bitmap) {
                    bitmap.recycle()
                }
                rotatedBitmap
            } else {
                bitmap
            }
        } catch (e: Exception) {
            null
        }
    }

    fun uriToBase64(context: Context, uri: Uri): String? {
        return try {
            val bitmap = decodeAndRotateBitmap(context, uri) ?: return null

            val maxDimension = 500
            val width = bitmap.width
            val height = bitmap.height
            val scale = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height, 1.0f)

            val scaledBitmap = if (scale < 1.0f) {
                Bitmap.createScaledBitmap(bitmap, (width * scale).toInt(), (height * scale).toInt(), true)
            } else {
                bitmap
            }

            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
            val byteArray = outputStream.toByteArray()
            Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }

    fun saveUserProfile(
        uid: String,
        profile: UserProfile,
        onComplete: ((Boolean, String?) -> Unit)? = null
    ) {
        val db = FirebaseFirestore.getInstance()
        val userMap = hashMapOf<String, Any?>(
            "uid" to uid,
            "fullName" to profile.fullName,
            "regNo" to profile.regNo,
            "email" to profile.email,
            "phoneNumber" to profile.phoneNumber,
            "profileImageUrl" to profile.profileImageUrl,
            "profileImageBase64" to profile.profileImageBase64
        )

        db.collection("users").document(uid)
            .set(userMap, SetOptions.merge())
            .addOnSuccessListener {
                val user = FirebaseAuth.getInstance().currentUser
                if (user != null && profile.fullName.isNotBlank()) {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(profile.fullName)
                        .build()
                    user.updateProfile(profileUpdates)
                }
                onComplete?.invoke(true, null)
            }
            .addOnFailureListener { exc ->
                onComplete?.invoke(false, exc.localizedMessage)
            }
    }

    fun fetchUserProfile(
        uid: String,
        fallbackEmail: String = "",
        onComplete: (UserProfile) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val fullName = document.getString("fullName") ?: ""
                    val regNo = document.getString("regNo") ?: ""
                    val email = document.getString("email") ?: fallbackEmail
                    val phoneNumber = document.getString("phoneNumber") ?: ""
                    val profileImageUrl = document.getString("profileImageUrl")
                    val profileImageBase64 = document.getString("profileImageBase64")

                    onComplete(
                        UserProfile(
                            fullName = fullName,
                            regNo = regNo,
                            email = email,
                            phoneNumber = phoneNumber,
                            profileImageUrl = profileImageUrl,
                            profileImageBase64 = profileImageBase64
                        )
                    )
                } else {
                    val currentUser = FirebaseAuth.getInstance().currentUser
                    val nameFromAuth = currentUser?.displayName ?: ""
                    val emailFromAuth = currentUser?.email ?: fallbackEmail
                    onComplete(
                        UserProfile(
                            fullName = nameFromAuth,
                            regNo = "",
                            email = emailFromAuth,
                            phoneNumber = ""
                        )
                    )
                }
            }
            .addOnFailureListener {
                val currentUser = FirebaseAuth.getInstance().currentUser
                val nameFromAuth = currentUser?.displayName ?: ""
                val emailFromAuth = currentUser?.email ?: fallbackEmail
                onComplete(
                    UserProfile(
                        fullName = nameFromAuth,
                        regNo = "",
                        email = emailFromAuth,
                        phoneNumber = ""
                    )
                )
            }
    }

    fun uploadProfileImage(
        uid: String,
        imageUri: Uri,
        context: Context,
        onResult: (base64: String?) -> Unit
    ) {
        val base64Str = uriToBase64(context, imageUri)
        val db = FirebaseFirestore.getInstance()

        if (base64Str != null) {
            db.collection("users").document(uid)
                .set(mapOf("profileImageBase64" to base64Str), SetOptions.merge())
                .addOnCompleteListener {
                    onResult(base64Str)
                }
        } else {
            onResult(null)
        }
    }

    fun removeProfileImage(
        uid: String,
        onComplete: (() -> Unit)? = null
    ) {
        val db = FirebaseFirestore.getInstance()
        val updates = hashMapOf<String, Any?>(
            "profileImageUrl" to null,
            "profileImageBase64" to null
        )
        db.collection("users").document(uid).set(updates, SetOptions.merge())
            .addOnCompleteListener {
                onComplete?.invoke()
            }
    }
}
