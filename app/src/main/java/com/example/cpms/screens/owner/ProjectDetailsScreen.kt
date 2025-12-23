package com.example.cpms.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.cpms.components.AddTaskPopup
import com.example.cpms.components.AssignTaskPopup
import com.example.cpms.components.getStatusColor
import com.example.cpms.ui.theme.*
import com.example.cpms.utils.ImageUtils
import com.example.cpms.viewmodel.ProjectViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*



@Composable
fun ProjectDetailsScreen(
    navController: NavController,
    viewModel: ProjectViewModel = viewModel()
) {
    val projectId = viewModel.selectedProjectId ?: run {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            Text("No project selected", color = Color.Red)
        }
        return
    }

    val projectData = viewModel.selectedProjectData ?: run {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator(color = ProgressBarColor2)
        }
        return
    }

    val tasks = viewModel.tasks
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showAddTaskPopup by remember { mutableStateOf(false) }
    var taskToAssign by remember { mutableStateOf<Map<String, Any>?>(null) }
    var companyId by remember { mutableStateOf<String?>(null) }
    var showCoverOptions by remember { mutableStateOf(false) }
    // Get company ID
    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            val userDoc = FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .await()
            companyId = userDoc.getString("companyId")
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                val base64 = ImageUtils.uriToBase64(context, it)
                if (base64 != null) {
                    viewModel.addImageToProject(projectId, base64, context)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF664FA3), Color(0xFF4A148C))
                )
            )
            .padding(16.dp)
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // HEADER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        projectData["title"] as? String ?: "Untitled",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Client: ${projectData["client"] as? String ?: "N/A"}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // COVER IMAGE
        item {
            val coverBase64 = projectData["coverImageBase64"] as? String

            Column(modifier = Modifier.fillMaxWidth()) {
                if (!coverBase64.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        val bitmap = remember(coverBase64) { ImageUtils.base64ToBitmap(coverBase64) }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Cover",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .shadow(8.dp),
                                contentScale = ContentScale.Crop
                            )
                        }

                        // Edit button overlay
                        IconButton(
                            onClick = { showCoverOptions = true },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit Cover",
                                tint = Color.White
                            )
                        }
                    }
                } else {
                    // No cover photo - show placeholder with upload button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { showCoverOptions = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.AddAPhoto,
                                contentDescription = "Add Cover",
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Add Cover Photo",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // DETAILS CARD
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground2),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Project Details", fontWeight = FontWeight.Bold, color = DetailsText, fontSize = 18.sp)

                    Spacer(Modifier.height(12.dp))

                    val status = projectData["status"] as? String ?: "planning"
                    Surface(color = getStatusColor(status), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            status.replaceFirstChar { it.uppercase() },
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    val progress = (projectData["progress"] as? Long ?: 0).toInt()
                    LinearProgressIndicator(
                        progress = progress / 100f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = ProgressBarColor2,
                        trackColor = ProgressBarColor.copy(alpha = 0.3f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("$progress% Complete", color = DetailsText.copy(alpha = 0.8f))

                    Spacer(Modifier.height(12.dp))

                    val description = projectData["description"] as? String ?: ""
                    if (description.isNotBlank()) {
                        Text(description, color = DetailsText.copy(alpha = 0.9f))
                    }
                }
            }
        }

        // TASKS HEADER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tasks", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                IconButton(onClick = { showAddTaskPopup = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task", tint = Color.White)
                }
            }
        }

        // TASKS LIST
        items(tasks, key = { it["id"] as String }) { taskMap ->
            TaskCard(
                taskMap = taskMap,
                projectId = projectId,
                companyId = companyId,
                onDelete = { taskId -> viewModel.deleteTask(projectId, taskId) },
                onAssign = { taskToAssign = it }
            )
        }

        // GALLERY SECTION
        item {
            Text("Photo Gallery", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        item {
            val images = (projectData["imageBase64List"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

            if (images.isEmpty()) {
                Text("No photos yet", color = Color.White.copy(alpha = 0.7f))
            } else {
                // Display images in rows of 3
                val rows = images.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowImages ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowImages.forEach { base64 ->
                                var showDelete by remember { mutableStateOf(false) }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Gray.copy(alpha = 0.3f))
                                        .clickable { viewModel.setProjectCover(projectId, base64) }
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

                                    IconButton(
                                        onClick = { showDelete = true },
                                        modifier = Modifier.align(Alignment.TopStart)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            tint = Color.Red,
                                            modifier = Modifier.size(20.dp),
                                            contentDescription = ""
                                        )
                                    }

                                    if (projectData["coverImageBase64"] == base64) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            tint = Color.Green,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp),
                                            contentDescription = ""
                                        )
                                    }

                                    if (showDelete) {
                                        AlertDialog(
                                            onDismissRequest = { showDelete = false },
                                            title = { Text("Delete photo?") },
                                            confirmButton = {
                                                TextButton(onClick = {
                                                    viewModel.deleteImageFromProject(projectId, base64)
                                                    showDelete = false
                                                }) {
                                                    Text("Delete", color = Color.Red)
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(onClick = { showDelete = false }) { Text("Cancel") }
                                            }
                                        )
                                    }
                                }
                            }

                            // Fill empty spaces in row
                            repeat(3 - rowImages.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { imagePicker.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ProgressBarColor2)
            ) {
                Icon(Icons.Default.AddAPhoto, tint = Color.White, contentDescription = "")
                Spacer(Modifier.width(8.dp))
                Text("Add Photo", color = Color.White)
            }
        }

        // Bottom spacing
        item {
            Spacer(Modifier.height(80.dp))
        }
    }

    // POPUPS
    if (showAddTaskPopup) {
        AddTaskPopup(
            projectId = projectId,
            onDismiss = { showAddTaskPopup = false }
        )
    }

    taskToAssign?.let { taskMap ->
        val taskId = taskMap["id"] as String
        val currentAssignee = taskMap["assignedTo"] as? String

        if (companyId != null) {
            AssignTaskPopup(
                companyId = companyId!!,
                projectId = projectId,
                taskId = taskId,
                currentAssigneeId = currentAssignee,
                onDismiss = { taskToAssign = null }
            )
        }
    }
    // Cover Photo Options Dialog
    if (showCoverOptions) {
        val galleryImages = (projectData["imageBase64List"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

        AlertDialog(
            onDismissRequest = { showCoverOptions = false },
            title = { Text("Set Cover Photo") },
            text = {
                Column {
                    // Option 1: Upload new photo
                    Button(
                        onClick = {
                            showCoverOptions = false
                            imagePicker.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ProgressBarColor2)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Upload New Photo")
                    }

                    Spacer(Modifier.height(12.dp))

                    // Option 2: Choose from gallery
                    if (galleryImages.isNotEmpty()) {
                        Text(
                            "Or choose from gallery:",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(Modifier.height(8.dp))

                        // Show gallery images in a grid
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            galleryImages.chunked(3).forEach { rowImages ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowImages.forEach { base64 ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    viewModel.setProjectCover(projectId, base64)
                                                    showCoverOptions = false
                                                }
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

                                            // Show checkmark if this is current cover
                                            if (projectData["coverImageBase64"] == base64) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = "Current Cover",
                                                    tint = Color.Green,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Fill empty spaces
                                    repeat(3 - rowImages.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            "No photos in gallery yet",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCoverOptions = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun TaskCard(
    taskMap: Map<String, Any>,
    projectId: String,
    companyId: String?,
    onDelete: (String) -> Unit,
    onAssign: (Map<String, Any>) -> Unit
) {
    val taskId = taskMap["id"] as String
    val title = taskMap["title"] as? String ?: "Task"
    val assignedToId = taskMap["assignedTo"] as? String
    val progress = (taskMap["progress"] as? Long ?: 0).toInt()
    val taskPhotos = (taskMap["photos"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

    // Fetch staff name
    var assignedToName by remember(assignedToId) { mutableStateOf<String?>(null) }

    // Fetch comments
    var comments by remember { mutableStateOf<List<TaskComment>>(emptyList()) }

    LaunchedEffect(assignedToId) {
        if (assignedToId != null) {
            try {
                val staffDoc = FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(assignedToId)
                    .get()
                    .await()
                val firstName = staffDoc.getString("firstName") ?: ""
                val lastName = staffDoc.getString("lastName") ?: ""
                assignedToName = "$firstName $lastName".trim().ifBlank { "Unknown User" }
            } catch (e: Exception) {
                assignedToName = "Unknown"
            }
        }
    }

    LaunchedEffect(companyId, taskId) {
        if (companyId != null) {
            try {
                val commentsSnapshot = FirebaseFirestore.getInstance()
                    .collection("companies").document(companyId)
                    .collection("projects").document(projectId)
                    .collection("tasks").document(taskId)
                    .collection("comments")
                    .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(3) // Show last 3 comments
                    .get()
                    .await()

                comments = commentsSnapshot.documents.mapNotNull { doc ->
                    TaskComment(
                        userName = doc.getString("userName") ?: "Unknown",
                        text = doc.getString("text") ?: "",
                        createdAt = doc.getTimestamp("createdAt")
                    )
                }
            } catch (e: Exception) {
                println("Error loading comments: ${e.message}")
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground2)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(title, fontWeight = FontWeight.SemiBold, color = DetailsText, fontSize = 16.sp)
                IconButton(onClick = { onDelete(taskId) }) {
                    Icon(Icons.Default.Delete, tint = Color.Red, contentDescription = "")
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "Assigned to: ${assignedToName ?: if (assignedToId != null) "Loading..." else "Unassigned"}",
                color = DetailsText.copy(alpha = 0.8f),
                fontSize = 14.sp
            )

            Spacer(Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = progress / 100f,
                modifier = Modifier.fillMaxWidth(),
                color = ProgressBarColor2,
                trackColor = ProgressBarColor.copy(alpha = 0.3f)
            )

            // Task Photos Row
            if (taskPhotos.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    taskPhotos.take(4).forEach { photoBase64 ->
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Gray.copy(alpha = 0.3f))
                        ) {
                            val bitmap = remember(photoBase64) { ImageUtils.base64ToBitmap(photoBase64) }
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

                    if (taskPhotos.size > 4) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF9C27B0).copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "+${taskPhotos.size - 4}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Comments Section
            if (comments.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1E1E), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Recent Comments",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Text(
                            "${comments.size}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    }

                    comments.forEach { comment ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    comment.userName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF9C27B0)
                                )
                                comment.createdAt?.toDate()?.let { date ->
                                    val formatter = SimpleDateFormat("MMM dd", Locale.getDefault())
                                    Text(
                                        formatter.format(date),
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            Text(
                                comment.text,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { onAssign(taskMap) },
                colors = ButtonDefaults.buttonColors(containerColor = AddButtonColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (assignedToId == null) "Assign" else "Reassign", color = Color.White)
            }
        }
    }
}