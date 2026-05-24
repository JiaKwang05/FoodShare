package com.example.foodshare.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodshare.data.FoodPost
import com.example.foodshare.data.PostRepository
import com.example.foodshare.utils.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class PostViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PostRepository()
    private val context = application.applicationContext

    private val _posts = MutableStateFlow<List<FoodPost>>(emptyList())
    val posts: StateFlow<List<FoodPost>> = _posts

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _selectedPost = MutableStateFlow<FoodPost?>(null)
    val selectedPost: StateFlow<FoodPost?> = _selectedPost

    fun getPostById(postId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _selectedPost.value = repository.getPost(postId)
            _isLoading.value = false
        }
    }

    fun clearSelectedPost() {
        _selectedPost.value = null
    }

    fun addPost(post: FoodPost) {
        viewModelScope.launch {
            repository.addPost(post)
            
            // Show notification for new post
            NotificationHelper.showNewPostNotification(
                context,
                post.foodName,
                post.pickupLocation
            )
            
            fetchAllPosts()
        }
    }

    fun fetchAllPosts() {
        viewModelScope.launch {
            _isLoading.value = true
            _posts.value = repository.getAllPosts()
            _isLoading.value = false
        }
    }

    fun updatePost(post: FoodPost) {
        viewModelScope.launch {
            repository.updatePost(post)
            fetchAllPosts()
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
            fetchAllPosts()
        }
    }
}