// components/AssignTaskPopup.kt
package com.example.cpms.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.cpms.ui.theme.AddProject
import com.example.cpms.ui.theme.DarkSurface
import com.example.cpms.ui.theme.TextWhite
import com.example.cpms.utils.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class StaffMember(
    val uid: String,
    val firstName: String,
    val lastName: String,
    val email: String
)

@Composable
fun AssignTaskPopup(
    companyId: String,
    projectId: String,
    taskId: String,
    currentAssigneeId: String?,
    onDismiss: () -> Unit
) {
    var staffMembers by remember { mutableStateOf<List<StaffMember>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var projectTitle by remember { mutableStateOf("") }
    var taskTitle by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    LaunchedEffect(Unit) {
        // Get company ID if not provided
        val actualCompanyId = if (companyId.isBlank()) {
            val userDoc = FirebaseFirestore.getInstance()
                .collection("users")
                .document(currentUserId ?: "")
                .get()
                .await()
            userDoc.getString("companyId") ?: ""
        } else {
            companyId
        }

        // Get project and task titles
        val projectDoc = FirebaseFirestore.getInstance()
            .collection("companies")
            .document(actualCompanyId)
            .collection("projects")
            .document(projectId)
            .get()
            .await()
        projectTitle = projectDoc.getString("title") ?: "Project"

        val taskDoc = FirebaseFirestore.getInstance()
            .collection("companies")
            .document(actualCompanyId)
            .collection("projects")
            .document(projectId)
            .collection("tasks")
            .document(taskId)
            .get()
            .await()
        taskTitle = taskDoc.getString("title") ?: "Task"

        // Get staff members from company
        val membersSnapshot = FirebaseFirestore.getInstance()
            .collection("companies")
            .document(actualCompanyId)
            .collection("members")
            .whereEqualTo("role", "staff")
            .get()
            .await()

        staffMembers = membersSnapshot.documents.mapNotNull { memberDoc ->
            val uid = memberDoc.id
            val userDoc = FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .await()

            if (userDoc.exists()) {
                StaffMember(
                    uid = uid,
                    firstName = userDoc.getString("firstName") ?: "",
                    lastName = userDoc.getString("lastName") ?: "",
                    email = userDoc.getString("email") ?: ""
                )
            } else {
                null
            }
        }
        loading = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AddProject)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Assign Task",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                if (loading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AddProject)
                    }
                } else if (staffMembers.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No staff members found",
                            color = TextWhite.copy(alpha = 0.7f)
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(staffMembers, key = { it.uid }) { staff ->
                            val isAssigned = staff.uid == currentAssigneeId

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch {
                                            try {
                                                // Update task assignment
                                                FirebaseFirestore
                                                    .getInstance()
                                                    .collection("companies")
                                                    .document(companyId)
                                                    .collection("projects")
                                                    .document(projectId)
                                                    .collection("tasks")
                                                    .document(taskId)
                                                    .update("assignedTo", staff.uid)
                                                    .await()

                                                // Send notification to the staff member
                                                NotificationHelper.sendTaskAssignmentNotification(
                                                    userId = staff.uid,
                                                    projectTitle = projectTitle,
                                                    taskTitle = taskTitle,
                                                    projectId = projectId,
                                                    taskId = taskId
                                                )


                                                onDismiss()
                                            } catch (e: Exception) {
                                                println("Error assigning task: ${e.message}")
                                            }
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isAssigned)
                                        AddProject.copy(alpha = 0.3f)
                                    else
                                        Color(0xFF2C2C2C)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            tint = AddProject,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                "${staff.firstName} ${staff.lastName}",
                                                fontWeight = FontWeight.Bold,
                                                color = TextWhite,
                                                fontSize = 16.sp
                                            )
                                            Text(
                                                staff.email,
                                                color = TextWhite.copy(alpha = 0.7f),
                                                fontSize = 14.sp
                                            )
                                        }
                                    }

                                    if (isAssigned) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Assigned",
                                            tint = Color(0xFF4CAF50),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}