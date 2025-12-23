// utils/FCMManager.kt
package com.example.cpms.utils

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

object FCMManager {

    /**
     * Initialize FCM and save token to Firestore
     */
    suspend fun initializeFCM() {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            println("FCM Token obtained: $token")

            // Save token to Firestore
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (uid != null) {
                FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(uid)
                    .update("fcmToken", token)
                    .await()
                println("FCM token saved to Firestore for user: $uid")
            }
        } catch (e: Exception) {
            println("Error initializing FCM: ${e.message}")
        }
    }

    /**
     * Subscribe to topic for company-wide notifications
     */
    suspend fun subscribeToCompanyTopic(companyId: String) {
        try {
            FirebaseMessaging.getInstance()
                .subscribeToTopic("company_$companyId")
                .await()
            println("Subscribed to company topic: company_$companyId")
        } catch (e: Exception) {
            println("Error subscribing to topic: ${e.message}")
        }
    }

    /**
     * Unsubscribe from topic
     */
    suspend fun unsubscribeFromCompanyTopic(companyId: String) {
        try {
            FirebaseMessaging.getInstance()
                .unsubscribeFromTopic("company_$companyId")
                .await()
            println("Unsubscribed from company topic: company_$companyId")
        } catch (e: Exception) {
            println("Error unsubscribing from topic: ${e.message}")
        }
    }
}

/**
 * Composable to request notification permission (Android 13+)
 */
@Composable
fun RequestNotificationPermission(
    onPermissionResult: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true // Permission not needed for Android 12 and below
            }
        )
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        onPermissionResult(isGranted)

        if (isGranted) {
            println("Notification permission granted")
        } else {
            println("Notification permission denied")
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onPermissionResult(true)
        }
    }
}