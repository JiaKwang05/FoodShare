package com.example.foodshare.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.foodshare.MainActivity
import com.example.foodshare.R

object NotificationHelper {
    private const val CHANNEL_ID_MESSAGES = "food_share_messages"
    private const val CHANNEL_ID_POSTS = "food_share_posts"
    private const val NOTIFICATION_ID_MESSAGE = 1001
    private const val NOTIFICATION_ID_POST = 1002

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Messages channel
            val messageChannel = NotificationChannel(
                CHANNEL_ID_MESSAGES,
                "Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for new messages"
            }

            // Posts channel
            val postChannel = NotificationChannel(
                CHANNEL_ID_POSTS,
                "New Posts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for new food posts nearby"
            }

            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(messageChannel)
            notificationManager.createNotificationChannel(postChannel)
        }
    }

    fun showMessageNotification(context: Context, senderName: String, message: String) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID_MESSAGES)
                .setSmallIcon(android.R.drawable.ic_dialog_email)
                .setContentTitle("New message from $senderName")
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_MESSAGE, notification)
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }

    fun showNewPostNotification(context: Context, foodName: String, location: String) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID_POSTS)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("New Food Available!")
                .setContentText("$foodName near $location")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_POST, notification)
        } catch (e: SecurityException) {
            // Permission not granted
        }
    }
}
