package com.example.foodshare.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PostRepository {
    private val db = FirebaseFirestore.getInstance()
    private val postsCollection = db.collection("food_posts")

    suspend fun addPost(post: FoodPost) {
        postsCollection.document(post.id).set(post).await()
    }

    suspend fun getPost(postId: String): FoodPost? {
        return postsCollection.document(postId).get().await().toObject(FoodPost::class.java)
    }

    suspend fun getAllPosts(): List<FoodPost> {
        val allPosts = postsCollection.orderBy("timestamp", Query.Direction.DESCENDING).get().await().toObjects(FoodPost::class.java)
        
        // Filter out expired posts
        val currentTime = System.currentTimeMillis()
        return allPosts.filter { post ->
            !isPostExpired(post.expiryTime, currentTime)
        }
    }
    
    private fun isPostExpired(expiryTimeString: String, currentTime: Long): Boolean {
        return try {
            // Parse the expiry time string "DD/MM/YYYY HH:MM"
            val dateFormat = SimpleDateFormat("d/M/yyyy HH:mm", Locale.getDefault())
            val expiryDate = dateFormat.parse(expiryTimeString)
            
            if (expiryDate != null) {
                expiryDate.time < currentTime
            } else {
                false // If parsing fails, don't filter out
            }
        } catch (e: Exception) {
            false // If parsing fails, don't filter out
        }
    }

    suspend fun updatePost(post: FoodPost) {
        postsCollection.document(post.id).set(post).await()
    }

    suspend fun deletePost(postId: String) {
        postsCollection.document(postId).delete().await()
    }
}