// screens/TaskDetailScreen.kt
package com.example.cpms.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.cpms.ui.theme.*
import com.example.cpms.utils.ImageUtils
import com.example.cpms.utils.NotificationHelper.sendPushNotification
import com.example.cpms.utils.ProgressCalculator
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

data class TaskComment(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val text: String = "",
    val createdAt: Timestamp? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    navController: NavController,
    companyId: String,
    projectId: String,
    taskId: String
) {
    var task by remember { mutableStateOf<StaffTask?>(null) }
    var comments by remember { mutableStateOf<List<TaskComment>>(emptyList()) }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var newComment by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("todo") }
    var selectedProgress by remember { mutableStateOf(0) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid
    val db = FirebaseFirestore.getInstance()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let {
            scope.launch {
                try {
                    val base64 = ImageUtils.uriToBase64(context, it)
                    if (base64 != null) {
                        val updatedPhotos = photos + base64
                        db.collection("companies").document(companyId)
                            .collection("projects").document(projectId)
                            .collection("tasks").document(taskId)
                            .update("photos", updatedPhotos)
                            .await()
                    }
                } catch (e: Exception) {
                    println("Error uploading photo: ${e.message}")
                }
            }
        }
    }

    LaunchedEffect(companyId, projectId, taskId) {
        // Load task data
        db.collection("companies").document(companyId)
            .collection("projects").document(projectId)
            .collection("tasks").document(taskId)
            .addSnapshotListener { taskSnapshot, error ->
                if (error != null) {
                    loading = false
                    return@addSnapshotListener
                }

                if (taskSnapshot != null && taskSnapshot.exists()) {
                    scope.launch {
                        val projectDoc = db.collection("companies").document(companyId)
                            .collection("projects").document(projectId).get().await()
                        val projectTitle = projectDoc.getString("title") ?: "Project"

                        task = StaffTask(
                            id = taskSnapshot.id,
                            projectId = projectId,
                            projectTitle = projectTitle,
                            title = taskSnapshot.getString("title") ?: "",
                            description = taskSnapshot.getString("description") ?: "",
                            status = taskSnapshot.getString("status") ?: "todo",
                            progress = (taskSnapshot.getLong("progress") ?: 0).toInt(),
                            dueDate = taskSnapshot.getTimestamp("dueDate"),
                            createdAt = taskSnapshot.getTimestamp("createdAt")
                        )
                        selectedStatus = task?.status ?: "todo"
                        selectedProgress = task?.progress ?: 0
                        photos = (taskSnapshot.get("photos") as? List<String>) ?: emptyList()
                    }
                }
                loading = false
            }

        // Load comments
        db.collection("companies").document(companyId)
            .collection("projects").document(projectId)
            .collection("tasks").document(taskId)
            .collection("comments")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.ASCENDING)
            .addSnapshotListener { commentSnapshot, error ->
                if (error != null) return@addSnapshotListener

                if (commentSnapshot != null) {
                    comments = commentSnapshot.documents.mapNotNull { doc ->
                        try {
                            TaskComment(
                                id = doc.id,
                                userId = doc.getString("userId") ?: "",
                                userName = doc.getString("userName") ?: "Unknown",
                                text = doc.getString("text") ?: "",
                                createdAt = doc.getTimestamp("createdAt")
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                }
            }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Task Details", color = MaterialTheme.colorScheme.onPrimary) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { padding ->
        if (loading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (task == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Task not found", color = MaterialTheme.colorScheme.onSurface)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // TASK INFO CARD
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Project badge
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    task!!.projectTitle,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                                )
                            }

                            Spacer(Modifier.height(12.dp))

                            Text(
                                task!!.title,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(Modifier.height(8.dp))

                            if (task!!.description.isNotEmpty()) {
                                Text(
                                    task!!.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                            }

                            task!!.dueDate?.toDate()?.let { date ->
                                Spacer(Modifier.height(12.dp))
                                val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                                val isOverdue = date.before(Date()) && task!!.status != "done"
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Due: ${formatter.format(date)}",
                                        color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                // UPDATE PROGRESS CARD
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Update Progress",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(Modifier.height(16.dp))

                            // Status dropdown
                            Text("Status", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))

                            var statusExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = statusExpanded,
                                onExpandedChange = { statusExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = when (selectedStatus) {
                                        "todo" -> "To Do"
                                        "in_progress" -> "In Progress"
                                        "done" -> "Done"
                                        else -> "Unknown"
                                    },
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = statusExpanded,
                                    onDismissRequest = { statusExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("To Do") },
                                        onClick = {
                                            selectedStatus = "todo"
                                            selectedProgress = 0 // Auto-set to 0%
                                            statusExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("In Progress") },
                                        onClick = {
                                            selectedStatus = "in_progress"
                                            if (selectedProgress == 0 || selectedProgress == 100) {
                                                selectedProgress = 50 // Auto-set to 50% if coming from 0 or 100
                                            }
                                            statusExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Done") },
                                        onClick = {
                                            selectedStatus = "done"
                                            selectedProgress = 100 // Auto-set to 100%
                                            statusExpanded = false
                                        }
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            // Progress slider
                            Text(
                                "Progress: $selectedProgress%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Slider(
                                value = selectedProgress.toFloat(),
                                onValueChange = { newProgress ->
                                    selectedProgress = newProgress.toInt()

                                    // Auto-update status based on progress
                                    selectedStatus = when {
                                        newProgress >= 100f -> "done"
                                        newProgress > 0f -> "in_progress"
                                        else -> "todo"
                                    }
                                },
                                valueRange = 0f..100f,
                                steps = 19,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.tertiary
                                )
                            )

                            Spacer(Modifier.height(16.dp))

                            Button(
                                onClick = {
                                    scope.launch {
                                        try {
                                            val wasCompleted = task?.status == "done"
                                            val isNowCompleted = selectedStatus == "done"

                                            // Update task
                                            db.collection("companies").document(companyId)
                                                .collection("projects").document(projectId)
                                                .collection("tasks").document(taskId)
                                                .update(
                                                    mapOf(
                                                        "status" to selectedStatus,
                                                        "progress" to selectedProgress
                                                    )
                                                ).await()
                                            ProgressCalculator.calculateAndUpdate(companyId, projectId)

                                            // Send notification to owner if task is completed
                                            if (!wasCompleted && isNowCompleted) {
                                                sendTaskCompletionNotification(
                                                    companyId = companyId,
                                                    projectId = projectId,
                                                    taskId = taskId,
                                                    taskTitle = task?.title ?: "Task",
                                                    staffUid = currentUid ?: ""
                                                )
                                            }

                                            android.widget.Toast.makeText(
                                                context,
                                                "Task updated successfully",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()

                                        } catch (e: Exception) {
                                            android.widget.Toast.makeText(
                                                context,
                                                "Error: ${e.message}",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                            ) {
                                Text("Save Changes", color = MaterialTheme.colorScheme.onTertiary)
                            }
                        }
                    }
                }


                // PHOTOS SECTION
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Photos (${photos.size})",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(onClick = { imagePicker.launch("image/*") }) {
                                    Icon(Icons.Default.AddAPhoto, tint = MaterialTheme.colorScheme.primary, contentDescription = "Add Photo")
                                }
                            }

                            if (photos.isEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("No photos yet", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Spacer(Modifier.height(12.dp))
                                photos.chunked(3).forEach { rowPhotos ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowPhotos.forEach { base64 ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                                            ) {
                                                val bitmap = remember(base64) { ImageUtils.base64ToBitmap(base64) }
                                                if (bitmap != null) {
                                                    Image(
                                                        bitmap = bitmap.asImageBitmap(),
                                                        contentDescription = null,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }
                                            }
                                        }
                                        // Fill empty spaces in row
                                        repeat(3 - rowPhotos.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                        }
                    }
                }

                // COMMENTS SECTION
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Comments (${comments.size})",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(Modifier.height(16.dp))

                            // Add comment field
                            OutlinedTextField(
                                value = newComment,
                                onValueChange = { newComment = it },
                                placeholder = { Text("Add a comment...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            if (newComment.isNotBlank() && currentUid != null) {
                                                scope.launch {
                                                    try {
                                                        val userDoc = db.collection("users").document(currentUid).get().await()
                                                        val userName = "${userDoc.getString("firstName")} ${userDoc.getString("lastName")}"

                                                        db.collection("companies").document(companyId)
                                                            .collection("projects").document(projectId)
                                                            .collection("tasks").document(taskId)
                                                            .collection("comments")
                                                            .add(
                                                                mapOf(
                                                                    "userId" to currentUid,
                                                                    "userName" to userName,
                                                                    "text" to newComment,
                                                                    "createdAt" to Timestamp.now()
                                                                )
                                                            ).await()
                                                        newComment = ""
                                                    } catch (e: Exception) {
                                                        println("Error adding comment: ${e.message}")
                                                    }
                                                }
                                            }
                                        },
                                        enabled = newComment.isNotBlank()
                                    ) {
                                        Icon(Icons.Default.Send, tint = MaterialTheme.colorScheme.primary, contentDescription = "Send")
                                    }
                                }
                            )

                            Spacer(Modifier.height(16.dp))

                            // Comments list
                            if (comments.isEmpty()) {
                                Text("No comments yet", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                // Individual comment items
                items(comments, key = { it.id }) { comment ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF3A3A3A)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    comment.userName,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                comment.createdAt?.toDate()?.let { date ->
                                    val formatter = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
                                    Text(
                                        formatter.format(date),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                comment.text,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                // Bottom padding
                item {
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

// Add this function at the bottom of the file (outside @Composable)
suspend fun sendTaskCompletionNotification(
    companyId: String,
    projectId: String,
    taskId: String,
    taskTitle: String,
    staffUid: String
) {
    try {
        // Get staff name
        val staffDoc = FirebaseFirestore.getInstance()
            .collection("users")
            .document(staffUid)
            .get()
            .await()
        val staffName = "${staffDoc.getString("firstName")} ${staffDoc.getString("lastName")}"

        // Get project name
        val projectDoc = FirebaseFirestore.getInstance()
            .collection("companies")
            .document(companyId)
            .collection("projects")
            .document(projectId)
            .get()
            .await()
        val projectTitle = projectDoc.getString("title") ?: "Project"

        // Get owner ID
        val companyDoc = FirebaseFirestore.getInstance()
            .collection("companies")
            .document(companyId)
            .get()
            .await()
        val ownerId = companyDoc.getString("ownerId") ?: return

        // Create notification
        FirebaseFirestore.getInstance()
            .collection("notifications")
            .add(
                hashMapOf(
                    "userId" to ownerId,
                    "title" to "Task Completed ✅",
                    "body" to "$staffName completed '$taskTitle' in $projectTitle",
                    "type" to "task_completed",
                    "createdAt" to com.google.firebase.Timestamp.now(),
                    "read" to false,
                    "taskId" to taskId,
                    "projectId" to projectId,
                    "staffUid" to staffUid
                )
            )
            .await()
        CoroutineScope(Dispatchers.IO).launch {
            println("tried to send pop up")
            sendPushNotification(
                userId = ownerId,
                title = "Task Completed",
                body = "$staffName completed '$taskTitle'",
                type = "task",
                projectId = projectId,
                taskId = taskId
            )
        }
    } catch (e: Exception) {
        println("Error sending notification: ${e.message}")
    }
}