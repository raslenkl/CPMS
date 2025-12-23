// components/ProjectCardStyled.kt
package com.example.cpms.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cpms.ui.theme.AddProject
import com.example.cpms.ui.theme.CardBackground
import com.example.cpms.ui.theme.CardBackground2
import com.example.cpms.ui.theme.ProgressBarColor
import com.example.cpms.utils.ImageUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

fun getStatusColor(status: String): Color {
    return when (status.lowercase()) {
        "planning" -> Color(0xFF9E9E9E) // Gray
        "ongoing" -> ProgressBarColor      // Accent purple
        "completed" -> Color(0xFF4CAF50)  // Green
        "on_hold" -> Color(0xFFF44336)    // Red
        else -> Color.LightGray
    }
}

@Composable
fun ProjectCardStyled(
    projectId: String,
    projectData: Map<String, Any>,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    val title = projectData["title"] as? String ?: "Untitled Project"
    val client = projectData["client"] as? String ?: "No client"
    val status = projectData["status"] as? String ?: "planning"
    val progress = (projectData["progress"] as? Long ?: 0).toInt()
    val coverImageBase64 = projectData["coverImageBase64"] as? String

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .shadow(elevation = 10.dp, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp)
    ) {Box(
        modifier = Modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF664FA3), Color(0xFF4A148C))
                )
            )
    ) {
        Column {
            // COVER IMAGE
            if (!coverImageBase64.isNullOrBlank()) {
                val bitmap = remember(coverImageBase64) { ImageUtils.base64ToBitmap(coverImageBase64) }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Project cover",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                    }
                }

                Text("Client: $client", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = getStatusColor(status)
                ) {
                    Text(
                        text = status.replaceFirstChar { it.uppercase() },
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = progress / 100f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = ProgressBarColor,
                    trackColor = CardBackground2
                )

                Spacer(Modifier.height(4.dp))
                Text("$progress% Complete", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    }

    // DELETE CONFIRMATION
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Project?", color = AddProject) },
            text = { Text("Are you sure you want to delete '$title'? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uid = FirebaseAuth.getInstance().currentUser?.uid
                        if (uid != null) {
                            FirebaseFirestore.getInstance()
                                .collection("users")
                                .document(uid)
                                .get()
                                .addOnSuccessListener { doc ->
                                    val companyId = doc.getString("companyId")
                                    if (companyId != null) {
                                        FirebaseFirestore.getInstance()
                                            .collection("companies")
                                            .document(companyId)
                                            .collection("projects")
                                            .document(projectId)
                                            .delete()
                                            .addOnSuccessListener {
                                                onDelete()
                                                showDeleteDialog = false
                                            }
                                    }
                                }
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
