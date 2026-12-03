package com.example.campusfindit.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.util.UUID

object ChatRepository {

    private const val TAG = "ChatRepository"

    fun generateChatId(user1Id: String, user2Id: String, itemId: String = ""): String {
        val sortedUsers = listOf(user1Id, user2Id).sorted()
        return if (itemId.isNotBlank()) {
            "${sortedUsers[0]}_${sortedUsers[1]}_$itemId"
        } else {
            "${sortedUsers[0]}_${sortedUsers[1]}"
        }
    }

    fun startOrCreateChat(
        currentUserId: String,
        currentUserName: String,
        currentUserPhone: String = "",
        otherUserId: String,
        otherUserName: String,
        otherUserPhone: String = "",
        itemId: String = "",
        itemTitle: String = "",
        onComplete: (chatId: String) -> Unit
    ) {
        val chatId = generateChatId(currentUserId, otherUserId, itemId)
        val db = FirebaseFirestore.getInstance()
        val chatDocRef = db.collection("chats").document(chatId)

        val participantNames = mapOf(
            currentUserId to currentUserName.ifBlank { "User" },
            otherUserId to otherUserName.ifBlank { "User" }
        )
        val participantPhones = mapOf(
            currentUserId to currentUserPhone,
            otherUserId to otherUserPhone
        )

        val chatData = hashMapOf<String, Any?>(
            "chatId" to chatId,
            "participants" to listOf(currentUserId, otherUserId),
            "participantNames" to participantNames,
            "participantPhoneNumbers" to participantPhones,
            "lastMessage" to "Chat started",
            "lastTimestamp" to System.currentTimeMillis(),
            "itemId" to itemId,
            "itemTitle" to itemTitle
        )

        chatDocRef.set(chatData, SetOptions.merge())
            .addOnSuccessListener {
                onComplete(chatId)
            }
            .addOnFailureListener { exc ->
                Log.e(TAG, "Error creating/updating chat: ${exc.localizedMessage}", exc)
                onComplete(chatId)
            }
    }

    fun sendMessage(
        chatId: String,
        senderId: String,
        senderName: String,
        receiverId: String,
        text: String,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        if (text.trim().isEmpty() || chatId.isBlank()) {
            onComplete?.invoke(false)
            return
        }

        val db = FirebaseFirestore.getInstance()
        val messageId = UUID.randomUUID().toString()
        val timestamp = System.currentTimeMillis()

        val messageData = hashMapOf<String, Any?>(
            "id" to messageId,
            "chatId" to chatId,
            "senderId" to senderId,
            "senderName" to senderName,
            "receiverId" to receiverId,
            "text" to text.trim(),
            "timestamp" to timestamp
        )

        val messagesRef = db.collection("chats").document(chatId).collection("messages").document(messageId)
        val chatRef = db.collection("chats").document(chatId)

        messagesRef.set(messageData).addOnSuccessListener {
            chatRef.set(
                mapOf(
                    "lastMessage" to text.trim(),
                    "lastTimestamp" to timestamp
                ),
                SetOptions.merge()
            )
            onComplete?.invoke(true)
        }.addOnFailureListener { exc ->
            Log.e(TAG, "Error sending message: ${exc.localizedMessage}", exc)
            onComplete?.invoke(false)
        }
    }

    fun listenToUserChats(
        userId: String,
        onResult: (List<ChatConversation>) -> Unit
    ): ListenerRegistration {
        val db = FirebaseFirestore.getInstance()
        return db.collection("chats")
            .whereArrayContains("participants", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "listenToUserChats error: ${error.localizedMessage}", error)
                    onResult(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot == null) {
                    onResult(emptyList())
                    return@addSnapshotListener
                }

                val chats = snapshot.documents.mapNotNull { doc ->
                    try {
                        val chatId = doc.id
                        val participants = (doc.get("participants") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                        val namesRaw = doc.get("participantNames") as? Map<*, *>
                        val participantNames = namesRaw?.entries?.associate { (k, v) -> k.toString() to v.toString() } ?: emptyMap()
                        val phonesRaw = doc.get("participantPhoneNumbers") as? Map<*, *>
                        val participantPhoneNumbers = phonesRaw?.entries?.associate { (k, v) -> k.toString() to v.toString() } ?: emptyMap()

                        ChatConversation(
                            chatId = chatId,
                            participants = participants,
                            participantNames = participantNames,
                            participantPhoneNumbers = participantPhoneNumbers,
                            lastMessage = doc.getString("lastMessage") ?: "",
                            lastTimestamp = doc.getLong("lastTimestamp") ?: System.currentTimeMillis(),
                            itemId = doc.getString("itemId") ?: "",
                            itemTitle = doc.getString("itemTitle") ?: ""
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing chat doc: ${e.localizedMessage}", e)
                        null
                    }
                }.sortedByDescending { it.lastTimestamp }

                onResult(chats)
            }
    }

    fun listenToMessages(
        chatId: String,
        onResult: (List<ChatMessage>) -> Unit
    ): ListenerRegistration {
        val db = FirebaseFirestore.getInstance()
        return db.collection("chats")
            .document(chatId)
            .collection("messages")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "listenToMessages error: ${error.localizedMessage}", error)
                    onResult(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot == null) {
                    onResult(emptyList())
                    return@addSnapshotListener
                }

                val messages = snapshot.documents.mapNotNull { doc ->
                    try {
                        ChatMessage(
                            id = doc.id,
                            chatId = doc.getString("chatId") ?: chatId,
                            senderId = doc.getString("senderId") ?: "",
                            senderName = doc.getString("senderName") ?: "User",
                            receiverId = doc.getString("receiverId") ?: "",
                            text = doc.getString("text") ?: "",
                            timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing message doc: ${e.localizedMessage}", e)
                        null
                    }
                }.sortedBy { it.timestamp }

                onResult(messages)
            }
    }
}
