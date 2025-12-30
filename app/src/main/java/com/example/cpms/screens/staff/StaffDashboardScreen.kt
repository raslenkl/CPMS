// screens/StaffDashboardScreen.kt
package com.example.cpms.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.cpms.NoInternetBanner
import com.example.cpms.R
import com.example.cpms.navigation.Screen
import com.example.cpms.ui.theme.*
import com.example.cpms.utils.ImageUtils
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

data class StaffTask(
    val id: String = "",
    val projectId: String = "",
    val projectTitle: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = "todo",
    val progress: Int = 0,
    val dueDate: Timestamp? = null,
    val priority: String = "medium",
    val createdAt: Timestamp? = null

)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDashboardScreen(navController: NavController) {
    var userName by remember { mutableStateOf("Staff") }
    var profilePhoto by remember { mutableStateOf<String?>(null) }
    var tasks by remember { mutableStateOf<List<StaffTask>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selectedFilter by remember { mutableStateOf("all") }
    var companyId by remember { mutableStateOf<String?>(null) }

    val currentUid = FirebaseAuth.getInstance().currentUser?.uid

    NoInternetBanner()

    LaunchedEffect(currentUid) {
        if (currentUid == null) {
            loading = false
            return@LaunchedEffect
        }

        // Get user info and company ID
        val userDoc = FirebaseFirestore.getInstance()
            .collection("users")
            .document(currentUid)
            .get()
            .await()

        val firstName = userDoc.getString("firstName") ?: ""
        val lastName = userDoc.getString("lastName") ?: ""
        userName = "$firstName $lastName".trim().ifEmpty { "Staff" }
        profilePhoto = userDoc.getString("profilePhoto")
        companyId = userDoc.getString("companyId")

        if (companyId == null) {
            loading = false
            return@LaunchedEffect
        }

        // Get all projects in company
        FirebaseFirestore.getInstance()
            .collection("companies")
            .document(companyId!!)
            .collection("projects")
            .addSnapshotListener { projectSnapshot, error ->
                if (error != null) {
                    loading = false
                    return@addSnapshotListener
                }

                if (projectSnapshot != null) {
                    val allTasks = mutableListOf<StaffTask>()
                    var projectsProcessed = 0
                    val totalProjects = projectSnapshot.documents.size

                    if (totalProjects == 0) {
                        tasks = emptyList()
                        loading = false
                        return@addSnapshotListener
                    }

                    projectSnapshot.documents.forEach { projectDoc ->
                        val projectId = projectDoc.id
                        val projectTitle = projectDoc.getString("title") ?: "Untitled Project"

                        // Get tasks for this project assigned to current user
                        FirebaseFirestore.getInstance()
                            .collection("companies")
                            .document(companyId!!)
                            .collection("projects")
                            .document(projectId)
                            .collection("tasks")
                            .whereEqualTo("assignedTo", currentUid)
                            .addSnapshotListener { taskSnapshot, taskError ->
                                projectsProcessed++

                                if (taskError == null && taskSnapshot != null) {
                                    val projectTasks = taskSnapshot.documents.mapNotNull { taskDoc ->
                                        try {
                                            StaffTask(
                                                id = taskDoc.id,
                                                projectId = projectId,
                                                projectTitle = projectTitle,
                                                title = taskDoc.getString("title") ?: "",
                                                description = taskDoc.getString("description") ?: "",
                                                status = taskDoc.getString("status") ?: "todo",
                                                progress = (taskDoc.getLong("progress") ?: 0).toInt(),
                                                dueDate = taskDoc.getTimestamp("dueDate"),
                                                createdAt = taskDoc.getTimestamp("createdAt")
                                            )
                                        } catch (e: Exception) {
                                            null
                                        }
                                    }

                                    // Update tasks list
                                    allTasks.removeAll { it.projectId == projectId }
                                    allTasks.addAll(projectTasks)
                                    tasks = allTasks.sortedByDescending { it.createdAt?.toDate()?.time ?: 0 }
                                }

                                if (projectsProcessed >= totalProjects) {
                                    loading = false
                                }
                            }
                    }
                } else {
                    loading = false
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // GRADIENT HEADER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        "Welcome back!",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        userName,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Profile Photo
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                        .border(2.dp, MaterialTheme.colorScheme.onPrimary, CircleShape)
                        .clickable { navController.navigate(Screen.Profile.route) },
                    contentAlignment = Alignment.Center
                ) {
                    if (profilePhoto != null) {
                        val bitmap = remember(profilePhoto) { ImageUtils.base64ToBitmap(profilePhoto!!) }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Profile",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.profile_image),
                                contentDescription = "Profile",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.profile_image),
                            contentDescription = "Profile",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }

        // FILTER CHIPS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .horizontalScroll(rememberScrollState()), // Add horizontal scroll
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == "all",
                onClick = { selectedFilter = "all" },
                label = { Text("All (${tasks.size})", style = MaterialTheme.typography.labelMedium) }, // Smaller text
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
            FilterChip(
                selected = selectedFilter == "todo",
                onClick = { selectedFilter = "todo" },
                label = { Text("To Do (${tasks.count { it.status == "todo" }})", style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFFF9800),
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
            FilterChip(
                selected = selectedFilter == "in_progress",
                onClick = { selectedFilter = "in_progress" },
                label = { Text("In Progress (${tasks.count { it.status == "in_progress" }})", style =
                    MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF2196F3),
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
            FilterChip(
                selected = selectedFilter == "done",
                onClick = { selectedFilter = "done" },
                label = { Text("Done (${tasks.count { it.status == "done" }})", style =  MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFF4CAF50),
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }

        // MAIN CONTENT
        Box(modifier = Modifier.weight(1f)) {
            when {
                loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                tasks.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .wrapContentSize(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Assignment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(80.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "No tasks assigned yet",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    val filteredTasks = when (selectedFilter) {
                        "todo" -> tasks.filter { it.status == "todo" }
                        "in_progress" -> tasks.filter { it.status == "in_progress" }
                        "done" -> tasks.filter { it.status == "done" }
                        else -> tasks
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredTasks, key = { it.id }) { task ->
                            StaffTaskCard(
                                task = task,
                                onClick = {
                                    navController.navigate("task_detail/${companyId}/${task.projectId}/${task.id}")
                                },
                                companyId = companyId // Add this
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StaffTaskCard(
    task: StaffTask,
    onClick: () -> Unit,
    companyId: String? // Add this parameter
) {
    val statusColor = when (task.status) {
        "todo" -> Color(0xFFFF9800)
        "in_progress" -> Color(0xFF2196F3)
        "done" -> Color(0xFF4CAF50)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusText = when (task.status) {
        "todo" -> "To Do"
        "in_progress" -> "In Progress"
        "done" -> "Done"
        else -> "Unknown"
    }

    val dueDateText = task.dueDate?.toDate()?.let { date ->
        val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        formatter.format(date)
    }
    val priority = task.priority

    val isOverdue = task.dueDate?.toDate()?.let { it.before(Date()) && task.status != "done" } ?: false

    var showRemoveDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(task.title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(8.dp))

                    // Priority Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when (priority) {
                            "high" -> Color(0xFFE53935)
                            "medium" -> Color(0xFFFB8C00)
                            "low" -> Color(0xFF43A047)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    ) {
                        Text(
                            priority.uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Remove button - only show if task is done
                if (task.status == "done") {
                    IconButton(onClick = { showRemoveDialog = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Remove from my tasks",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Description
            if (task.description.isNotEmpty()) {
                Text(
                    task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 2
                )
                Spacer(Modifier.height(12.dp))
            }

            // Progress bar
            LinearProgressIndicator(
                progress = task.progress / 100f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = statusColor,
                trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${task.progress}% Complete",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            Spacer(Modifier.height(12.dp))

            // Status and due date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = statusColor,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        statusText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (dueDateText != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            dueDateText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }

    // Remove confirmation dialog
    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = { Text("Remove Task?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "This will unassign you from this task. The task will still exist in the project.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            try {
                                if (companyId != null && currentUid != null) {
                                    // Unassign task
                                    FirebaseFirestore.getInstance()
                                        .collection("companies").document(companyId)
                                        .collection("projects").document(task.projectId)
                                        .collection("tasks").document(task.id)
                                        .update("assignedTo", null)
                                        .await()

                                    // Send notification to owner
                                    sendTaskRemovalNotification(
                                        companyId = companyId,
                                        projectId = task.projectId,
                                        taskTitle = task.title,
                                        projectTitle = task.projectTitle,
                                        staffUid = currentUid
                                    )
                                }
                                showRemoveDialog = false
                            } catch (e: Exception) {
                                println("Error removing task: ${e.message}")
                            }
                        }
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

suspend fun sendTaskRemovalNotification(
    companyId: String,
    projectId: String,
    taskTitle: String,
    projectTitle: String,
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
                    "title" to "Staff Removed from Task",
                    "body" to "$staffName removed themselves from '$taskTitle' in $projectTitle",
                    "type" to "task_removal",
                    "createdAt" to com.google.firebase.Timestamp.now(),
                    "read" to false,
                    "projectId" to projectId
                )
            )
            .await()

    } catch (e: Exception) {
        println("Error sending notification: ${e.message}")
    }
}