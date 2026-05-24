package com.example.foodshare.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * In-memory chat repository for demonstration purposes.
 * Messages persist only during app runtime - perfect for demos without database.
 */
object InMemoryChatRepository {
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages
    
    fun addMessage(message: ChatMessage) {
        val currentMessages = _messages.value.toMutableList()
        currentMessages.add(message)
        _messages.value = currentMessages
        android.util.Log.d("InMemoryChatRepository", "Message added. Total messages: ${currentMessages.size}")
        android.util.Log.d("InMemoryChatRepository", "ConversationId: ${message.conversationId}, From: ${message.senderId}, To: ${message.receiverId}")
    }
    
    fun getMessagesForConversation(conversationId: String): List<ChatMessage> {
        return _messages.value.filter { it.conversationId == conversationId }
            .sortedBy { it.timestamp }
    }
    
    fun getConversations(userId: String): List<ConversationPreview> {
        android.util.Log.d("InMemoryChatRepository", "Getting conversations for user: $userId")
        android.util.Log.d("InMemoryChatRepository", "Total messages in memory: ${_messages.value.size}")
        
        val userMessages = _messages.value.filter { 
            it.senderId == userId || it.receiverId == userId 
        }
        
        android.util.Log.d("InMemoryChatRepository", "User messages found: ${userMessages.size}")
        
        val conversationMap = userMessages.groupBy { it.conversationId }
        
        val previews = conversationMap.mapNotNull { (conversationId, messages) ->
            val lastMessage = messages.maxByOrNull { it.timestamp }
            lastMessage?.let {
                val otherUserId = if (it.senderId == userId) it.receiverId else it.senderId
                // Get the other user's name - if they're the sender, use senderName, else use receiverName
                val otherUserName = if (it.senderId == otherUserId) {
                    it.senderName
                } else {
                    it.receiverName
                }.ifBlank { "User" }
                android.util.Log.d("InMemoryChatRepository", "Creating preview for conversation: $conversationId with user: $otherUserId, name: $otherUserName")
                ConversationPreview(
                    conversationId = conversationId,
                    otherUserId = otherUserId,
                    lastMessage = it.message,
                    lastTimestamp = it.timestamp,
                    foodName = it.foodName,
                    otherUserName = otherUserName
                )
            }
        }.sortedByDescending { it.lastTimestamp }
        
        android.util.Log.d("InMemoryChatRepository", "Returning ${previews.size} conversation previews")
        return previews
    }
    
    fun clearAll() {
        _messages.value = emptyList()
    }
}

data class ConversationPreview(
    val conversationId: String,
    val otherUserId: String,
    val lastMessage: String,
    val lastTimestamp: Long,
    val foodName: String,
    val otherUserName: String
)
