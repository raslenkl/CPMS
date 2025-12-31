// viewmodel/ProjectViewModel.kt
package com.example.cpms.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import com.example.cpms.data.ProjectRepository
import com.example.cpms.utils.ImageUtils
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProjectViewModel : ViewModel() {
    private val _projects = mutableStateListOf<Map<String, Any>>()
    val projects: List<Map<String, Any>> = _projects

    var selectedProjectId: String? by mutableStateOf(null)
        private set

    var selectedProjectData: Map<String, Any>? by mutableStateOf(null)
        private set

    private val _tasks = mutableStateListOf<Map<String, Any>>()
    val tasks: List<Map<String, Any>> = _tasks

    init {
        // Start listening to projects for the current user's company
        ProjectRepository.getProjectsLive { projectList ->
            _projects.clear()
            _projects.addAll(projectList)
        }
    }

    fun selectProject(projectId: String, projectData: Map<String, Any>) {
        selectedProjectId = projectId
        selectedProjectData = projectData
        loadTasks(projectId)
    }

    private fun loadTasks(projectId: String) {
        ProjectRepository.getTasksLive(projectId) { taskList ->
            _tasks.clear()
            _tasks.addAll(taskList)
        }
    }

    fun addProject(
        title: String,
        client: String = "",
        description: String = "",
        status: String = "planning",
        progress: Int = 0
    ) {
        viewModelScope.launch {
            ProjectRepository.addProject(
                title = title,
                client = client,
                description = description,
                status = status,
                progress = progress,
                onSuccess = { /* Listener will update UI */ },
                onFailure = { /* Handle error in UI if needed */ }
            )
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            ProjectRepository.deleteProject(
                projectId = projectId,
                onSuccess = { /* Listener will remove it */ },
                onFailure = { /* Handle in UI */ }
            )
        }
    }

    fun addTask(
        projectId: String,
        title: String,
        description: String = "",
        progress: Int = 0
    ) {
        viewModelScope.launch {
            ProjectRepository.addTask(
                projectId = projectId,
                title = title,
                description = description,
                progress = progress,
                onSuccess = { /* Listener updates */ },
                onFailure = { /* Handle */ }
            )
        }
    }

    fun updateTask(
        projectId: String,
        taskId: String,
        updates: Map<String, Any>
    ) {
        viewModelScope.launch {
            ProjectRepository.updateTask(
                projectId = projectId,
                taskId = taskId,
                updates = updates,
                onSuccess = { /* Listener updates */ },
                onFailure = { }
            )
        }
    }

    fun deleteTask(projectId: String, taskId: String) {
        viewModelScope.launch {
            // ✅ ADD THIS - Get companyId first
            val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
            val companyId = if (uid != null) {
                try {
                    val userDoc = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(uid)
                        .get()
                        .await()
                    userDoc.getString("companyId")
                } catch (e: Exception) {
                    null
                }
            } else null

            ProjectRepository.deleteTask(
                projectId = projectId,
                taskId = taskId,
                onSuccess = {
                    // ✅ ADD THIS - Auto-update project progress after delete
                    if (companyId != null) {
                        viewModelScope.launch {
                            try {
                                com.example.cpms.utils.ProgressCalculator.calculateAndUpdate(companyId, projectId)
                            } catch (e: Exception) {
                                println("Progress update error: ${e.message}")
                            }
                        }
                    }
                },
                onFailure = { }
            )
        }
    }

    // IMAGE HANDLING
    // In ProjectViewModel.kt, replace the addImageToProject function:

    fun addImageToProject(projectId: String, base64Image: String, context: Context) {
        viewModelScope.launch {
            // base64Image is already base64, no need to convert
            ProjectRepository.addImageToProject(
                projectId = projectId,
                base64Image = base64Image,
                onSuccess = {
                    // Update selected project
                    selectedProjectData?.let { current ->
                        val currentList = (current["imageBase64List"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                        val updatedList = currentList.toMutableList().apply { add(base64Image) }
                        selectedProjectData = current.toMutableMap().apply { this["imageBase64List"] = updatedList }
                    }

                    // Update projects list
                    val index = _projects.indexOfFirst { it["id"] == projectId }
                    if (index != -1) {
                        val current = _projects[index]
                        val currentList = (current["imageBase64List"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                        val updatedList = currentList.toMutableList().apply { add(base64Image) }
                        _projects[index] = current.toMutableMap().apply { this["imageBase64List"] = updatedList }
                    }
                },
                onFailure = { }
            )
        }
    }

    fun setProjectCover(projectId: String, base64: String) {
        viewModelScope.launch {
            ProjectRepository.setProjectCover(
                projectId = projectId,
                base64Image = base64,
                onSuccess = {
                    // Update selected project
                    selectedProjectData = selectedProjectData?.toMutableMap()?.apply {
                        this["coverImageBase64"] = base64
                    }

                    // Update projects list
                    val index = _projects.indexOfFirst { it["id"] == projectId }
                    if (index != -1) {
                        _projects[index] = _projects[index].toMutableMap().apply {
                            this["coverImageBase64"] = base64
                        }
                    }
                },
                onFailure = { }
            )
        }
    }

    fun updateProjects(newProjects: List<Map<String, Any>>) {
        _projects.clear()
        _projects.addAll(newProjects)
    }

    fun deleteImageFromProject(projectId: String, base64: String) {
        viewModelScope.launch {
            ProjectRepository.deleteImageFromProject(
                projectId = projectId,
                base64Image = base64,
                onSuccess = {
                    // Update selected project
                    selectedProjectData?.let { current ->
                        val currentList = (current["imageBase64List"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                        val updatedList = currentList.filter { it != base64 }
                        selectedProjectData = current.toMutableMap().apply { this["imageBase64List"] = updatedList }
                    }

                    // Update projects list
                    val index = _projects.indexOfFirst { it["id"] == projectId }
                    if (index != -1) {
                        val current = _projects[index]
                        val currentList = (current["imageBase64List"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                        val updatedList = currentList.filter { it != base64 }
                        _projects[index] = current.toMutableMap().apply { this["imageBase64List"] = updatedList }
                    }
                },
                onFailure = { }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        ProjectRepository.removeListeners()
    }
}