# FoodShare

A modern Android food-sharing app built with Kotlin, Jetpack Compose, Firebase, and Google Maps. FoodShare helps users share surplus food, discover available meals or groceries, and connect with others to reduce food waste in a simple and friendly experience.

![Kotlin](https://img.shields.io/badge/Kotlin-1.9%2B-7F52FF?logo=kotlin)
![Android](https://img.shields.io/badge/Android-Jetpack%20Compose-3DDC84?logo=android)
![Firebase](https://img.shields.io/badge/Firebase-Firestore%20%2B%20Auth-FFCA28?logo=firebase)

## Overview

FoodShare is designed to make food sharing effortless and community-driven. Users can:

- post surplus food items
- browse and filter available food posts
- view posts on a map
- manage their own listings
- start conversations with donors or requesters
- receive notifications for new activity

This project is a demonstration app that combines Firebase-backed storage with a polished Compose UI and location-aware features.

## Screenshots

### Login Screen
<img src="docs/screenshots/login.png" width="300" alt="Login screen" />

### Home Feed
<img src="docs/screenshots/home.png" width="300" alt="Home screen" />

### Post Details
<img src="docs/screenshots/post-details.png" width="300" alt="Post details" />

### Map View
<img src="docs/screenshots/map-view.png" width="300" alt="Map view" />

### Chat Screen
<img src="docs/screenshots/chat.png" width="300" alt="Chat screen" />

## Key Features

### Authentication
- Email/password sign in and sign up
- Input validation for account creation
- Built-in demo account for quick testing

### Food Feed
- Browse all food posts in a clean card-based feed
- Switch between list view and map view
- Filter posts by category such as Fruits, Vegetables, Bakery, Meat, Dairy, and more

### Share Food
- Create new food posts with item name, quantity, category, description, and expiry time
- Select pickup location using Google Maps and Places search
- Save posts to Firebase Firestore

### Post Management
- View full post details
- Edit or delete your own posts
- Mark posts as Available or Claimed

### Messaging
- Open conversation threads for food-related chats
- Send messages in a simple chat interface
- Use an in-memory chat repository for demo purposes

### Notifications
- Local notifications for new messages and new food posts
- Notification channel setup for Android 13+

## Tech Stack

- Kotlin
- Jetpack Compose
- Material 3
- Firebase Authentication
- Firebase Firestore
- Google Maps Compose
- Google Play Services Location
- Google Places API

## Project Structure

```text
app/src/main/java/com/example/foodshare
├── MainActivity.kt                # App navigation and main screens
├── MyApplication.kt               # Places SDK initialization
├── data/                          # Models and repositories
│   ├── FoodPost.kt
│   ├── ChatMessage.kt
│   ├── PostRepository.kt
│   └── InMemoryChatRepository.kt
├── ui/                            # Screens and reusable UI components
│   ├── FoodPostCard.kt
│   ├── PostDetailsScreen.kt
│   ├── EditPostScreen.kt
│   ├── ProfileScreen.kt
│   ├── LocationPickerScreen.kt
│   └── ChatScreen.kt
├── utils/                         # Notification helpers
└── viewmodel/                     # Post state and logic
```

## How It Works

1. The app launches in `MainActivity.kt` and routes users to login or home based on authentication state.
2. The home screen fetches food posts from Firestore and displays them in list or map mode.
3. Users can share new food listings by filling out the post form and choosing a pickup location.
4. Clicking a post opens its details page, where owners can edit, delete, or mark it as claimed.
5. The chat feature allows users to communicate about a listed food item.

## Demo Credentials

For quick testing, use:

- Email: `test@foodshare.com`
- Password: `123456`

## Getting Started

1. Open the project in Android Studio.
2. Sync Gradle files.
3. Connect the app to your Firebase project.
4. Ensure the Google Maps and Places API keys are configured.
5. Run the app on an Android emulator or device.

## Notes

- The chat system is currently in-memory for demonstration purposes.
- Food posts are stored in Firebase Firestore.
- Location and notification permissions are handled in the app for a smoother Android experience.

## Future Improvements

- add real-time chat persistence with Firestore
- support image uploads for food posts
- add push notifications with Firebase Cloud Messaging
- improve search and sorting for food listings

## Summary

FoodShare is a polished Android app that demonstrates how a community food-sharing platform can work using modern Android development tools. It combines authentication, location, posting, messaging, and notifications into one cohesive user experience.
