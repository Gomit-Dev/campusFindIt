package com.example.campusfindit.data

data class ChatMessage(
    val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val receiverId: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class ChatConversation(
    val chatId: String = "",
    val participants: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantPhoneNumbers: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastTimestamp: Long = System.currentTimeMillis(),
    val itemId: String = "",
    val itemTitle: String = ""
)
