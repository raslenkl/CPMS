// components/EditProjectPopup.kt
package com.example.cpms.components

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectPopup(
    projectId: String,
    projectData: Map<String, Any>,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(projectData["title"] as? String ?: "") }
    var description by remember { mutableStateOf(projectData["description"] as? String ?: "") }
    var client by remember { mutableStateOf(projectData["client"] as? String ?: "") }
    var status by remember { mutableStateOf(projectData["status"] as? String ?: "planning") }
    var progress by remember { mutableStateOf((projectData["progress"] as? Long ?: 0).toInt()) }
    var dueDateStr by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val calendar = Calendar.getInstance()

    // Auto-calculate progress based on tasks - READ FROM FIREBASE
    var autoCalculateProgress by remember {
        mutableStateOf(projectData["autoCalculateProgress"] as? Boolean ?: true)
    }

    // Track if we need to recalculate when switching to auto
    var needsRecalculation by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val dueDateTimestamp = projectData["dueDate"] as? Timestamp
        if (dueDateTimestamp != null) {
            val date = dueDateTimestamp.toDate()
            val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            dueDateStr = formatter.format(date)
        }
    }

    // Initialize due date if it exists
    LaunchedEffect(Unit) {
        val dueDateTimestamp = projectData["dueDate"] as? Timestamp
        if (dueDateTimestamp != null) {
            val date = dueDateTimestamp.toDate()
            val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            dueDateStr = formatter.format(date)
        }
    }

    val statusOptions = listOf("planning", "ongoing", "completed", "on_hold")
    var statusExpanded by remember { mutableStateOf(false) }

    fun showDatePicker() {
        android.app.DatePickerDialog(
            context,
            { _, year, month, day ->
                dueDateStr = String.format("%02d/%02d/%04d", day, month + 1, year)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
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
                    text = "Edit Project",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )

                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text("Client Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )

                // Due Date Picker
                OutlinedTextField(
                    value = dueDateStr,
                    onValueChange = {},
                    label = { Text("Due Date (optional)") },
                    readOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker() }) {
                            Icon(
                                Icons.Default.DateRange,
                                contentDescription = "Select date",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary
                    )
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
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary
                        )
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

                // Progress Mode Toggle
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Auto-calculate progress from tasks",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = autoCalculateProgress,
                                onCheckedChange = { newValue ->
                                    autoCalculateProgress = newValue
                                    // If switching TO auto mode, mark for recalculation
                                    if (newValue) {
                                        needsRecalculation = true
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                // Manual Progress Slider (only if auto-calc is off)
                if (!autoCalculateProgress) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Manual Progress: $progress%",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = progress.toFloat(),
                            onValueChange = { progress = it.toInt() },
                            valueRange = 0f..100f,
                            steps = 99,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                } else {
                    Text(
                        "Progress will be calculated automatically based on task completion",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (error.isNotEmpty()) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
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

                        db.collection("users").document(uid).get()
                            .addOnSuccessListener { userDoc ->
                                val companyId = userDoc.getString("companyId")
                                if (companyId == null) {
                                    error = "User not associated with any company"
                                    loading = false
                                    return@addOnSuccessListener
                                }

                                // Parse due date if provided
                                val dueTimestamp = if (dueDateStr.isNotBlank()) {
                                    try {
                                        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                        val date = sdf.parse(dueDateStr)!!
                                        Timestamp(date)
                                    } catch (e: Exception) {
                                        null
                                    }
                                } else null

                                val updateData = mutableMapOf<String, Any>(
                                    "title" to title,
                                    "description" to description,
                                    "client" to client,
                                    "status" to status,
                                    "autoCalculateProgress" to autoCalculateProgress
                                )

                                // Add due date if set
                                if (dueTimestamp != null) {
                                    updateData["dueDate"] = dueTimestamp
                                }

                                // Add manual progress only if auto-calc is off
                                if (!autoCalculateProgress) {
                                    updateData["progress"] = progress
                                }

                                db.collection("companies")
                                    .document(companyId)
                                    .collection("projects")
                                    .document(projectId)
                                    .update(updateData)
                                    .addOnSuccessListener {
                                        // If we switched to auto mode, recalculate now
                                        if (autoCalculateProgress && needsRecalculation) {
                                            kotlinx.coroutines.GlobalScope.launch {
                                                try {
                                                    com.example.cpms.utils.ProgressCalculator.calculateAndUpdate(
                                                        companyId,
                                                        projectId
                                                    )
                                                } catch (e: Exception) {
                                                    println("Recalc error: ${e.message}")
                                                }
                                            }
                                        }

                                        Toast.makeText(
                                            context,
                                            "Project updated successfully!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onDismiss()
                                    }
                                    .addOnFailureListener { e ->
                                        error = "Failed to update project: ${e.message}"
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text("Save Changes", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}