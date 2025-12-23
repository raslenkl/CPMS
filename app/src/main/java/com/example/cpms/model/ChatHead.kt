// model/ChatHead.kt
package com.example.cpms.model

data class ChatHead(
    val chatId: String = "",              // Firestore document ID
    val name: String = "",                // Chat title (e.g., project name or group)
    val lastMessage: String = "",
    val lastMessageTime: com.google.firebase.Timestamp? = null,  // Use Timestamp
    val unreadCount: Int = 0,
    val memberIds: List<String> = emptyList(),  // List of userIds in chat
    val isGroup: Boolean = false          // true if project chat, false if DM
)