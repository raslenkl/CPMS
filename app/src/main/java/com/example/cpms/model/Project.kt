// model/Project.kt
package com.example.cpms.model

import com.google.firebase.Timestamp

data class Project(
    val id: String = "",                          // Firestore document ID
    val title: String = "",
    val client: String = "",
    val description: String = "",
    val status: String = "planning",              // Updated to match new values
    val progress: Int = 0,                        // 0–100
    val createdAt: com.google.firebase.Timestamp? = null,
    val coverImageBase64: String? = null,         // Optional cover
    val imageBase64List: List<String> = emptyList() // Gallery images
) {
    // Optional: Convert to Map for saving (if needed)
    fun toMap(): Map<String, Any?> = mapOf(
        "title" to title,
        "client" to client,
        "description" to description,
        "status" to status,
        "progress" to progress,
        ("createdAt" to createdAt ?: Timestamp.now()) as Pair<String, Any?>,
        "coverImageBase64" to coverImageBase64,
        "imageBase64List" to imageBase64List
    )
}