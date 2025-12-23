// components/AddTaskPopup.kt
package com.example.cpms.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.cpms.ui.theme.AddProject
import com.example.cpms.ui.theme.ProgressBarColor
import com.example.cpms.ui.theme.CardBackground2
import com.example.cpms.ui.theme.TextWhite
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskPopup(
    projectId: String,  // ← Pass current projectId
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dueDateStr by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("medium") } // NEW

    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val calendar = Calendar.getInstance()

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
                    "Add New Task",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = AddProject
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title *") },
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
                        .height(120.dp),
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp)
                )
                // PRIORITY SELECTOR
                Text("Priority", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PriorityChip("High", "high", priority) { priority = "high" }
                    PriorityChip("Medium", "medium", priority) { priority = "medium" }
                    PriorityChip("Low", "low", priority) { priority = "low" }
                }

                Spacer(Modifier.height(16.dp))
                // Due Date Picker
                OutlinedTextField(
                    value = dueDateStr,
                    onValueChange = {},
                    label = { Text("Due Date (optional)") },
                    readOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker() }) {
                            Icon(Icons.Default.DateRange, contentDescription = "Select date", tint = AddProject)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker() },
                    shape = RoundedCornerShape(12.dp)
                )

                // Progress Slider
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Progress: $progress%", color = AddProject, fontWeight = FontWeight.Medium)
                    Slider(
                        value = progress.toFloat(),
                        onValueChange = { progress = it.toInt() },
                        valueRange = 0f..100f,
                        steps = 99,
                        modifier = Modifier.fillMaxWidth(),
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
                            error = "Task title is required"
                            return@Button
                        }

                        loading = true
                        error = ""

                        val uid = auth.currentUser?.uid
                        if (uid == null) {
                            error = "Not logged in"
                            loading = false
                            return@Button
                        }

                        // Get companyId from user
                        db.collection("users").document(uid).get()
                            .addOnSuccessListener { userDoc ->
                                val companyId = userDoc.getString("companyId")
                                if (companyId == null) {
                                    error = "User not in company"
                                    loading = false
                                    return@addOnSuccessListener
                                }

                                // Parse due date
                                val dueTimestamp = if (dueDateStr.isNotBlank()) {
                                    try {
                                        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                        val date = sdf.parse(dueDateStr)!!
                                        Timestamp(date)
                                    } catch (e: Exception) {
                                        Timestamp.now()
                                    }
                                } else null

                                val taskData = hashMapOf<String, Any>(
                                    "title" to title,
                                    "description" to description,
                                    "status" to "todo",
                                    "progress" to progress,
                                    "createdAt" to Timestamp.now()
                                ).apply {
                                    dueTimestamp?.let { put("dueDate", it) }
                                }

                                // Save to project subcollection
                                db.collection("companies")
                                    .document(companyId)
                                    .collection("projects")
                                    .document(projectId)
                                    .collection("tasks")
                                    .add(taskData)
                                    .addOnSuccessListener {
                                        Toast.makeText(context, "Task added!", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    }
                                    .addOnFailureListener { e ->
                                        error = "Failed: ${e.message}"
                                        loading = false
                                    }
                            }
                            .addOnFailureListener {
                                error = "Failed to load user"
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
                        Text("Add Task", color = TextWhite, fontSize = 18.sp)
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = AddProject)
                }
            }
        }
    }
}
@Composable
fun PriorityChip(
    label: String,
    value: String,
    selectedPriority: String,
    onSelect: () -> Unit
) {
    val isSelected = selectedPriority == value
    val bgColor = when (value) {
        "high" -> if (isSelected) Color(0xFFE53935) else Color(0xFFE53935).copy(alpha = 0.3f)
        "medium" -> if (isSelected) Color(0xFFFB8C00) else Color(0xFFFB8C00).copy(alpha = 0.3f)
        "low" -> if (isSelected) Color(0xFF43A047) else Color(0xFF43A047).copy(alpha = 0.3f)
        else -> Color.Gray
    }

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(20.dp),
        color = bgColor
    ) {
        Text(
            label,
            modifier = Modifier.padding(vertical = 8.dp),
            textAlign = TextAlign.Center,
            color = Color.White,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}