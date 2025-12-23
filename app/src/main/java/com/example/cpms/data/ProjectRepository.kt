// data/ProjectRepository.kt
package com.example.cpms.data

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.tasks.await

object ProjectRepository {
    private val db = FirebaseFirestore.getInstance()
    private var projectsListener: ListenerRegistration? = null
    private var tasksListener: ListenerRegistration? = null

    /**
     * Get current user's companyId — used in all operations
     */
    private suspend fun getCurrentCompanyId(): String? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        return try {
            val doc = db.collection("users").document(uid).get().await()
            doc.getString("companyId")
        } catch (e: Exception) {
            Log.e("ProjectRepo", "Failed to get companyId", e)
            null
        }
    }

    // ---------- Projects ----------
    suspend fun addProject(
        title: String,
        client: String = "",
        description: String = "",
        status: String = "planning",
        progress: Int = 0,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val companyId = getCurrentCompanyId() ?: run {
            onFailure("Not logged in or no company")
            return
        }

        val projectData = hashMapOf<String, Any>(
            "title" to title,
            "client" to client,
            "description" to description,
            "status" to status,
            "progress" to progress,
            "createdAt" to Timestamp.now()
        )

        try {
            db.collection("companies")
                .document(companyId)
                .collection("projects")
                .add(projectData)
                .await()

            onSuccess()
        } catch (e: Exception) {
            onFailure(e.message ?: "Failed to add project")
        }
    }

    suspend fun deleteProject(
        projectId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val companyId = getCurrentCompanyId() ?: run {
            onFailure("Not logged in")
            return
        }

        try {
            db.collection("companies")
                .document(companyId)
                .collection("projects")
                .document(projectId)
                .delete()
                .await()

            onSuccess()
        } catch (e: Exception) {
            onFailure(e.message ?: "Failed to delete")
        }
    }

    fun getProjectsLive(onUpdate: (List<Map<String, Any>>) -> Unit) {
        projectsListener?.remove()

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            onUpdate(emptyList())
            return
        }

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                val companyId = doc.getString("companyId")
                if (companyId == null) {
                    onUpdate(emptyList())
                    return@addOnSuccessListener
                }

                projectsListener = db.collection("companies")
                    .document(companyId)
                    .collection("projects")
                    .addSnapshotListener { snapshots, error ->
                        if (error != null) {
                            Log.e("ProjectRepo", "Listen failed", error)
                            onUpdate(emptyList())
                            return@addSnapshotListener
                        }

                        val projects = snapshots?.documents?.map { doc ->
                            mutableMapOf<String, Any>("id" to doc.id).apply {
                                putAll(doc.data ?: emptyMap())
                            }
                        } ?: emptyList()

                        onUpdate(projects)
                    }
            }
            .addOnFailureListener {
                onUpdate(emptyList())
            }
    }

    // ---------- Tasks ----------
    suspend fun addTask(
        projectId: String,
        title: String,
        description: String = "",
        dueDate: Timestamp? = null,
        progress: Int = 0,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val companyId = getCurrentCompanyId() ?: run {
            onFailure("Not logged in")
            return
        }

        val taskData = hashMapOf<String, Any>(
            "title" to title,
            "description" to description,
            "status" to "todo",
            "progress" to progress,
            "createdAt" to Timestamp.now()
        ).apply {
            dueDate?.let { put("dueDate", it) }
        }

        try {
            db.collection("companies")
                .document(companyId)
                .collection("projects")
                .document(projectId)
                .collection("tasks")
                .add(taskData)
                .await()

            onSuccess()
        } catch (e: Exception) {
            onFailure(e.message ?: "Failed to add task")
        }
    }

    suspend fun updateTask(
        projectId: String,
        taskId: String,
        updates: Map<String, Any>,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val companyId = getCurrentCompanyId() ?: run {
            onFailure("Not logged in")
            return
        }

        try {
            db.collection("companies")
                .document(companyId)
                .collection("projects")
                .document(projectId)
                .collection("tasks")
                .document(taskId)
                .update(updates)
                .await()

            onSuccess()
        } catch (e: Exception) {
            onFailure(e.message ?: "Failed to update task")
        }
    }

    suspend fun deleteTask(
        projectId: String,
        taskId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val companyId = getCurrentCompanyId() ?: run {
            onFailure("Not logged in")
            return
        }

        try {
            db.collection("companies")
                .document(companyId)
                .collection("projects")
                .document(projectId)
                .collection("tasks")
                .document(taskId)
                .delete()
                .await()

            onSuccess()
        } catch (e: Exception) {
            onFailure(e.message ?: "Failed to delete task")
        }
    }

    fun getTasksLive(
        projectId: String,
        onUpdate: (List<Map<String, Any>>) -> Unit
    ) {
        tasksListener?.remove()

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            onUpdate(emptyList())
            return
        }

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                val companyId = doc.getString("companyId")
                if (companyId == null) {
                    onUpdate(emptyList())
                    return@addOnSuccessListener
                }

                tasksListener = db.collection("companies")
                    .document(companyId)
                    .collection("projects")
                    .document(projectId)
                    .collection("tasks")
                    .addSnapshotListener { snapshots, error ->
                        if (error != null) {
                            onUpdate(emptyList())
                            return@addSnapshotListener
                        }

                        val tasks = snapshots?.documents?.map { doc ->
                            mutableMapOf<String, Any>("id" to doc.id).apply {
                                putAll(doc.data ?: emptyMap())
                            }
                        } ?: emptyList()

                        onUpdate(tasks)
                    }
            }
    }

    // ---------- Images ----------
    suspend fun setProjectCover(
        projectId: String,
        base64Image: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val companyId = getCurrentCompanyId() ?: run {
            onFailure("Not logged in")
            return
        }

        try {
            db.collection("companies")
                .document(companyId)
                .collection("projects")
                .document(projectId)
                .update("coverImageBase64", base64Image)
                .await()
            onSuccess()
        } catch (e: Exception) {
            onFailure(e.message ?: "Failed")
        }
    }

    suspend fun addImageToProject(
        projectId: String,
        base64Image: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val companyId = getCurrentCompanyId() ?: run {
            onFailure("Not logged in")
            return
        }

        try {
            db.collection("companies")
                .document(companyId)
                .collection("projects")
                .document(projectId)
                .update("imageBase64List", FieldValue.arrayUnion(base64Image))
                .await()
            onSuccess()
        } catch (e: Exception) {
            onFailure(e.message ?: "Failed")
        }
    }

    suspend fun deleteImageFromProject(
        projectId: String,
        base64Image: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val companyId = getCurrentCompanyId() ?: run {
            onFailure("Not logged in")
            return
        }

        try {
            db.collection("companies")
                .document(companyId)
                .collection("projects")
                .document(projectId)
                .update("imageBase64List", FieldValue.arrayRemove(base64Image))
                .await()
            onSuccess()
        } catch (e: Exception) {
            onFailure(e.message ?: "Failed")
        }
    }

    fun removeListeners() {
        projectsListener?.remove()
        tasksListener?.remove()
    }
}