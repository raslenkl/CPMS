// viewmodel/ChatViewModel.kt
package com.example.cpms.viewmodel

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.delay
data class ChatRoom(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val projectId: String? = null,
    val lastMessage: String = "",
    val lastMessageTime: Timestamp? = null,
    val unreadCount: Int = 0,
    val participants: List<String> = emptyList()
)

data class ChatMessage(
    val id: String = "",
    val chatId: String = "",
    val text: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderProfilePhoto: String? = null,
    val imageBase64: String? = null,
    val sentAt: Timestamp? = null,
    val readBy: List<String> = emptyList(),
    val edited: Boolean = false,
    val reactions: Map<String, List<String>> = emptyMap()
)

data class TypingUser(
    val userId: String,
    val userName: String,
    val timestamp: Long
)

class ChatViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    var chatRooms = mutableStateListOf<ChatRoom>()
    var messages = mutableStateListOf<ChatMessage>()
    var currentChatName = mutableStateOf("")
    var currentChatId = mutableStateOf("")
    var companyId = mutableStateOf<String?>(null)
    var typingUsers = mutableStateListOf<TypingUser>()
    var errorMessage = mutableStateOf<String?>(null)
    var isSending = mutableStateOf(false)
    var totalUnreadCount = mutableStateOf(0) // NEW: Total unread across all chats

    private var chatListener: ListenerRegistration? = null
    private var messageListener: ListenerRegistration? = null
    private var typingListener: ListenerRegistration? = null
    private val chatMessageListeners = mutableMapOf<String, ListenerRegistration>() // NEW

    suspend fun loadCompanyId() {
        try {
            val userDoc = db.collection("users").document(currentUserId).get().await()
            companyId.value = userDoc.getString("companyId")
        } catch (e: Exception) {
            errorMessage.value = "Error loading company: ${e.message}"
        }
    }

    fun listenToChatRooms() {
        val cId = companyId.value ?: return

        chatListener?.remove()

        // Clear old message listeners
        chatMessageListeners.values.forEach { it.remove() }
        chatMessageListeners.clear()

        chatListener = db.collection("companies")
            .document(cId)
            .collection("chats")
            .orderBy("lastMessageTime", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    errorMessage.value = "Error loading chats: ${error.message}"
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                val chatIds = snapshot.documents.map { it.id }

                // Set up real-time listeners for unread counts
                chatIds.forEach { chatId ->
                    if (!chatMessageListeners.containsKey(chatId)) {
                        setupUnreadListener(chatId, cId)
                    }
                }

                // Initial load of chat rooms
                viewModelScope.launch {
                    val updatedChats = snapshot.documents.mapNotNull { doc ->
                        try {
                            ChatRoom(
                                id = doc.id,
                                name = doc.getString("name") ?: "Chat",
                                type = doc.getString("type") ?: "company",
                                projectId = doc.getString("projectId"),
                                lastMessage = doc.getString("lastMessage") ?: "",
                                lastMessageTime = doc.getTimestamp("lastMessageTime"),
                                unreadCount = 0, // Will be updated by listener
                                participants = doc.get("participants") as? List<String> ?: emptyList()
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }

                    chatRooms.clear()
                    chatRooms.addAll(updatedChats)
                }
            }
    }

    // NEW: Real-time listener for unread count per chat
    private fun setupUnreadListener(chatId: String, companyId: String) {
        val listener = db.collection("companies")
            .document(companyId)
            .collection("chats")
            .document(chatId)
            .collection("messages")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                val unreadCount = snapshot.documents.count { doc ->
                    val readBy = doc.get("readBy") as? List<String> ?: emptyList()
                    val senderId = doc.getString("senderId") ?: ""
                    !readBy.contains(currentUserId) && senderId != currentUserId
                }

                // Update the specific chat's unread count
                val index = chatRooms.indexOfFirst { it.id == chatId }
                if (index != -1) {
                    val chat = chatRooms[index]
                    chatRooms[index] = chat.copy(unreadCount = unreadCount)
                }

                // Update total unread count
                updateTotalUnreadCount()
            }

        chatMessageListeners[chatId] = listener
    }

    // NEW: Calculate total unread count across all chats
    private fun updateTotalUnreadCount() {
        totalUnreadCount.value = chatRooms.sumOf { it.unreadCount }
    }

    fun listenToMessages(chatId: String) {
        val cId = companyId.value ?: return
        currentChatId.value = chatId

        messageListener?.remove()
        messages.clear()

        val messagesRef = db.collection("companies")
            .document(cId)
            .collection("chats")
            .document(chatId)
            .collection("messages")
            .orderBy("sentAt", Query.Direction.ASCENDING)

        messageListener = messagesRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                errorMessage.value = "Error loading messages: ${error.message}"
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener

            snapshot.documentChanges.forEach { change ->
                val doc = change.document
                val message = try {
                    ChatMessage(
                        id = doc.id,
                        chatId = chatId,
                        text = doc.getString("text") ?: "",
                        senderId = doc.getString("senderId") ?: "",
                        senderName = doc.getString("senderName") ?: "Unknown",
                        senderProfilePhoto = doc.getString("senderProfilePhoto"),
                        imageBase64 = doc.getString("imageBase64"),
                        sentAt = doc.getTimestamp("sentAt"),
                        readBy = doc.get("readBy") as? List<String> ?: emptyList(),
                        edited = doc.getBoolean("edited") ?: false,
                        reactions = doc.get("reactions") as? Map<String, List<String>> ?: emptyMap()
                    )
                } catch (e: Exception) {
                    null
                }

                when (change.type) {
                    com.google.firebase.firestore.DocumentChange.Type.ADDED -> {
                        message?.let {
                            if (!messages.any { it.id == message.id }) {
                                messages.add(message)
                            }
                        }
                    }
                    com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                        message?.let {
                            val index = messages.indexOfFirst { it.id == message.id }
                            if (index != -1) {
                                messages[index] = message
                            }
                        }
                    }
                    com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {
                        messages.removeAll { it.id == doc.id }
                    }
                }
            }
        }

        // Mark messages as read when opening chat
        viewModelScope.launch {
            delay(500) // Small delay to ensure messages are loaded
            markMessagesAsRead(chatId, cId)
        }
    }

    fun listenToTypingIndicators(chatId: String) {
        val cId = companyId.value ?: return

        typingListener?.remove()
        typingListener = db.collection("companies")
            .document(cId)
            .collection("chats")
            .document(chatId)
            .collection("typing")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                val now = System.currentTimeMillis()
                typingUsers.clear()
                typingUsers.addAll(
                    snapshot.documents.mapNotNull { doc ->
                        val userId = doc.id
                        val userName = doc.getString("userName") ?: "Someone"
                        val timestamp = doc.getLong("timestamp") ?: 0

                        if (userId != currentUserId && now - timestamp < 3000) {
                            TypingUser(userId, userName, timestamp)
                        } else null
                    }
                )
            }
    }

    suspend fun sendMessage(chatId: String, text: String, imageBase64: String? = null) {
        val cId = companyId.value ?: return
        if (text.isBlank() && imageBase64 == null) return

        isSending.value = true
        errorMessage.value = null

        try {
            val userDoc = db.collection("users").document(currentUserId).get().await()
            val firstName = userDoc.getString("firstName") ?: ""
            val lastName = userDoc.getString("lastName") ?: ""
            val senderName = "$firstName $lastName".trim().ifBlank { "Unknown" }

            // Try to get profile photo, but don't fail if it doesn't exist
            val profilePhoto = try {
                userDoc.getString("profilePhoto")
            } catch (e: Exception) {
                null
            }

            val messageData = hashMapOf(
                "chatId" to chatId,
                "text" to text.trim(),
                "senderId" to currentUserId,
                "senderName" to senderName,
                "sentAt" to Timestamp.now(),
                "readBy" to listOf(currentUserId),
                "edited" to false,
                "reactions" to emptyMap<String, List<String>>()
            )

            // Only add profile photo if it exists
            if (!profilePhoto.isNullOrBlank()) {
                messageData["senderProfilePhoto"] = profilePhoto
            }

            if (imageBase64 != null) {
                messageData["imageBase64"] = imageBase64
            }

            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .collection("messages")
                .add(messageData)
                .await()

            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .update(
                    mapOf(
                        "lastMessage" to if (imageBase64 != null) "📷 Photo" else text.trim(),
                        "lastMessageTime" to Timestamp.now()
                    )
                )
                .await()

            clearTypingIndicator(chatId)

        } catch (e: Exception) {
            errorMessage.value = "Failed to send message: ${e.message}"
        } finally {
            isSending.value = false
        }
    }

    suspend fun sendTypingIndicator(chatId: String) {
        val cId = companyId.value ?: return

        try {
            val userDoc = db.collection("users").document(currentUserId).get().await()
            val firstName = userDoc.getString("firstName") ?: ""
            val lastName = userDoc.getString("lastName") ?: ""
            val userName = "$firstName $lastName".trim().ifBlank { "User" }

            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .collection("typing")
                .document(currentUserId)
                .set(
                    mapOf(
                        "userName" to userName,
                        "timestamp" to System.currentTimeMillis()
                    )
                )
                .await()
        } catch (e: Exception) {
            // Silent fail
        }
    }

    suspend fun clearTypingIndicator(chatId: String) {
        val cId = companyId.value ?: return

        try {
            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .collection("typing")
                .document(currentUserId)
                .delete()
                .await()
        } catch (e: Exception) {
            // Silent fail
        }
    }

    private suspend fun markMessagesAsRead(chatId: String, companyId: String) {
        try {
            val unreadMessages = messages.filter {
                !it.readBy.contains(currentUserId) && it.senderId != currentUserId
            }

            unreadMessages.forEach { msg ->
                db.collection("companies")
                    .document(companyId)
                    .collection("chats")
                    .document(chatId)
                    .collection("messages")
                    .document(msg.id)
                    .update("readBy", com.google.firebase.firestore.FieldValue.arrayUnion(currentUserId))
                    .await()
            }
        } catch (e: Exception) {
            println("Error marking as read: ${e.message}")
        }
    }

    suspend fun editMessage(messageId: String, newText: String) {
        val cId = companyId.value ?: return
        val chatId = currentChatId.value
        if (newText.isBlank()) return

        try {
            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)
                .update(
                    mapOf(
                        "text" to newText.trim(),
                        "edited" to true
                    )
                )
                .await()
        } catch (e: Exception) {
            errorMessage.value = "Failed to edit message: ${e.message}"
        }
    }

    suspend fun deleteMessage(messageId: String) {
        val cId = companyId.value ?: return
        val chatId = currentChatId.value

        try {
            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)
                .delete()
                .await()
        } catch (e: Exception) {
            errorMessage.value = "Failed to delete message: ${e.message}"
        }
    }

    suspend fun addReaction(messageId: String, emoji: String) {
        val cId = companyId.value ?: return
        val chatId = currentChatId.value

        try {
            val messageDoc = db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)
                .get()
                .await()

            val reactions = messageDoc.get("reactions") as? MutableMap<String, MutableList<String>>
                ?: mutableMapOf()

            val userList = reactions[emoji]?.toMutableList() ?: mutableListOf()

            if (userList.contains(currentUserId)) {
                userList.remove(currentUserId)
            } else {
                userList.add(currentUserId)
            }

            if (userList.isEmpty()) {
                reactions.remove(emoji)
            } else {
                reactions[emoji] = userList
            }

            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .collection("messages")
                .document(messageId)
                .update("reactions", reactions)
                .await()

        } catch (e: Exception) {
            errorMessage.value = "Failed to add reaction: ${e.message}"
        }
    }

    suspend fun createProjectChat(projectId: String, projectName: String) {
        val cId = companyId.value ?: return

        try {
            val chatData = hashMapOf(
                "name" to projectName,
                "type" to "project",
                "projectId" to projectId,
                "lastMessage" to "",
                "lastMessageTime" to Timestamp.now(),
                "participants" to emptyList<String>()
            )

            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document("project_$projectId")
                .set(chatData)
                .await()
        } catch (e: Exception) {
            errorMessage.value = "Failed to create project chat: ${e.message}"
        }
    }

    suspend fun createCompanyChat(companyName: String) {
        val cId = companyId.value ?: return

        try {
            val chatData = hashMapOf(
                "name" to "$companyName - Company Chat",
                "type" to "company",
                "lastMessage" to "Welcome to the company chat!",
                "lastMessageTime" to Timestamp.now(),
                "participants" to emptyList<String>()
            )

            db.collection("companies")
                .document(cId)
                .collection("chats")
                .document("company_chat")
                .set(chatData)
                .await()
        } catch (e: Exception) {
            errorMessage.value = "Failed to create company chat: ${e.message}"
        }
    }

    suspend fun deleteChat(chatId: String) {
        val cId = companyId.value ?: return

        try {
            val chatDoc = db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .get()
                .await()

            if (chatDoc.getString("ownerId") != currentUserId) {
                errorMessage.value = "Only owner can delete chat"
                return
            }

            val messagesSnap = db.collection("companies")
                .document(cId)
                .collection("chats")
                .document(chatId)
                .collection("messages")
                .get()
                .await()

            messagesSnap.documents.forEach {
                it.reference.delete()
            }

            chatDoc.reference.delete().await()
        } catch (e: Exception) {
            errorMessage.value = "Failed to delete chat: ${e.message}"
        }
    }

    fun cleanup() {
        chatListener?.remove()
        messageListener?.remove()
        typingListener?.remove()
        chatMessageListeners.values.forEach { it.remove() }
        chatMessageListeners.clear()

        viewModelScope.launch {
            if (currentChatId.value.isNotEmpty()) {
                clearTypingIndicator(currentChatId.value)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cleanup()
    }
}

// Add this missing import
