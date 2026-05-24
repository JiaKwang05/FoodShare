package com.example.foodshare.data

import java.util.UUID

data class FoodPost(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val userName: String = "",
    val foodName: String = "",
    val quantity: String = "",
    val description: String = "",
    val expiryTime: String = "",
    val pickupLocation: String = "",
    val category: String = "Other",
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "Available"
)