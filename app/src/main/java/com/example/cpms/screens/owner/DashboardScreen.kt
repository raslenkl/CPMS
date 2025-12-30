// screens/DashboardScreen.kt
package com.example.cpms.screens.owner

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.cpms.NoInternetBanner
import com.example.cpms.R
import com.example.cpms.components.AddProjectPopup
import com.example.cpms.components.ProjectCardStyled
import com.example.cpms.data.ProjectRepository
import com.example.cpms.navigation.Screen
import com.example.cpms.utils.ImageUtils
import com.example.cpms.viewmodel.ProjectViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(navController: NavController, viewModel: ProjectViewModel = viewModel()) {
    var showAddPopup by remember { mutableStateOf(false) }
    var userName by remember { mutableStateOf("Your Name") }
    var companyName by remember { mutableStateOf("Your Company") }
    var profilePhoto by remember { mutableStateOf<String?>(null) }

    NoInternetBanner()

    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@LaunchedEffect
        val userDoc = FirebaseFirestore.getInstance().collection("users").document(uid).get().await()
        val firstName = userDoc.getString("firstName") ?: ""
        val lastName = userDoc.getString("lastName") ?: ""
        profilePhoto = userDoc.getString("profilePhoto")
        val companyId = userDoc.getString("companyId") ?: return@LaunchedEffect
        val companyDoc = FirebaseFirestore.getInstance()
            .collection("companies")
            .document(companyId)
            .get()
            .await()

        userName = "$firstName $lastName".trim().ifEmpty { "User" }
        companyName = companyDoc.getString("name") ?: "Your Company"

        ProjectRepository.getProjectsLive { projects ->
            viewModel.updateProjects(projects)
        }
    }

    if (showAddPopup) {
        AddProjectPopup(onDismiss = { showAddPopup = false })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 🌈 GRADIENT HEADER - KEPT!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
                .padding(top = WindowInsets.statusBars
                    .asPaddingValues()
                    .calculateTopPadding())
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        "Welcome back!",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                        fontSize = 18.sp,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        userName,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                // Profile Photo
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                        )
                        .border(
                            2.dp,
                            MaterialTheme.colorScheme.onPrimary,
                            CircleShape
                        )
                        .clickable { navController.navigate(Screen.Profile.route) },
                    contentAlignment = Alignment.Center
                ) {
                    if (profilePhoto != null) {
                        val bitmap = remember(profilePhoto) {
                            ImageUtils.base64ToBitmap(profilePhoto!!)
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Profile",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.profile_image),
                                contentDescription = "Profile",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.profile_image),
                            contentDescription = "Profile",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }

        // MAIN CONTENT
        Box(modifier = Modifier.weight(1f)) {
            if (viewModel.projects.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_no_projects),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(100.dp)
                    )
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "No projects yet",
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tap + to create your first project",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text(
                            "$companyName's Projects",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(Modifier.height(16.dp))
                    }

                    items(viewModel.projects, key = { it["id"] as String }) { projectMap ->
                        val projectId = projectMap["id"] as String

                        ProjectCardStyled(
                            projectId = projectId,
                            projectData = projectMap,
                            onClick = {
                                viewModel.selectProject(projectId, projectMap)
                                navController.navigate(Screen.ProjectDetails.route)
                            },
                            onDelete = {
                                viewModel.deleteProject(projectId)
                            }
                        )
                    }
                }
            }
        }
    }

    // FAB
    Box(modifier = Modifier.fillMaxSize()) {
        FloatingActionButton(
            onClick = { showAddPopup = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .padding(24.dp)
                .align(Alignment.BottomEnd)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Project")
        }
    }
}