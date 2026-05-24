package com.example.foodshare.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.foodshare.data.FoodPost
import com.example.foodshare.viewmodel.PostViewModel
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

suspend fun getPost(postId: String): FoodPost? {
    val doc = Firebase.firestore.collection("food_posts").document(postId).get().await()
    return doc.toObject(FoodPost::class.java)
}

fun getConversationId(userId1: String, userId2: String): String {
    return if (userId1 < userId2) {
        "${userId1}_${userId2}"
    } else {
        "${userId2}_${userId1}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailsScreen(navController: NavController, postId: String?, postViewModel: PostViewModel = viewModel()) {
    var post by remember { mutableStateOf<FoodPost?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val currentUser = Firebase.auth.currentUser
    val scope = rememberCoroutineScope()
    var isNavigating by remember { mutableStateOf(false) }

    LaunchedEffect(postId) {
        if (postId != null) {
            post = getPost(postId)
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Post Details", fontWeight = FontWeight.Bold) },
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
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val currentPost = post
            if (currentPost != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp)
                ) {
                    FoodPostCard(post = currentPost, onClick = {})
                    Spacer(modifier = Modifier.height(16.dp))

                    if (currentUser != null && currentUser.uid == currentPost.userId) {
                        // User is the owner of the post
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Button(onClick = { navController.navigate("edit_post/${currentPost.id}") }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Edit")
                            }
                            Button(onClick = {
                                scope.launch {
                                    postViewModel.deletePost(currentPost.id)
                                    navController.popBackStack()
                                }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete")
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Delete")
                            }
                            Button(onClick = {
                                val newStatus = if (currentPost.status == "Available") "Claimed" else "Available"
                                val updatedPost = currentPost.copy(status = newStatus)
                                scope.launch {
                                    postViewModel.updatePost(updatedPost)
                                    post = updatedPost // Update local state
                                }
                            }) {
                                Text(if (currentPost.status == "Available") "Mark as Claimed" else "Mark as Available")
                            }
                        }
                    } else {
                        // User is not the owner
                        Button(onClick = {
                            val conversationId = getConversationId(currentUser!!.uid, currentPost.userId)
                            // Get the donor's name from the post (the person we're chatting with)
                            val donorName = currentPost.userName.ifBlank { "Donor" }
                            // URL encode parameters to handle spaces and special characters
                            val encodedFoodName = URLEncoder.encode(currentPost.foodName, StandardCharsets.UTF_8.toString()).replace("+", "%20")
                            val encodedDonorName = URLEncoder.encode(donorName, StandardCharsets.UTF_8.toString()).replace("+", "%20")
                            navController.navigate("chat/$conversationId/$encodedFoodName/$encodedDonorName")
                        }) {
                            Text("Chat with donor")
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Post not found.")
                }
            }
        }
    }
}