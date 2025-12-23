// components/AddProjectPopup.kt
package com.example.cpms.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.cpms.ui.theme.AddProject
import com.example.cpms.ui.theme.ProgressBarColor
import com.example.cpms.ui.theme.ProgressBarColor2
import com.example.cpms.ui.theme.CardBackground2
import com.example.cpms.ui.theme.TextWhite
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProjectPopup(
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("planning") }
    var progress by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()

    val statusOptions = listOf("planning", "ongoing", "completed", "on_hold")
    var statusExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardBackground2,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Add New Project",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = AddProject
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text("Client Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp)
                )

                // Status Dropdown
                ExposedDropdownMenuBox(
                    expanded = statusExpanded,
                    onExpandedChange = { statusExpanded = !statusExpanded }
                ) {
                    OutlinedTextField(
                        value = status.replaceFirstChar { it.uppercase() },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = statusExpanded,
                        onDismissRequest = { statusExpanded = false }
                    ) {
                        statusOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.replaceFirstChar { it.uppercase() }) },
                                onClick = {
                                    status = option
                                    statusExpanded = false
                                }
                            )
                        }
                    }
                }

                // Progress Slider
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Progress: $progress%",
                        color = AddProject,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = progress.toFloat(),
                        onValueChange = { progress = it.toInt() },
                        valueRange = 0f..100f,
                        steps = 99,
                        colors = SliderDefaults.colors(
                            thumbColor = AddProject,
                            activeTrackColor = ProgressBarColor
                        )
                    )
                }

                if (error.isNotEmpty()) {
                    Text(error, color = Color.Red, modifier = Modifier.padding(top = 8.dp))
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (title.isBlank()) {
                            error = "Project title is required"
                            return@Button
                        }

                        loading = true
                        error = ""

                        val uid = auth.currentUser?.uid
                        if (uid == null) {
                            error = "User not logged in"
                            loading = false
                            return@Button
                        }

                        // Get user's companyId
                        db.collection("users").document(uid).get()
                            .addOnSuccessListener { userDoc ->
                                val companyId = userDoc.getString("companyId")
                                if (companyId == null) {
                                    error = "User not associated with any company"
                                    loading = false
                                    return@addOnSuccessListener
                                }

                                val projectData = hashMapOf(
                                    "title" to title,
                                    "description" to description,
                                    "client" to client,
                                    "status" to status,
                                    "progress" to progress,
                                    "createdAt" to Timestamp.now()
                                )

                                // Save to company subcollection
                                db.collection("companies")
                                    .document(companyId)
                                    .collection("projects")
                                    .add(projectData)
                                    .addOnSuccessListener { projectRef ->
                                        // 🔹 Create project chat
                                        val projectChatData = hashMapOf(
                                            "name" to title,
                                            "type" to "project",
                                            "projectId" to projectRef.id,
                                            "lastMessage" to "",
                                            "lastMessageTime" to Timestamp.now(),
                                            "participants" to listOf(uid)
                                        )

                                        db.collection("companies")
                                            .document(companyId)
                                            .collection("chats")
                                            .document("project_${projectRef.id}") // stable ID
                                            .set(projectChatData)


                                        Toast.makeText(context, "Project added successfully!", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    }
                                    .addOnFailureListener { e ->
                                        error = "Failed to add project: ${e.message}"
                                        loading = false
                                    }
                            }
                            .addOnFailureListener {
                                error = "Failed to load user data"
                                loading = false
                            }
                    },
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AddProject)
                ) {
                    if (loading) {
                        CircularProgressIndicator(color = TextWhite, modifier = Modifier.size(24.dp))
                    } else {
                        Text("Add Project", color = TextWhite, fontSize = 18.sp)
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = AddProject)
                }
            }
        }
    }
}
