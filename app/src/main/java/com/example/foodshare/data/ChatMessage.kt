package com.example.foodshare.data

data class ChatMessage(
    val conversationId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val message: String = "",
    val timestamp: Long = 0L,
    val foodName: String = "",
    val senderName: String = "",
    val receiverName: String = ""
)