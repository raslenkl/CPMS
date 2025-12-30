// navigation/CPMSNavHost.kt
package com.example.cpms.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.cpms.screens.*
import com.example.cpms.screens.login.LoginScreen
import com.example.cpms.screens.login.WelcomeScreen
import com.example.cpms.screens.owner.DashboardScreen
import com.example.cpms.viewmodel.ChatViewModel
import com.example.cpms.viewmodel.ProjectViewModel
import com.example.cpms.viewmodel.ThemeViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

@Composable
fun CPMSNavHost(
    navController: NavHostController,
    viewModel: ProjectViewModel,
    themeViewModel: ThemeViewModel // Add this

) {
    var startDestination by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val currentUser = FirebaseAuth.getInstance().currentUser

    LaunchedEffect(Unit) {
        isLoading = true
        startDestination = if (currentUser != null) {
            try {
                val userDoc = FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(currentUser.uid)
                    .get()
                    .await()

                when (userDoc.getString("role")) {
                    "owner" -> Screen.Dashboard.route
                    "staff" -> Screen.StaffDashboard.route
                    else -> Screen.Welcome.route
                }
            } catch (e: Exception) {
                Screen.Welcome.route
            }
        } else {
            Screen.Welcome.route
        }
        isLoading = false
    }

    if (isLoading || startDestination == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Color(0xFF4A148C))
        }
    } else {
        NavHost(navController = navController, startDestination = startDestination!!) {

            // Welcome & Auth
            composable(Screen.Welcome.route) {
                WelcomeScreen(navController)
            }

            composable(Screen.Login.route) {
                var loginError by remember { mutableStateOf<String?>(null) }

                LoginScreen(
                    onLoginClick = { email, password ->
                        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                            .addOnSuccessListener {
                                val uid = FirebaseAuth.getInstance().currentUser?.uid
                                if (uid != null) {
                                    FirebaseFirestore.getInstance()
                                        .collection("users")
                                        .document(uid)
                                        .get()
                                        .addOnSuccessListener { userDoc ->
                                            val isDisabled = userDoc.getBoolean("disabled") ?: false
                                            if (isDisabled) {
                                                FirebaseAuth.getInstance().signOut()
                                                loginError = "Account has been disabled"
                                                return@addOnSuccessListener
                                            }

                                            val role = userDoc.getString("role")
                                            when (role) {
                                                "owner" -> navController.navigate(Screen.Dashboard.route) {
                                                    popUpTo(Screen.Welcome.route) { inclusive = true }
                                                }
                                                "staff" -> navController.navigate(Screen.StaffDashboard.route) {
                                                    popUpTo(Screen.Welcome.route) { inclusive = true }
                                                }
                                                else -> {
                                                    FirebaseAuth.getInstance().signOut()
                                                    loginError = "Invalid account"
                                                }
                                            }
                                        }
                                }
                            }
                            .addOnFailureListener { exception ->
                                loginError = exception.message ?: "Login failed"
                            }
                    },
                    onForgotPassword = { }
                )
            }

            composable(Screen.CompanySetup.route) {
                CompanySetupScreen(navController)
            }

            composable(Screen.JoinCompany.route) {
                JoinCompanyScreen(navController)
            }

            // Owner Dashboard with NavBar
            composable(Screen.Dashboard.route) {
                ScreenWithNavBar(navController, "Dashboard") {
                    DashboardScreen(navController, viewModel)
                }
            }

            // Staff Dashboard with NavBar
            composable(Screen.StaffDashboard.route) {
                ScreenWithNavBar(navController, "Tasks") {
                    StaffDashboardScreen(navController)
                }
            }

            // Project Details (Owner only)
            composable(Screen.ProjectDetails.route) {
                ProjectDetailsScreen(navController, viewModel)
            }

            // Task Detail (Staff)
            composable(
                route = Screen.TaskDetail.route,
                arguments = listOf(
                    navArgument("companyId") { type = NavType.StringType },
                    navArgument("projectId") { type = NavType.StringType },
                    navArgument("taskId") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val companyId = backStackEntry.arguments?.getString("companyId") ?: ""
                val projectId = backStackEntry.arguments?.getString("projectId") ?: ""
                val taskId = backStackEntry.arguments?.getString("taskId") ?: ""
                TaskDetailScreen(navController, companyId, projectId, taskId)
            }

            // Notifications with NavBar
            composable(Screen.Notify.route) {
                ScreenWithNavBar(navController, "Notify") {
                    NotifyScreen(navController)
                }
            }

            // Chat List with NavBar
            composable(Screen.ChatList.route) {
                ScreenWithNavBar(navController, "Chat") {
                    ChatListScreen(navController) }

            }
            composable(
                route = Screen.ChatRoom.route,
                arguments = listOf(navArgument("chatId") { type = NavType.StringType })
            ) {backStackEntry ->
                val chatId = backStackEntry.arguments?.getString("chatId")!!

                val chatViewModel: ChatViewModel = viewModel()

                ChatRoomScreen(
                    navController = navController,
                    chatId = chatId,
                    chatViewModel = chatViewModel
                )            }

            // Profile with NavBar
            composable(Screen.Profile.route) {
                ScreenWithNavBar(navController, "Profile") {
                    ProfileScreen(navController, themeViewModel)
                }
            }

            // Company Settings (Owner only)
            composable(Screen.CompanySettings.route) {
                CompanySettingsScreen(navController)
            }
        }
    }
}