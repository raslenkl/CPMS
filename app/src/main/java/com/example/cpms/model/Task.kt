// model/Task.kt
package com.example.cpms.model

import com.google.firebase.Timestamp

data class Task(
    val id: String = "",                          // Firestore document ID
    val title: String = "",                       // Renamed from "name" to "title" for consistency
    val description: String = "",
    val assignedTo: String? = null,               // userId (String) or null if unassigned
    val status: String = "todo",                  // "todo", "in_progress", "done"
    val progress: Int = 0,                        // 0–100 as Int
    val dueDate: Timestamp? = null,
    val priority: String = "medium",              // Timestamp instead of String
    val createdAt: Timestamp? = null
) {
    // Convert to Map for saving/updating
    fun toMap(): Map<String, Any?> = mapOf(
        "title" to title,
        "description" to description,
        "assignedTo" to assignedTo,
        "status" to status,
        "progress" to progress,
        "dueDate" to dueDate,
        ("createdAt" to createdAt ?: Timestamp.now()) as Pair<String, Comparable<*>?>
    )
}