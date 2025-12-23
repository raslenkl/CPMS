// components/BottomNavigationBar.kt
package com.example.cpms.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cpms.ui.theme.NavBarColor
import com.example.cpms.ui.theme.NavIconSelected
import com.example.cpms.ui.theme.NavIconUnselected
import com.example.cpms.viewmodel.ChatViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun BottomNavigationBar(
    selectedItem: String,
    onItemSelected: (String) -> Unit,
    chatViewModel: ChatViewModel = viewModel() // ADD THIS PARAMETER
) {
    var notificationUnreadCount by remember { mutableStateOf(0) }
    var userRole by remember { mutableStateOf<String?>(null) }
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid
    val scope = rememberCoroutineScope()

    // Get user role and notification unread count
    LaunchedEffect(currentUid) {
        if (currentUid == null) {
            notificationUnreadCount = 0
            return@LaunchedEffect
        }

        // Get user role
        try {
            val userDoc = FirebaseFirestore.getInstance()
                .collection("users")
                .document(currentUid)
                .get()
                .await()
            userRole = userDoc.getString("role")
        } catch (e: Exception) {
            println("Error fetching role: ${e.message}")
        }

        // Listen for unread notifications
        FirebaseFirestore.getInstance()
            .collection("notifications")
            .whereEqualTo("userId", currentUid)
            .whereEqualTo("read", false)
            .addSnapshotListener { snapshot, _ ->
                notificationUnreadCount = snapshot?.size() ?: 0
            }
    }

    // NEW: Initialize chat unread count listener
    LaunchedEffect(currentUid) {
        if (currentUid != null) {
            scope.launch {
                chatViewModel.loadCompanyId()
                chatViewModel.listenToChatRooms()
            }
        }
    }

    // NEW: Get total chat unread count from ChatViewModel
    val chatUnreadCount = chatViewModel.totalUnreadCount.value

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(60.dp),
            shape = RoundedCornerShape(30.dp),
            shadowElevation = 10.dp,
            color = NavBarColor
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Different items based on role
                val items = when (userRole) {
                    "owner" -> listOf("Dashboard", "Chat", "Notify", "Profile", "Logout")
                    "staff" -> listOf("Tasks", "Chat", "Notify", "Profile", "Logout")
                    else -> listOf("Dashboard", "Chat", "Notify", "Profile", "Logout")
                }

                items.forEach { item ->
                    Box(contentAlignment = Alignment.Center) {
                        IconButton(onClick = { onItemSelected(item) }) {
                            Icon(
                                imageVector = when (item) {
                                    "Dashboard" -> Icons.Outlined.Speed
                                    "Tasks" -> Icons.Default.Assignment
                                    "Chat" -> Icons.Default.Chat
                                    "Notify" -> Icons.Default.Notifications
                                    "Logout" -> Icons.Default.ExitToApp
                                    else -> Icons.Default.Person
                                },
                                contentDescription = item,
                                tint = if (selectedItem == item) NavIconSelected else NavIconUnselected,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        // NEW: Badge for Chat (unread messages from all chats)
                        if (item == "Chat" && chatUnreadCount > 0) {
                            Badge(
                                containerColor = Color.Red,
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 8.dp, y = (-8).dp)
                            ) {
                                Text(
                                    if (chatUnreadCount > 99) "99+" else chatUnreadCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Badge for Notify (unread notifications) - UNCHANGED
                        if (item == "Notify" && notificationUnreadCount > 0) {
                            Badge(
                                containerColor = Color.Red,
                                contentColor = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 8.dp, y = (-8).dp)
                            ) {
                                Text(
                                    if (notificationUnreadCount > 99) "99+" else notificationUnreadCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}