// screens/ProfileScreen.kt
package com.example.cpms.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.cpms.navigation.Screen
import com.example.cpms.ui.theme.*
import com.example.cpms.utils.ImageUtils
import com.example.cpms.viewmodel.ThemeViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class UserProfile(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val contact: String = "",
    val role: String = "",
    val companyName: String = "",
    val profilePhoto: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController, themeViewModel: ThemeViewModel = viewModel()) {
    var userProfile by remember { mutableStateOf<UserProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var isEditing by remember { mutableStateOf(false) }

    // Edit fields
    var editFirstName by remember { mutableStateOf("") }
    var editLastName by remember { mutableStateOf("") }
    var editContact by remember { mutableStateOf("") }
    var editProfilePhoto by remember { mutableStateOf<String?>(null) }

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid

    // Image picker
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let {
            val base64 = ImageUtils.uriToBase64(context, it)
            editProfilePhoto = base64
        }
    }

    // Load user profile
    LaunchedEffect(currentUid) {
        if (currentUid == null) {
            loading = false
            return@LaunchedEffect
        }

        try {
            val userDoc = FirebaseFirestore.getInstance()
                .collection("users")
                .document(currentUid)
                .get()
                .await()

            val companyId = userDoc.getString("companyId")
            var companyName = "N/A"

            if (companyId != null) {
                val companyDoc = FirebaseFirestore.getInstance()
                    .collection("companies")
                    .document(companyId)
                    .get()
                    .await()
                companyName = companyDoc.getString("name") ?: "Unknown Company"
            }

            userProfile = UserProfile(
                firstName = userDoc.getString("firstName") ?: "",
                lastName = userDoc.getString("lastName") ?: "",
                email = userDoc.getString("email") ?: "",
                contact = userDoc.getString("contact") ?: "",
                role = userDoc.getString("role") ?: "",
                companyName = companyName,
                profilePhoto = userDoc.getString("profilePhoto")
            )

            // Initialize edit fields
            editFirstName = userProfile!!.firstName
            editLastName = userProfile!!.lastName
            editContact = userProfile!!.contact
            editProfilePhoto = userProfile!!.profilePhoto

        } catch (e: Exception) {
            errorMessage = "Failed to load profile: ${e.message}"
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Profile", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                actions = {
                    if (!isEditing) {
                        IconButton(onClick = { isEditing = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (userProfile == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Failed to load profile", color = MaterialTheme.colorScheme.onPrimary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header with gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Profile Photo
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
                                .border(4.dp, MaterialTheme.colorScheme.onPrimary, CircleShape)
                                .clickable(enabled = isEditing) {
                                    if (isEditing) imagePicker.launch("image/*")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            val photoToShow = if (isEditing) editProfilePhoto else userProfile!!.profilePhoto

                            if (photoToShow != null) {
                                val bitmap = remember(photoToShow) { ImageUtils.base64ToBitmap(photoToShow) }
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Profile Photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            } else {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = "Default Profile",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(60.dp)
                                )
                            }

                            if (isEditing) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.3f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.CameraAlt,
                                        contentDescription = "Change Photo",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        if (!isEditing) {
                            Text(
                                "${userProfile!!.firstName} ${userProfile!!.lastName}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(8.dp))

                            Surface(
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    userProfile!!.role.replaceFirstChar { it.uppercase() },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Medium,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }

                // Profile Information Cards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isEditing) {
                        // Edit Mode
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    "Edit Profile",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(Modifier.height(20.dp))

                                OutlinedTextField(
                                    value = editFirstName,
                                    onValueChange = { editFirstName = it },
                                    label = { Text("First Name") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        focusedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )

                                Spacer(Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = editLastName,
                                    onValueChange = { editLastName = it },
                                    label = { Text("Last Name") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        focusedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )

                                Spacer(Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = editContact,
                                    onValueChange = { editContact = it },
                                    label = { Text("Contact Number") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        focusedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )

                                if (errorMessage.isNotEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                                }

                                if (successMessage.isNotEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    Text(successMessage, color = Color(0xFF4CAF50), style = MaterialTheme.typography.bodyMedium)
                                }

                                Spacer(Modifier.height(20.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            isEditing = false
                                            editFirstName = userProfile!!.firstName
                                            editLastName = userProfile!!.lastName
                                            editContact = userProfile!!.contact
                                            editProfilePhoto = userProfile!!.profilePhoto
                                            errorMessage = ""
                                            successMessage = ""
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    ) {
                                        Text("Cancel")
                                    }

                                    Button(
                                        onClick = {
                                            if (editFirstName.isBlank() || editLastName.isBlank()) {
                                                errorMessage = "Name fields cannot be empty"
                                                return@Button
                                            }

                                            saving = true
                                            errorMessage = ""
                                            successMessage = ""

                                            scope.launch {
                                                try {
                                                    val updates = mutableMapOf<String, Any>(
                                                        "firstName" to editFirstName.trim(),
                                                        "lastName" to editLastName.trim(),
                                                        "contact" to editContact.trim()
                                                    )

                                                    if (editProfilePhoto != userProfile!!.profilePhoto) {
                                                        editProfilePhoto?.let { updates["profilePhoto"] = it }
                                                    }

                                                    FirebaseFirestore.getInstance()
                                                        .collection("users")
                                                        .document(currentUid!!)
                                                        .update(updates)
                                                        .await()

                                                    // Update local state
                                                    userProfile = userProfile!!.copy(
                                                        firstName = editFirstName.trim(),
                                                        lastName = editLastName.trim(),
                                                        contact = editContact.trim(),
                                                        profilePhoto = editProfilePhoto
                                                    )

                                                    successMessage = "Profile updated successfully!"
                                                    saving = false

                                                    kotlinx.coroutines.delay(1500)
                                                    isEditing = false
                                                    successMessage = ""

                                                } catch (e: Exception) {
                                                    errorMessage = "Failed to update: ${e.message}"
                                                    saving = false
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        enabled = !saving,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        )
                                    ) {
                                        if (saving) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text("Save")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // View Mode
                        ProfileInfoCard(
                            icon = Icons.Default.Email,
                            label = "Email",
                            value = userProfile!!.email
                        )

                        ProfileInfoCard(
                            icon = Icons.Default.Phone,
                            label = "Contact",
                            value = userProfile!!.contact.ifEmpty { "Not provided" }
                        )

                        ProfileInfoCard(
                            icon = Icons.Default.Business,
                            label = "Company",
                            value = userProfile!!.companyName
                        )

                        ProfileInfoCard(
                            icon = Icons.Default.AdminPanelSettings,
                            label = "Role",
                            value = userProfile!!.role.replaceFirstChar { it.uppercase() }
                        )
                    }
                    // APPEARANCE CARD
                    if (!isEditing) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    "Appearance",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(Modifier.height(16.dp))

                                // Theme Preview Cards
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Light Mode Card
                                    ThemePreviewCard(
                                        selected = !themeViewModel.isDarkMode.value,
                                        onClick = {
                                            themeViewModel.setTheme(false)
                                            themeViewModel.saveThemePreference(context)
                                        },
                                        title = "Light",
                                        icon = Icons.Default.LightMode,
                                        modifier = Modifier.weight(1f)
                                    )

                                    // Dark Mode Card
                                    ThemePreviewCard(
                                        selected = themeViewModel.isDarkMode.value,
                                        onClick = {
                                            themeViewModel.setTheme(true)
                                            themeViewModel.saveThemePreference(context)
                                        },
                                        title = "Dark",
                                        icon = Icons.Default.DarkMode,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Account Actions (always visible)
                    if (!isEditing) {
                        Spacer(Modifier.height(8.dp))

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    "Account Settings",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(Modifier.height(16.dp))

                                // Manage Company - Only for Owners
                                if (userProfile!!.role == "owner") {
                                    AccountActionButton(
                                        icon = Icons.Default.Business,
                                        label = "Manage Company",
                                        onClick = { navController.navigate("company_settings") }
                                    )

                                    Divider(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }

                                AccountActionButton(
                                    icon = Icons.Default.Lock,
                                    label = "Change Password",
                                    onClick = { showChangePasswordDialog = true }
                                )

                                Divider(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )

                                AccountActionButton(
                                    icon = Icons.Default.Delete,
                                    label = "Delete Account",
                                    onClick = { showDeleteAccountDialog = true },
                                    isDestructive = true
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(80.dp))
                }
            }
        }
    }


// Delete Account Dialog
    if (showDeleteAccountDialog) {
        var confirmText by remember { mutableStateOf("") }
        var deleteError by remember { mutableStateOf("") }
        var deleting by remember { mutableStateOf(false) }

        val isOwner = userProfile?.role == "owner"
        val requiredText = if (isOwner) "DELETE COMPANY" else "DELETE ACCOUNT"

        AlertDialog(
            onDismissRequest = {
                if (!deleting) showDeleteAccountDialog = false
            },
            title = {
                Text(
                    if (isOwner) "⚠️ Delete Company" else "Delete Account",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    if (isOwner) {
                        Text(
                            "WARNING: This will permanently delete:",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "• Your entire company (${userProfile?.companyName})\n" +
                                    "• All staff accounts\n" +
                                    "• All projects and tasks\n" +
                                    "• All company data\n" +
                                    "• Your owner account\n\n" +
                                    "This action CANNOT be undone!",
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Type '$requiredText' to confirm:",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            "Are you sure you want to delete your account?",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "This will:\n" +
                                    "• Remove you from ${userProfile?.companyName}\n" +
                                    "• Delete all your data\n" +
                                    "• Cannot be undone",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Type '$requiredText' to confirm:",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = confirmText,
                        onValueChange = {
                            confirmText = it.uppercase()
                            deleteError = ""
                        },
                        placeholder = { Text(requiredText, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !deleting,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        singleLine = true
                    )

                    if (deleteError.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(deleteError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (confirmText != requiredText) {
                            deleteError = "Please type '$requiredText' exactly to confirm"
                            return@Button
                        }

                        deleting = true
                        deleteError = ""

                        scope.launch {
                            try {
                                val db = FirebaseFirestore.getInstance()
                                val auth = FirebaseAuth.getInstance()
                                val currentUser = auth.currentUser!!

                                if (isOwner) {
                                    // Owner deletion - Delete entire company
                                    val companyId = userProfile?.companyName?.let {
                                        // Get company ID from user doc
                                        db.collection("users")
                                            .document(currentUid!!)
                                            .get()
                                            .await()
                                            .getString("companyId")
                                    }

                                    if (companyId != null) {
                                        // 1. Get all staff members
                                        val membersSnapshot = db.collection("companies")
                                            .document(companyId)
                                            .collection("members")
                                            .get()
                                            .await()

                                        // 2. Delete all staff user documents
                                        membersSnapshot.documents.forEach { memberDoc ->
                                            val staffUid = memberDoc.id
                                            if (staffUid != currentUid) { // Don't delete owner yet
                                                db.collection("users")
                                                    .document(staffUid)
                                                    .delete()
                                                    .await()
                                            }
                                            memberDoc.reference.delete().await()
                                        }

                                        // 3. Delete all projects and their tasks
                                        val projectsSnapshot = db.collection("companies")
                                            .document(companyId)
                                            .collection("projects")
                                            .get()
                                            .await()

                                        projectsSnapshot.documents.forEach { projectDoc ->
                                            // Delete tasks subcollection
                                            val tasksSnapshot = projectDoc.reference
                                                .collection("tasks")
                                                .get()
                                                .await()

                                            tasksSnapshot.documents.forEach { taskDoc ->
                                                // Delete comments in each task
                                                val commentsSnapshot = taskDoc.reference
                                                    .collection("comments")
                                                    .get()
                                                    .await()
                                                commentsSnapshot.documents.forEach { it.reference.delete().await() }

                                                taskDoc.reference.delete().await()
                                            }

                                            projectDoc.reference.delete().await()
                                        }

                                        // 4. Delete company document
                                        db.collection("companies")
                                            .document(companyId)
                                            .delete()
                                            .await()

                                        // 5. Delete join requests for this company
                                        val joinRequestsSnapshot = db.collection("join_requests")
                                            .whereEqualTo("companyId", companyId)
                                            .get()
                                            .await()
                                        joinRequestsSnapshot.documents.forEach { it.reference.delete().await() }

                                        // 6. Delete notifications for owner
                                        val notificationsSnapshot = db.collection("notifications")
                                            .whereEqualTo("userId", currentUid)
                                            .get()
                                            .await()
                                        notificationsSnapshot.documents.forEach { it.reference.delete().await() }
                                    }

                                    // 7. Delete owner user document
                                    db.collection("users")
                                        .document(currentUid!!)
                                        .delete()
                                        .await()

                                } else {
                                    // Staff deletion - Just remove from company and delete user doc
                                    val companyId = db.collection("users")
                                        .document(currentUid!!)
                                        .get()
                                        .await()
                                        .getString("companyId")

                                    if (companyId != null) {
                                        // Remove from company members
                                        db.collection("companies")
                                            .document(companyId)
                                            .collection("members")
                                            .document(currentUid!!)
                                            .delete()
                                            .await()
                                    }

                                    // Delete user document
                                    db.collection("users")
                                        .document(currentUid!!)
                                        .delete()
                                        .await()
                                }
                                currentUser.delete().await()
                                // Sign out and navigate to welcome
                                auth.signOut()
                                showDeleteAccountDialog = false
                                navController.navigate(Screen.Welcome.route) {
                                    popUpTo(0) { inclusive = true }
                                }

                            } catch (e: Exception) {
                                deleteError = "Failed to delete: ${e.message}"
                                deleting = false
                            }
                        }
                    },
                    enabled = !deleting && confirmText == requiredText,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        disabledContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                    )
                ) {
                    if (deleting) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Deleting...", color = MaterialTheme.colorScheme.onSurface)
                    } else {
                        Text(if (isOwner) "Delete Company" else "Delete Account", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!deleting) showDeleteAccountDialog = false
                    },
                    enabled = !deleting
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = DarkSurface
        )
    }
    if (showChangePasswordDialog) {
        var currentPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var changePasswordError by remember { mutableStateOf("") }
        var changingPassword by remember { mutableStateOf(false) }
        var showCurrentPassword by remember { mutableStateOf(false) }
        var showNewPassword by remember { mutableStateOf(false) }
        var showConfirmPassword by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                if (!changingPassword) {
                    showChangePasswordDialog = false
                    currentPassword = ""
                    newPassword = ""
                    confirmPassword = ""
                    changePasswordError = ""
                }
            },
            title = { Text("Change Password", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Enter your current password and choose a new one",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(Modifier.height(16.dp))

                    // Current Password
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            changePasswordError = ""
                        },
                        label = { Text("Current Password") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !changingPassword,
                        visualTransformation = if (showCurrentPassword) {
                            androidx.compose.ui.text.input.VisualTransformation.None
                        } else {
                            androidx.compose.ui.text.input.PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showCurrentPassword = !showCurrentPassword }) {
                                Icon(
                                    if (showCurrentPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (showCurrentPassword) "Hide password" else "Show password",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        singleLine = true
                    )

                    Spacer(Modifier.height(12.dp))

                    // New Password
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            changePasswordError = ""
                        },
                        label = { Text("New Password") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !changingPassword,
                        visualTransformation = if (showNewPassword) {
                            androidx.compose.ui.text.input.VisualTransformation.None
                        } else {
                            androidx.compose.ui.text.input.PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showNewPassword = !showNewPassword }) {
                                Icon(
                                    if (showNewPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (showNewPassword) "Hide password" else "Show password",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        singleLine = true
                    )

                    Spacer(Modifier.height(12.dp))

                    // Confirm Password
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            changePasswordError = ""
                        },
                        label = { Text("Confirm New Password") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !changingPassword,
                        visualTransformation = if (showConfirmPassword) {
                            androidx.compose.ui.text.input.VisualTransformation.None
                        } else {
                            androidx.compose.ui.text.input.PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                Icon(
                                    if (showConfirmPassword) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (showConfirmPassword) "Hide password" else "Show password",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        singleLine = true
                    )

                    // Password Requirements
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1A1A1A), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            "Password must:",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(6.dp))
                        PasswordRequirement(
                            met = newPassword.length >= 6,
                            text = "Be at least 6 characters"
                        )
                        PasswordRequirement(
                            met = newPassword == confirmPassword && newPassword.isNotEmpty(),
                            text = "Match confirmation"
                        )
                        PasswordRequirement(
                            met = newPassword != currentPassword && newPassword.isNotEmpty(),
                            text = "Be different from current password"
                        )
                    }

                    if (changePasswordError.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(changePasswordError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // Validation
                        changePasswordError = ""

                        if (currentPassword.isBlank()) {
                            changePasswordError = "Please enter your current password"
                            return@Button
                        }

                        if (newPassword.isBlank()) {
                            changePasswordError = "Please enter a new password"
                            return@Button
                        }

                        if (newPassword.length < 6) {
                            changePasswordError = "Password must be at least 6 characters"
                            return@Button
                        }

                        if (newPassword != confirmPassword) {
                            changePasswordError = "Passwords don't match"
                            return@Button
                        }

                        if (newPassword == currentPassword) {
                            changePasswordError = "New password must be different from current password"
                            return@Button
                        }

                        changingPassword = true

                        scope.launch {
                            try {
                                val user = FirebaseAuth.getInstance().currentUser
                                val email = user?.email

                                if (user == null || email == null) {
                                    changePasswordError = "User not found. Please log in again."
                                    changingPassword = false
                                    return@launch
                                }

                                // Re-authenticate user with current password
                                val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(
                                    email,
                                    currentPassword
                                )

                                try {
                                    user.reauthenticate(credential).await()
                                } catch (e: Exception) {
                                    changePasswordError = when {
                                        e.message?.contains("password is invalid") == true -> "Current password is incorrect"
                                        e.message?.contains("network") == true -> "Network error. Please check your connection."
                                        else -> "Authentication failed: ${e.message}"
                                    }
                                    changingPassword = false
                                    return@launch
                                }

                                // Update password
                                try {
                                    user.updatePassword(newPassword).await()

                                    // Success
                                    changingPassword = false
                                    showChangePasswordDialog = false

                                    // Show success message
                                    successMessage = "Password changed successfully!"
                                    kotlinx.coroutines.delay(3000)
                                    successMessage = ""

                                    // Clear fields
                                    currentPassword = ""
                                    newPassword = ""
                                    confirmPassword = ""

                                } catch (e: Exception) {
                                    changePasswordError = when {
                                        e.message?.contains("requires-recent-login") == true ->
                                            "Session expired. Please log out and log in again."
                                        e.message?.contains("weak-password") == true ->
                                            "Password is too weak. Use a stronger password."
                                        else -> "Failed to update password: ${e.message}"
                                    }
                                    changingPassword = false
                                }

                            } catch (e: Exception) {
                                changePasswordError = "An error occurred: ${e.message}"
                                changingPassword = false
                            }
                        }
                    },
                    enabled = !changingPassword,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                ) {
                    if (changingPassword) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Changing...", color = MaterialTheme.colorScheme.onSurface)
                    } else {
                        Text("Change Password", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!changingPassword) {
                            showChangePasswordDialog = false
                            currentPassword = ""
                            newPassword = ""
                            confirmPassword = ""
                            changePasswordError = ""
                        }
                    },
                    enabled = !changingPassword
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = DarkSurface
        )
    }

}


@Composable
fun ProfileInfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
@Composable
fun PasswordRequirement(met: Boolean, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(
            if (met) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            color = if (met) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
fun AccountActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.weight(1f))
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun ThemePreviewCard(
    selected: Boolean,
    onClick: () -> Unit,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (title == "Light") Color(0xFFFAFAFA) else Color(0xFF1A1A1A)
    val textColor = if (title == "Light") Color(0xFF1A1A1A) else Color.White
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent

    Card(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 3.dp else 1.dp,
            color = if (selected) borderColor else textColor.copy(alpha = 0.2f)
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Theme Preview Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    icon,
                    contentDescription = title,
                    tint = textColor,
                    modifier = Modifier.size(40.dp)
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    title,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Selected Indicator
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}