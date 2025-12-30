// components/BottomNavigationBar.kt
package com.example.cpms.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cpms.viewmodel.ChatViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun BottomNavigationBar(
    selectedItem: String,
    onItemSelected: (String) -> Unit,
    chatViewModel: ChatViewModel = viewModel()
) {
    var notificationUnreadCount by remember { mutableIntStateOf(0) }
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

    // Initialize chat unread count listener
    LaunchedEffect(currentUid) {
        if (currentUid != null) {
            scope.launch {
                chatViewModel.loadCompanyId()
                chatViewModel.listenToChatRooms()
            }
        }
    }

    // Get total chat unread count from ChatViewModel
    val chatUnreadCount = chatViewModel.totalUnreadCount.value

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(72.dp),
            shape = RoundedCornerShape(36.dp),
            shadowElevation = 16.dp,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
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
                    val isSelected = selectedItem == item

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            onClick = { onItemSelected(item) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = when (item) {
                                        "Dashboard" -> if (isSelected) Icons.Filled.Speed else Icons.Outlined.Speed
                                        "Tasks" -> if (isSelected) Icons.Filled.Assignment else Icons.Outlined.Assignment
                                        "Chat" -> if (isSelected) Icons.Filled.Chat else Icons.Outlined.Chat
                                        "Notify" -> if (isSelected) Icons.Filled.Notifications else Icons.Outlined.Notifications
                                        "Profile" -> if (isSelected) Icons.Filled.Person else Icons.Outlined.Person
                                        "Logout" -> Icons.Outlined.ExitToApp
                                        else -> Icons.Outlined.Person
                                    },
                                    contentDescription = item,
                                    tint = if (isSelected)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        // Badge for Chat (unread messages)
                        if (item == "Chat" && chatUnreadCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
                            ) {
                                Text(
                                    if (chatUnreadCount > 99) "99+" else chatUnreadCount.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Badge for Notify (unread notifications)
                        if (item == "Notify" && notificationUnreadCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 4.dp, y = (-4).dp)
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