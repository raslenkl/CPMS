package com.example.cpms.utils

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object ProgressCalculator {

    suspend fun calculateAndUpdate(companyId: String, projectId: String) {
        try {
            val db = FirebaseFirestore.getInstance()
            val projectRef = db.collection("companies")
                .document(companyId)
                .collection("projects")
                .document(projectId)

            // Check if auto-calc is enabled
            val projectDoc = projectRef.get().await()
            val autoCalc = projectDoc.getBoolean("autoCalculateProgress") ?: true

            if (!autoCalc) return // Skip if manual mode

            // Get all tasks
            val tasks = projectRef.collection("tasks").get().await()

            val progress = if (tasks.isEmpty) {
                0
            } else {
                // Average of all task progress
                val total = tasks.documents.sumOf {
                    (it.getLong("progress") ?: 0).toInt()
                }
                total / tasks.size()
            }

            // Update project progress
            projectRef.update("progress", progress).await()

        } catch (e: Exception) {
            println("Progress calc error: ${e.message}")
        }
    }
}