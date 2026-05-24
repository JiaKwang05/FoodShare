package com.example.foodshare.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.foodshare.data.ChatMessage
import com.example.foodshare.data.InMemoryChatRepository
import com.example.foodshare.ui.theme.Green500
import com.example.foodshare.ui.theme.Orange500
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.example.foodshare.utils.NotificationHelper
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(navController: NavController, conversationId: String, foodName: String, initialOtherUserName: String = "User") {
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var newMessage by remember { mutableStateOf("") }
    val currentUser = Firebase.auth.currentUser
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var isNavigating by remember { mutableStateOf(false) }
    var otherUserName by remember { mutableStateOf(initialOtherUserName) }
    var otherUserEmail by remember { mutableStateOf("") }
    val db = Firebase.firestore
    
    // Get other user details from messages if name not provided via navigation
    LaunchedEffect(conversationId, currentUser) {
        if (currentUser != null && otherUserName == "User") {
            val userIds = conversationId.split("_")
            val otherUserId = userIds.find { it != currentUser.uid }
            if (otherUserId != null && otherUserId.isNotEmpty()) {
                // Get the other user's name from their messages
                val conversationMessages = InMemoryChatRepository.getMessagesForConversation(conversationId)
                val otherUserMessage = conversationMessages.find { it.senderId == otherUserId }
                if (otherUserMessage != null) {
                    otherUserName = otherUserMessage.senderName
                    android.util.Log.d("ChatScreen", "Loaded user name from messages: $otherUserName")
                }
            }
        }
    }
    
    // Initial load of messages
    LaunchedEffect(conversationId) {
        messages = InMemoryChatRepository.getMessagesForConversation(conversationId)
    }
    
    // Load messages from in-memory repository (for demo purposes - works across accounts)
    LaunchedEffect(Unit) {
        // Listen for message updates continuously
        InMemoryChatRepository.messages.collect {
            messages = InMemoryChatRepository.getMessagesForConversation(conversationId)
            
            // Show notification for new messages from other users
            if (messages.isNotEmpty() && currentUser != null) {
                val lastMessage = messages.last()
                if (lastMessage.senderId != currentUser.uid) {
                    NotificationHelper.showMessageNotification(
                        context = context,
                        senderName = otherUserName,
                        message = lastMessage.message
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // User avatar
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Green500),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = "User",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        // User details
                        Column {
                            Text(
                                text = otherUserName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (otherUserEmail.isNotEmpty()) {
                                Text(
                                    text = otherUserEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                )
                            } else {
                                Text(
                                    text = "About: $foodName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { 
                            if (!isNavigating) {
                                isNavigating = true
                                navController.popBackStack()
                            }
                        },
                        enabled = !isNavigating
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Chat info banner
            if (messages.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFF3E0)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Orange500),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = otherUserName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF212121)
                                )
                                if (otherUserEmail.isNotEmpty()) {
                                    Text(
                                        text = otherUserEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF757575)
                                    )
                                }
                                Text(
                                    text = "Food Item: $foodName",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Orange500,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Divider(color = Color(0xFFFFCC80))
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        Text(
                            text = "💬 Start your conversation about this food item",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF757575),
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            }
            
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                reverseLayout = true
            ) {
                items(messages.reversed()) { message ->
                    MessageBubble(
                        message = message,
                        isMyMessage = message.senderId == currentUser?.uid,
                        senderName = if (message.senderId == currentUser?.uid) "You" else otherUserName
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newMessage,
                    onValueChange = { newMessage = it },
                    label = { Text("Type a message") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    shape = MaterialTheme.shapes.medium
                )
                IconButton(onClick = {
                    if (newMessage.isNotBlank() && currentUser != null) {
                        val messageToSend = newMessage.trim()
                        newMessage = ""
                        
                        scope.launch {
                            try {
                                val userIds = conversationId.split("_")
                                val receiverId = userIds.find { it != currentUser.uid } ?: ""
                                
                                if (receiverId.isEmpty()) {
                                    Toast.makeText(context, "Invalid conversation", Toast.LENGTH_SHORT).show()
                                    return@launch
                                }
                                
                                // Get current user's name (from email or Firebase Auth display name)
                                val senderName = currentUser.displayName ?: currentUser.email?.substringBefore('@') ?: "User"
                                
                                // Create message object for in-memory storage (demo mode)
                                val message = ChatMessage(
                                    conversationId = conversationId,
                                    senderId = currentUser.uid,
                                    receiverId = receiverId,
                                    message = messageToSend,
                                    timestamp = System.currentTimeMillis(),
                                    foodName = foodName,
                                    senderName = senderName,
                                    receiverName = otherUserName
                                )
                                
                                // Add to in-memory repository
                                InMemoryChatRepository.addMessage(message)
                                
                                Toast.makeText(context, "Message sent (demo mode)", Toast.LENGTH_SHORT).show()
                                
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                newMessage = messageToSend
                            }
                        }
                    }
                }) {
                    Icon(Icons.Default.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: ChatMessage, isMyMessage: Boolean, senderName: String) {
    val dateFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val timeString = dateFormat.format(Date(message.timestamp))
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = if (isMyMessage) Arrangement.End else Arrangement.Start
    ) {
        if (!isMyMessage) {
            // Avatar for other user
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Green500),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = senderName.firstOrNull()?.uppercase() ?: "U",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        
        Column(
            horizontalAlignment = if (isMyMessage) Alignment.End else Alignment.Start,
            modifier = Modifier.fillMaxWidth(0.75f)
        ) {
            // Sender name (for received messages)
            if (!isMyMessage) {
                Text(
                    text = senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
            }
            
            // Message bubble
            Card(
                shape = RoundedCornerShape(
                    topStart = if (isMyMessage) 16.dp else 4.dp,
                    topEnd = if (isMyMessage) 4.dp else 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isMyMessage) Orange500 else Green500
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = message.message,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // Timestamp
                    Text(
                        text = timeString,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
        
        if (isMyMessage) {
            Spacer(modifier = Modifier.width(8.dp))
            // Avatar for current user
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Orange500),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = senderName.firstOrNull()?.uppercase() ?: "Y",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
