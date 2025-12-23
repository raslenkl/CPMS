// utils/NotificationHelper.kt
package com.example.cpms.utils

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
object NotificationHelper {

    /**
     * Send notification when a task is assigned to staff
     */
    suspend fun sendTaskAssignmentNotification(
        userId: String,
        projectTitle: String,
        taskTitle: String,
        projectId: String,
        taskId: String
    ) {
        try {
            FirebaseFirestore.getInstance()
                .collection("notifications")
                .add(
                    mapOf(
                        "userId" to userId,
                        "title" to "New Task Assigned",
                        "body" to "You've been assigned to '$taskTitle' in project '$projectTitle'",
                        "type" to "assign",
                        "createdAt" to Timestamp.now(),
                        "read" to false,
                        "projectId" to projectId,
                        "taskId" to taskId
                    )
                ).await()
            // Send push notification
            sendPushNotification(
                userId = userId,
                title = "New Task Assigned",
                body = "You've been assigned to '$taskTitle' in project '$projectTitle'",
                type = "assign",
                projectId = projectId,
                taskId = taskId
            )
        } catch (e: Exception) {
            println("Error sending notification: ${e.message}")
        }
    }

    /**
     * Send notification when task status changes
     */
    suspend fun sendTaskUpdateNotification(
        userId: String,
        taskTitle: String,
        newStatus: String,
        projectId: String,
        taskId: String
    ) {
        try {
            val statusText = when (newStatus) {
                "todo" -> "moved to To Do"
                "in_progress" -> "marked as In Progress"
                "done" -> "marked as Done"
                else -> "updated"
            }

            FirebaseFirestore.getInstance()
                .collection("notifications")
                .add(
                    mapOf(
                        "userId" to userId,
                        "title" to "Task Updated",
                        "body" to "'$taskTitle' has been $statusText",
                        "type" to "task",
                        "createdAt" to Timestamp.now(),
                        "read" to false,
                        "projectId" to projectId,
                        "taskId" to taskId
                    )
                ).await()
            // Send push notification
            sendPushNotification(
                userId = userId,
                title = "Task Updated",
                body = "'$taskTitle' has been $statusText",
                type = "task",
                projectId = projectId,
                taskId = taskId
            )
        } catch (e: Exception) {
            println("Error sending notification: ${e.message}")
        }
    }

    /**
     * Send notification when a comment is added to a task
     */
    suspend fun sendCommentNotification(
        userId: String,
        commenterName: String,
        taskTitle: String,
        commentText: String,
        projectId: String,
        taskId: String
    ) {
        try {
            val preview = if (commentText.length > 50) {
                commentText.substring(0, 50) + "..."
            } else {
                commentText
            }

            FirebaseFirestore.getInstance()
                .collection("notifications")
                .add(
                    mapOf(
                        "userId" to userId,
                        "title" to "$commenterName commented on '$taskTitle'",
                        "body" to preview,
                        "type" to "task",
                        "createdAt" to Timestamp.now(),
                        "read" to false,
                        "projectId" to projectId,
                        "taskId" to taskId
                    )
                ).await()
            sendPushNotification(
                userId = userId,
                title = "$commenterName commented",
                body = "On '$taskTitle': $preview",
                type = "task",
                projectId = projectId,
                taskId = taskId
            )
        } catch (e: Exception) {
            println("Error sending notification: ${e.message}")
        }
    }
    public suspend fun sendPushNotification(
        userId: String,
        title: String,
        body: String,
        type: String,
        projectId: String?,
        taskId: String?
    ) {
        try {
            // Get user's FCM token
            val userDoc = FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .await()

            val fcmToken = userDoc.getString("fcmToken")

            if (fcmToken.isNullOrBlank()) {
                println("No FCM token found for user $userId")
                return
            }

            // Build notification data
            val notificationData = mutableMapOf(
                "title" to title,
                "body" to body,
                "type" to type
            )

            projectId?.let { notificationData["projectId"] = it }
            taskId?.let { notificationData["taskId"] = it }

            // Note: Actual FCM sending requires server-side implementation
            // This is just the client-side token management
            // You'll need to implement a Cloud Function or backend API to send FCM messages

            println("Push notification prepared for token: $fcmToken")
            println("Data: $notificationData")

        } catch (e: Exception) {
            println("Error sending push notification: ${e.message}")
        }
    }
}
