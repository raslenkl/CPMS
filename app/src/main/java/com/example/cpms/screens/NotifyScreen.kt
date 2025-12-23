// screens/NotifyScreen.kt
package com.example.cpms.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.cpms.R
import com.example.cpms.ui.theme.*
import com.example.cpms.utils.ImageUtils
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat

data class Notification(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "info",
    val createdAt: Timestamp? = null,
    val read: Boolean = false,
    val requestId: String? = null,
    val requestData: Map<String, Any>? = null,
    val processedStatus: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotifyScreen(navController: NavController) {
    var notifications by remember { mutableStateOf<List<Notification>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val db = FirebaseFirestore.getInstance()
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid

    // Load notifications
    fun loadNotifications() {
        if (currentUid == null) {
            loading = false
            error = "Not logged in"
            return
        }

        db.collection("notifications")
            .whereEqualTo("userId", currentUid)
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    error = e.message
                    loading = false
                    return@addSnapshotListener
                }

                notifications = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val data = doc.data ?: return@mapNotNull null
                        Notification(
                            id = doc.id,
                            title = data["title"] as? String ?: "",
                            body = data["body"] as? String ?: "",
                            type = data["type"] as? String ?: "info",
                            createdAt = data["createdAt"] as? Timestamp,
                            read = data["read"] as? Boolean ?: false,
                            requestId = data["requestId"] as? String,
                            requestData = data["requestData"] as? Map<String, Any>,
                            processedStatus = data["processedStatus"] as? String

                        )
                    } catch (ex: Exception) {
                        null
                    }
                } ?: emptyList()

                loading = false
            }
    }

    LaunchedEffect(currentUid) {
        loadNotifications()
    }

    Scaffold(
        containerColor = DashboardBackground,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Notifications", fontWeight = FontWeight.Bold, color = Color.White) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFF4A148C)
                )
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF4A148C)
                    )
                }
                error != null -> {
                    Text(
                        "Error: $error",
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.White
                    )
                }
                notifications.isEmpty() -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("No notifications", fontSize = 18.sp, color = Color.White.copy(alpha = 0.7f))


                    }

                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = notifications,
                            key = { it.id }
                        ) { notification ->
                            NotificationCard(
                                notification = notification,
                                onDelete = {
                                    coroutineScope.launch {
                                        try {
                                            db.collection("notifications")
                                                .document(notification.id)
                                                .delete()
                                                .await()

                                        } catch (e: Exception) {
                                            println("Delete error: ${e.message}")
                                        }
                                    }
                                },
                                onApprove = { requestId, requestData ->
                                    coroutineScope.launch {
                                        try {
                                            approveJoinRequest(requestId, requestData)
                                            db.collection("notifications")
                                                .document(notification.id)
                                                .update("processedStatus", "approved")
                                                .await()
                                        } catch (e: Exception) {
                                            println("Approve error: ${e.message}")
                                        }
                                    }
                                },
                                onReject = { requestId ->
                                    coroutineScope.launch {
                                        try {
                                            rejectJoinRequest(requestId)
                                            db.collection("notifications")
                                                .document(notification.id)
                                                .update("processedStatus", "rejected")
                                                .await()
                                        } catch (e: Exception) {
                                            println("Reject error: ${e.message}")
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationCard(
    notification: Notification,
    onDelete: () -> Unit,
    onApprove: (String, Map<String, Any>) -> Unit,
    onReject: (String) -> Unit
) {
    when {
        notification.type == "join_request" && notification.processedStatus == null -> {
            JoinRequestCard(notification, onDelete, onApprove, onReject)
        }
        notification.processedStatus != null -> {
            ProcessedCard(notification, onDelete)
        }
        else -> {
            RegularCard(notification, onDelete)
        }
    }
}

@Composable
fun JoinRequestCard(
    notification: Notification,
    onDelete: () -> Unit,
    onApprove: (String, Map<String, Any>) -> Unit,
    onReject: (String) -> Unit
) {
    val requestId = notification.requestId ?: return
    val requestData = notification.requestData ?: return
    val firstName = requestData["firstName"] as? String ?: ""
    val lastName = requestData["lastName"] as? String ?: ""
    val email = requestData["email"] as? String ?: ""
    val profilePhotoBase64 = requestData["profilePhoto"] as? String

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profilePhotoBase64.isNullOrBlank()) {
                            val bitmap = remember(profilePhotoBase64) { ImageUtils.base64ToBitmap(profilePhotoBase64) }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Profile",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("New Join Request", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                        Text("$firstName $lastName", color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
                        Text(email, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Close, contentDescription = "Delete", tint = Color.White.copy(alpha = 0.7f))
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onReject(requestId) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF5350)),
                    border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reject")
                }

                Spacer(Modifier.width(12.dp))

                Button(
                    onClick = { onApprove(requestId, requestData) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Approve")
                }
            }
        }
    }
}

@Composable
fun ProcessedCard(notification: Notification, onDelete: () -> Unit) {
    val isApproved = notification.processedStatus == "approved"
    val color = if (isApproved) Color(0xFF4CAF50) else Color(0xFFEF5350)
    val icon = if (isApproved) Icons.Default.CheckCircle else Icons.Default.Cancel

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, tint = color, modifier = Modifier.size(40.dp), contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        if (isApproved) "Request Approved" else "Request Rejected",
                        fontWeight = FontWeight.Bold,
                        color = color,
                        fontSize = 16.sp
                    )
                    Text(
                        notification.body,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Close, contentDescription = "Delete", tint = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
fun RegularCard(notification: Notification, onDelete: () -> Unit) {
    val icon: ImageVector = when (notification.type) {
        "task" -> Icons.Default.Warning
        "approval" -> Icons.Default.CheckCircle
        "assign" -> Icons.Default.Person
        else -> Icons.Default.Notifications
    }

    val timeStr = notification.createdAt?.toDate()?.let { date ->
        val now = Date()
        val diff = now.time - date.time
        when {
            diff < 60_000 -> "Just now"
            diff < 3_600_000 -> "${diff / 60_000}m ago"
            diff < 86_400_000 -> "${diff / 3_600_000}h ago"
            diff < 604_800_000 -> "${diff / 86_400_000}d ago"
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
        }
    } ?: ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF9C27B0),
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(notification.title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(notification.body, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                    if (timeStr.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(timeStr, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Close, contentDescription = "Delete", tint = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}

suspend fun approveJoinRequest(requestId: String, requestData: Map<String, Any>) {
    val db = FirebaseFirestore.getInstance()

    val email = (requestData["email"] as? String)?.trim()?.lowercase()
    val firstName = requestData["firstName"] as? String
    val lastName = requestData["lastName"] as? String
    val contact = requestData["contact"] as? String
    val companyId = requestData["companyId"] as? String
    val profilePhoto = requestData["profilePhoto"] as? String

    // Validation
    if (email == null || firstName == null || lastName == null || companyId == null) {
        println("❌ Missing required fields in requestData")
        throw Exception("Missing required fields")
    }

    println("✅ Starting approval for: $email")
    println("✅ Profile photo exists: ${profilePhoto != null}")
    println("✅ Profile photo length: ${profilePhoto?.length ?: 0}")

    try {
        // Create a secondary Firebase app to avoid logging out the current user
        val secondaryApp = try {
            com.google.firebase.FirebaseApp.getInstance("secondary")
        } catch (e: Exception) {
            val options = com.google.firebase.FirebaseOptions.Builder()
                .setApplicationId(com.google.firebase.FirebaseApp.getInstance().options.applicationId)
                .setApiKey(com.google.firebase.FirebaseApp.getInstance().options.apiKey)
                .setProjectId(com.google.firebase.FirebaseApp.getInstance().options.projectId)
                .build()
            com.google.firebase.FirebaseApp.initializeApp(
                com.google.firebase.FirebaseApp.getInstance().applicationContext,
                options,
                "secondary"
            )
        }

        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)

        // Create user with secondary auth
        val dummyPassword = "TempPass123!@#"
        println("✅ Creating Firebase Auth user...")
        val authResult = secondaryAuth.createUserWithEmailAndPassword(email, dummyPassword).await()
        val uid = authResult.user?.uid ?: throw Exception("Failed to get user ID")

        println("✅ User created with UID: $uid")

        // Build user data map - ALWAYS include all fields
        val userData = hashMapOf<String, Any>(
            "firstName" to firstName,
            "lastName" to lastName,
            "email" to email,
            "role" to "staff",
            "companyId" to companyId,
            "createdAt" to Timestamp.now()
        )

        // Add contact if present
        if (!contact.isNullOrBlank()) {
            userData["contact"] = contact
            println("✅ Added contact: $contact")
        }

        // CRITICAL: Add profile photo if present
        if (!profilePhoto.isNullOrBlank()) {
            userData["profilePhoto"] = profilePhoto
            println("✅ Added profilePhoto to userData (${profilePhoto.length} chars)")
        } else {
            println("⚠️ No profile photo in requestData!")
        }

        // Save user data to Firestore
        println("✅ Saving user document to Firestore...")
        db.collection("users").document(uid).set(userData).await()

        // Verify it was saved
        val savedDoc = db.collection("users").document(uid).get().await()
        val savedPhoto = savedDoc.getString("profilePhoto")
        println("✅ Verified saved document. ProfilePhoto exists: ${savedPhoto != null}")

        if (savedPhoto == null && profilePhoto != null) {
            println("❌ WARNING: Profile photo was NOT saved to Firestore!")
        }

        // Add to company members
        println("✅ Adding to company members...")
        db.collection("companies").document(companyId)
            .collection("members").document(uid)
            .set(
                mapOf(
                    "role" to "staff",
                    "joinedAt" to Timestamp.now()
                )
            ).await()

        // Update join request status
        println("✅ Updating join request status...")
        db.collection("join_requests").document(requestId)
            .update(
                mapOf(
                    "status" to "approved",
                    "approvedAt" to Timestamp.now()
                )
            ).await()

        // Send password reset email
        println("✅ Sending password reset email...")
        secondaryAuth.sendPasswordResetEmail(email).await()

        // Sign out the secondary auth
        secondaryAuth.signOut()

        println("✅ ✅ ✅ Approval completed successfully!")

    } catch (e: Exception) {
        println("❌ ❌ ❌ Approval failed: ${e.message}")
        e.printStackTrace()
        throw e
    }
}

suspend fun rejectJoinRequest(requestId: String) {
    try {
        FirebaseFirestore.getInstance()
            .collection("join_requests")
            .document(requestId)
            .update("status", "rejected")
            .await()
    } catch (e: Exception) {
        println("Reject failed: ${e.message}")
        throw e
    }
}

