package com.example.foodshare

import android.app.Application
import com.google.android.libraries.places.api.Places

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize the Places SDK
        if (!Places.isInitialized()) {
            val apiKey = "AIzaSyB-XpMpeIgySNIlM0mYvo9ekWlN00BWeNM" // Replace with your actual API key if needed
            Places.initialize(applicationContext, apiKey)
        }
    }
}
