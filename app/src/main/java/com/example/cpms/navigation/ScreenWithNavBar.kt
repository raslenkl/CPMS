// navigation/ScreenWithNavBar.kt
package com.example.cpms.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.cpms.components.BottomNavigationBar
import com.example.cpms.ui.theme.*
import com.example.cpms.viewmodel.ChatViewModel
import com.google.firebase.auth.FirebaseAuth

@Composable
fun ScreenWithNavBar(
    navController: NavHostController,
    selectedItem: String,
    chatViewModel: ChatViewModel = viewModel(), // NEW: ChatViewModel parameter
    content: @Composable () -> Unit
) {
    var selected by remember { mutableStateOf(selectedItem) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DashboardBackground)
    ) {
        // Main content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 90.dp)
        ) {
            content()
        }

        // Custom navbar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) {
            BottomNavigationBar(
                selectedItem = selected,
                onItemSelected = { item ->
                    when (item) {
                        "Logout" -> showLogoutDialog = true
                        else -> {
                            selected = item
                            when (item) {
                                "Dashboard" -> navController.navigate(Screen.Dashboard.route) {
                                    popUpTo(navController.graph.startDestinationId)
                                    launchSingleTop = true
                                }
                                "Tasks" -> navController.navigate(Screen.StaffDashboard.route) {
                                    popUpTo(navController.graph.startDestinationId)
                                    launchSingleTop = true
                                }
                                "Notify" -> navController.navigate(Screen.Notify.route) {
                                    popUpTo(navController.graph.startDestinationId)
                                    launchSingleTop = true
                                }
                                "Chat" -> navController.navigate(Screen.ChatList.route) {
                                    popUpTo(navController.graph.startDestinationId)
                                    launchSingleTop = true
                                }
                                "Profile" -> navController.navigate(Screen.Profile.route) {
                                    popUpTo(navController.graph.startDestinationId)
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                },
                chatViewModel = chatViewModel // NEW: Pass ChatViewModel
            )
        }

        // Logout Dialog
        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = { Text("Logout?", color = TextWhite) },
                text = { Text("Are you sure you want to log out?", color = TextWhite) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLogoutDialog = false
                            FirebaseAuth.getInstance().signOut()

                            // Navigate to Welcome with complete clear
                            navController.navigate(Screen.Welcome.route) {
                                // Remove all screens from back stack
                                popUpTo(navController.graph.id) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    ) {
                        Text("Yes", color = TextWhite)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutDialog = false }) {
                        Text("Cancel", color = ProgressBarColor)
                    }
                },
                containerColor = DarkSurface,
                tonalElevation = 8.dp
            )
        }
    }
}