package com.example.campusfindit.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.UUID

object ItemRepository {

    fun submitReport(
        item: ReportedItem,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val docId = item.id.ifBlank { UUID.randomUUID().toString() }
        val finalItem = item.copy(id = docId, timestamp = System.currentTimeMillis())

        val itemMap = hashMapOf<String, Any?>(
            "id" to finalItem.id,
            "userId" to finalItem.userId,
            "userName" to finalItem.userName,
            "userEmail" to finalItem.userEmail,
            "userRegNo" to finalItem.userRegNo,
            "userPhoneNumber" to finalItem.userPhoneNumber,
            "type" to finalItem.type,
            "title" to finalItem.title,
            "itemType" to finalItem.itemType,
            "location" to finalItem.location,
            "description" to finalItem.description,
            "imageBase64" to finalItem.imageBase64,
            "timestamp" to finalItem.timestamp,
            "status" to finalItem.status
        )

        db.collection("items").document(docId)
            .set(itemMap)
            .addOnSuccessListener {
                onComplete(true, null)
            }
            .addOnFailureListener { exc ->
                onComplete(false, exc.localizedMessage)
            }
    }

    fun listenToAllItems(
        onResult: (List<ReportedItem>) -> Unit
    ): ListenerRegistration {
        val db = FirebaseFirestore.getInstance()
        return db.collection("items")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onResult(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot.documents.mapNotNull { doc ->
                    try {
                        val docId = doc.id
                        val rawId = doc.getString("id")
                        val validId = if (!rawId.isNullOrBlank()) rawId else docId

                        ReportedItem(
                            id = validId,
                            userId = doc.getString("userId") ?: "",
                            userName = doc.getString("userName") ?: "Anonymous",
                            userEmail = doc.getString("userEmail") ?: "",
                            userRegNo = doc.getString("userRegNo") ?: "",
                            userPhoneNumber = doc.getString("userPhoneNumber") ?: "",
                            type = doc.getString("type") ?: "LOST",
                            title = doc.getString("title") ?: "",
                            itemType = doc.getString("itemType") ?: "",
                            location = doc.getString("location") ?: "",
                            description = doc.getString("description") ?: "",
                            imageBase64 = doc.getString("imageBase64"),
                            timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                            status = doc.getString("status") ?: "ACTIVE"
                        )
                    } catch (e: Exception) {
                        null
                    }
                }.sortedByDescending { it.timestamp }

                onResult(items)
            }
    }

    fun listenToUserItems(
        userId: String,
        userEmail: String,
        onResult: (List<ReportedItem>) -> Unit
    ): ListenerRegistration {
        val db = FirebaseFirestore.getInstance()
        return db.collection("items")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    onResult(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot.documents.mapNotNull { doc ->
                    try {
                        val uid = doc.getString("userId") ?: ""
                        val email = doc.getString("userEmail") ?: ""

                        val isUserItem = (userId.isNotBlank() && uid == userId) ||
                                (userEmail.isNotBlank() && email.equals(userEmail, ignoreCase = true))

                        if (!isUserItem) return@mapNotNull null

                        val docId = doc.id
                        val rawId = doc.getString("id")
                        val validId = if (!rawId.isNullOrBlank()) rawId else docId

                        ReportedItem(
                            id = validId,
                            userId = uid,
                            userName = doc.getString("userName") ?: "Anonymous",
                            userEmail = email,
                            userRegNo = doc.getString("userRegNo") ?: "",
                            userPhoneNumber = doc.getString("userPhoneNumber") ?: "",
                            type = doc.getString("type") ?: "LOST",
                            title = doc.getString("title") ?: "",
                            itemType = doc.getString("itemType") ?: "",
                            location = doc.getString("location") ?: "",
                            description = doc.getString("description") ?: "",
                            imageBase64 = doc.getString("imageBase64"),
                            timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                            status = doc.getString("status") ?: "ACTIVE"
                        )
                    } catch (e: Exception) {
                        null
                    }
                }.sortedByDescending { it.timestamp }

                onResult(items)
            }
    }

    fun updateItemStatus(
        itemId: String,
        newStatus: String,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        if (itemId.isBlank()) {
            onComplete?.invoke(false)
            return
        }
        val db = FirebaseFirestore.getInstance()
        db.collection("items").document(itemId)
            .update("status", newStatus)
            .addOnSuccessListener {
                android.util.Log.d("ItemRepository", "Updated status for item $itemId to $newStatus")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { exc ->
                android.util.Log.e("ItemRepository", "Error updating status for $itemId: ${exc.localizedMessage}", exc)
                onComplete?.invoke(false)
            }
    }

    fun deleteItem(itemId: String, onComplete: ((Boolean) -> Unit)? = null) {
        if (itemId.isBlank()) {
            onComplete?.invoke(false)
            return
        }
        val db = FirebaseFirestore.getInstance()
        db.collection("items").document(itemId).delete()
            .addOnSuccessListener {
                android.util.Log.d("ItemRepository", "Successfully deleted item: $itemId")
                onComplete?.invoke(true)
            }
            .addOnFailureListener { exc ->
                android.util.Log.e("ItemRepository", "Error deleting item $itemId: ${exc.localizedMessage}", exc)
                onComplete?.invoke(false)
            }
    }
}
